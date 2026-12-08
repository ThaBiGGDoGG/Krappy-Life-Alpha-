package com.example.social

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.Surface
import android.view.View
import android.view.Window
import com.example.model.KrappySave
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.roundToInt

enum class ShareCaptureMode {
    STATS_SCREENSHOT,
    GAMEPLAY_CLIP_30S,
    LIVE_STREAM,
}

data class RecordedFrame(
    val timestampMs: Long,
    val jpegBytes: ByteArray,
    val width: Int,
    val height: Int,
)

data class ExportedShareMedia(
    val mode: ShareCaptureMode,
    val file: File,
    val mimeType: String,
    val previewBitmap: Bitmap?,
    val durationSeconds: Int,
    val note: String,
)

class GameplayReplayRecorder(
    private val maxDurationMs: Long = 30_000L,
    private val maxBufferedFrames: Int = 240,
    private val maxArcadeDurationMs: Long = 45_000L,
    private val maxArcadeFrames: Int = 360,
) {
    private val lock = Any()
    private val frames = ArrayDeque<RecordedFrame>()
    private val arcadeFrames = ArrayDeque<RecordedFrame>()
    private var currentArcadeTitle: String? = null
    private var arcadeRecordingActive: Boolean = false

    private val _bufferedSeconds = MutableStateFlow(0)
    val bufferedSeconds: StateFlow<Int> = _bufferedSeconds.asStateFlow()

    private val _arcadeBufferedSeconds = MutableStateFlow(0)
    val arcadeBufferedSeconds: StateFlow<Int> = _arcadeBufferedSeconds.asStateFlow()

    private val _activeArcadeTitle = MutableStateFlow<String?>(null)
    val activeArcadeTitle: StateFlow<String?> = _activeArcadeTitle.asStateFlow()

    private val _frameCount = MutableStateFlow(0)
    val frameCount: StateFlow<Int> = _frameCount.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())

    fun startArcadeRecording(gameTitle: String) {
        synchronized(lock) {
            if (currentArcadeTitle != gameTitle || !arcadeRecordingActive) {
                arcadeFrames.clear()
                currentArcadeTitle = gameTitle
                arcadeRecordingActive = true
                _activeArcadeTitle.value = gameTitle
                _arcadeBufferedSeconds.value = 0
            }
        }
    }

    fun restartArcadeHighlight(gameTitle: String) {
        synchronized(lock) {
            arcadeFrames.clear()
            currentArcadeTitle = gameTitle
            arcadeRecordingActive = true
            _activeArcadeTitle.value = gameTitle
            _arcadeBufferedSeconds.value = 0
        }
    }

    fun stopArcadeRecording() {
        synchronized(lock) {
            arcadeRecordingActive = false
        }
    }

    suspend fun sampleLiveFrame(view: View) {
        if (view.width <= 0 || view.height <= 0 || !view.isAttachedToWindow) return
        val (alignedW, alignedH) = computeAlignedDimensions(
            srcWidth = view.width,
            srcHeight = view.height,
            shortEdgeTarget = 720,
        )

        val bitmap = captureViewBitmap(view, alignedW, alignedH) ?: return
        val bytes = withContext(Dispatchers.Default) {
            ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                out.toByteArray()
            }
        }
        bitmap.recycle()

        val now = System.currentTimeMillis()
        val frame = RecordedFrame(
            timestampMs = now,
            jpegBytes = bytes,
            width = alignedW,
            height = alignedH,
        )
        synchronized(lock) {
            frames.addLast(frame)
            val cutoff = now - maxDurationMs
            while (frames.size > 1 && frames.first().timestampMs < cutoff) {
                frames.removeFirst()
            }
            while (frames.size > maxBufferedFrames) {
                frames.removeFirst()
            }
            val spanSec = if (frames.size >= 2) {
                (((frames.last().timestampMs - frames.first().timestampMs) / 1000f)
                    .roundToInt())
                    .coerceIn(1, 30)
            } else {
                frames.size.coerceAtMost(1)
            }
            _bufferedSeconds.value = spanSec
            _frameCount.value = frames.size

            if (arcadeRecordingActive) {
                arcadeFrames.addLast(frame)
                val arcCutoff = now - maxArcadeDurationMs
                while (arcadeFrames.size > 1 && arcadeFrames.first().timestampMs < arcCutoff) {
                    arcadeFrames.removeFirst()
                }
                while (arcadeFrames.size > maxArcadeFrames) {
                    arcadeFrames.removeFirst()
                }
                val arcSec = if (arcadeFrames.size >= 2) {
                    (((arcadeFrames.last().timestampMs - arcadeFrames.first().timestampMs) / 1000f)
                        .roundToInt())
                        .coerceIn(1, 45)
                } else {
                    arcadeFrames.size.coerceAtMost(1)
                }
                _arcadeBufferedSeconds.value = arcSec
            }
        }
    }

    fun snapshotFrames(): List<RecordedFrame> = synchronized(lock) {
        val now = System.currentTimeMillis()
        val cutoff = now - maxDurationMs
        while (frames.size > 1 && frames.first().timestampMs < cutoff) {
            frames.removeFirst()
        }
        frames.toList()
    }

    fun snapshotArcadeHighlightFrames(): List<RecordedFrame> = synchronized(lock) {
        if (arcadeFrames.size >= 2) {
            arcadeFrames.toList()
        } else {
            snapshotFrames()
        }
    }

    fun latestPreviewBitmap(): Bitmap? {
        val latest = synchronized(lock) { frames.lastOrNull() } ?: return null
        return BitmapFactory.decodeByteArray(latest.jpegBytes, 0, latest.jpegBytes.size)
    }

    suspend fun captureCrispGameBitmap(view: View?): Bitmap? {
        if (view == null || view.width <= 0 || view.height <= 0 || !view.isAttachedToWindow) {
            return latestPreviewBitmap()
        }
        val (targetW, targetH) = computeProportionalSize(
            srcWidth = view.width,
            srcHeight = view.height,
            maxShortEdge = 720,
        )
        return captureViewBitmap(view, targetW, targetH) ?: latestPreviewBitmap()
    }

    companion object {
        fun computeProportionalSize(
            srcWidth: Int,
            srcHeight: Int,
            maxShortEdge: Int,
        ): Pair<Int, Int> {
            val safeW = srcWidth.coerceAtLeast(1)
            val safeH = srcHeight.coerceAtLeast(1)
            val shortEdge = minOf(safeW, safeH)
            val scale = if (shortEdge > maxShortEdge) maxShortEdge.toFloat() / shortEdge.toFloat() else 1f
            val outW = (safeW * scale).roundToInt().coerceAtLeast(16)
            val outH = (safeH * scale).roundToInt().coerceAtLeast(16)
            return outW to outH
        }

        fun computeAlignedDimensions(
            srcWidth: Int,
            srcHeight: Int,
            shortEdgeTarget: Int = 720,
        ): Pair<Int, Int> {
            val safeW = srcWidth.coerceAtLeast(1)
            val safeH = srcHeight.coerceAtLeast(1)
            val ratio = safeH.toFloat() / safeW.toFloat()
            return if (safeW <= safeH) {
                val alignedW = ((shortEdgeTarget + 15) / 16).coerceAtLeast(16) * 16
                val alignedH = (((alignedW * ratio).roundToInt() + 15) / 16).coerceAtLeast(16) * 16
                alignedW to alignedH
            } else {
                val alignedH = ((shortEdgeTarget + 15) / 16).coerceAtLeast(16) * 16
                val alignedW = (((alignedH / ratio).roundToInt() + 15) / 16).coerceAtLeast(16) * 16
                alignedW to alignedH
            }
        }
    }

    suspend fun captureViewBitmap(view: View, destW: Int, destH: Int): Bitmap? {
        val window = findWindow(view.context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && window != null) {
            val location = IntArray(2)
            view.getLocationInWindow(location)
            val srcRect = Rect(
                location[0],
                location[1],
                location[0] + view.width,
                location[1] + view.height,
            )
            if (srcRect.width() > 0 && srcRect.height() > 0) {
                val pixelCopyBitmap = requestPixelCopyBitmap(window, srcRect, destW, destH)
                if (pixelCopyBitmap != null) return pixelCopyBitmap
            }
        }
        return withContext(Dispatchers.Main) {
            runCatching {
                val bmp = Bitmap.createBitmap(destW, destH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                val scaleX = destW.toFloat() / view.width.toFloat().coerceAtLeast(1f)
                val scaleY = destH.toFloat() / view.height.toFloat().coerceAtLeast(1f)
                canvas.scale(scaleX, scaleY)
                view.draw(canvas)
                bmp
            }.getOrNull()
        }
    }

    private suspend fun requestPixelCopyBitmap(
        window: Window,
        srcRect: Rect,
        destW: Int,
        destH: Int,
    ): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        return suspendCancellableCoroutine { cont ->
            val dest = Bitmap.createBitmap(destW, destH, Bitmap.Config.ARGB_8888)
            try {
                PixelCopy.request(
                    window,
                    srcRect,
                    dest,
                    { result ->
                        if (cont.isActive) {
                            if (result == PixelCopy.SUCCESS) {
                                cont.resume(dest)
                            } else {
                                dest.recycle()
                                cont.resume(null)
                            }
                        } else {
                            dest.recycle()
                        }
                    },
                    mainHandler,
                )
            } catch (_: Throwable) {
                dest.recycle()
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    private tailrec fun findWindow(context: Context): Window? = when (context) {
        is Activity -> context.window
        is ContextWrapper -> findWindow(context.baseContext)
        else -> null
    }
}

object GameplayShareExporter {

    private fun ensureSharesDir(context: Context): File {
        val dir = File(context.cacheDir, "shares")
        if (!dir.exists()) dir.mkdirs()
        val cutoff = System.currentTimeMillis() - 2 * 60 * 60 * 1000L
        dir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff) {
                file.delete()
            }
        }
        return dir
    }

    suspend fun exportStatsScreenshot(
        context: Context,
        capturedGameBitmap: Bitmap?,
        save: KrappySave,
        payload: DiscordPresencePayload?,
    ): ExportedShareMedia = withContext(Dispatchers.Default) {
        val outBitmap = if (capturedGameBitmap != null && !capturedGameBitmap.isRecycled &&
            capturedGameBitmap.width > 0 && capturedGameBitmap.height > 0
        ) {
            capturedGameBitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            Bitmap.createBitmap(720, 1280, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawColor(Color.parseColor("#14151A"))
            }
        }

        val outFile = File(ensureSharesDir(context), "krappy_stats_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            outBitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }

        val preview = outBitmap.copy(Bitmap.Config.ARGB_8888, false)
        outBitmap.recycle()

        ExportedShareMedia(
            mode = ShareCaptureMode.STATS_SCREENSHOT,
            file = outFile,
            mimeType = "image/png",
            previewBitmap = preview,
            durationSeconds = 0,
            note = "Clean game screenshot PNG ready (${preview.width}x${preview.height})",
        )
    }

    suspend fun exportLast30SecondsClip(
        context: Context,
        recorder: GameplayReplayRecorder,
        fallbackBitmap: Bitmap?,
        save: KrappySave,
        payload: DiscordPresencePayload?,
        arcadeTitle: String? = null,
        arcadeSummary: String? = null,
    ): ExportedShareMedia = withContext(Dispatchers.IO) {
        val rawFrames = if (!arcadeTitle.isNullOrBlank()) {
            recorder.snapshotArcadeHighlightFrames()
        } else {
            recorder.snapshotFrames()
        }
        val effectiveFrames = if (rawFrames.size >= 2) {
            rawFrames
        } else {
            val baseBmp = fallbackBitmap ?: Bitmap.createBitmap(480, 640, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawColor(Color.parseColor("#1E1F26"))
            }
            val jpeg = ByteArrayOutputStream().use { out ->
                baseBmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
                out.toByteArray()
            }
            val now = System.currentTimeMillis()
            List(6) { idx ->
                RecordedFrame(
                    timestampMs = now - ((5 - idx) * 500L),
                    jpegBytes = jpeg,
                    width = (baseBmp.width / 16).coerceAtLeast(16) * 16,
                    height = (baseBmp.height / 16).coerceAtLeast(16) * 16,
                )
            }
        }

        val durationSec = if (effectiveFrames.size >= 2) {
            (((effectiveFrames.last().timestampMs - effectiveFrames.first().timestampMs) / 1000f)
                .roundToInt())
                .coerceIn(1, 45)
        } else {
            1
        }

        val filePrefix = if (!arcadeTitle.isNullOrBlank()) "krappy_arcade_highlight_" else "krappy_gameplay_30s_"
        val outMp4 = File(ensureSharesDir(context), "$filePrefix${System.currentTimeMillis()}.mp4")
        val firstFrame = effectiveFrames.first()
        val firstBmp = BitmapFactory.decodeByteArray(
            firstFrame.jpegBytes,
            0,
            firstFrame.jpegBytes.size,
        )
        val previewThumb = firstBmp?.copy(Bitmap.Config.ARGB_8888, false)

        val (encW, encH) = GameplayReplayRecorder.computeAlignedDimensions(
            srcWidth = firstBmp?.width ?: firstFrame.width,
            srcHeight = firstBmp?.height ?: firstFrame.height,
            shortEdgeTarget = 720,
        )
        firstBmp?.recycle()

        val caption = if (!arcadeTitle.isNullOrBlank()) {
            val extra = arcadeSummary?.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
            "🎮 $arcadeTitle HIGHLIGHT$extra • ${durationSec}s"
        } else {
            "KRAPPY LIFE • DAY ${save.dayCount} • $${save.coins} • ${durationSec}s REPLAY"
        }

        val encodedOk = runCatching {
            encodeFramesToMp4(
                frames = effectiveFrames,
                outFile = outMp4,
                width = encW,
                height = encH,
                hudCaption = caption,
            )
            outMp4.exists() && outMp4.length() > 1024L
        }.getOrDefault(false)

        if (encodedOk) {
            val noteLabel = if (!arcadeTitle.isNullOrBlank()) {
                "$arcadeTitle Highlight Reel (${durationSec}s HD MP4 • ${outMp4.length() / 1024} KB)"
            } else {
                "Previous ${durationSec}s gameplay HD MP4 ready (${outMp4.length() / 1024} KB)"
            }
            ExportedShareMedia(
                mode = ShareCaptureMode.GAMEPLAY_CLIP_30S,
                file = outMp4,
                mimeType = "video/mp4",
                previewBitmap = previewThumb,
                durationSeconds = durationSec,
                note = noteLabel,
            )
        } else {
            outMp4.delete()
            val fallbackMedia = exportStatsScreenshot(context, previewThumb ?: fallbackBitmap, save, payload)
            fallbackMedia.copy(
                mode = ShareCaptureMode.GAMEPLAY_CLIP_30S,
                durationSeconds = durationSec,
                note = "Encoder unavailable on device — exported ${durationSec}s highlight snapshot PNG",
            )
        }
    }

    private fun encodeFramesToMp4(
        frames: List<RecordedFrame>,
        outFile: File,
        width: Int,
        height: Int,
        hudCaption: String,
    ) {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 10_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, 30)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        var inputSurface: Surface? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val startTs = frames.first().timestampMs
            val ptsQueue = ArrayDeque<Long>()
            var lastQueuedPtsUs = -1L

            val bufferInfo = MediaCodec.BufferInfo()

            fun drain(endOfStream: Boolean) {
                if (endOfStream) {
                    encoder.signalEndOfInputStream()
                }
                while (true) {
                    val status = encoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        status == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = muxer!!.addTrack(encoder.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        status >= 0 -> {
                            val encodedData = encoder.getOutputBuffer(status)
                            if (encodedData != null && bufferInfo.size > 0 && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                if (!muxerStarted) {
                                    trackIndex = muxer!!.addTrack(encoder.outputFormat)
                                    muxer.start()
                                    muxerStarted = true
                                }
                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                val mappedPts = if (ptsQueue.isNotEmpty()) {
                                    ptsQueue.removeFirst()
                                } else {
                                    bufferInfo.presentationTimeUs
                                }
                                bufferInfo.presentationTimeUs = mappedPts
                                muxer!!.writeSampleData(trackIndex, encodedData, bufferInfo)
                            }
                            encoder.releaseOutputBuffer(status, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                break
                            }
                        }
                    }
                }
            }

            val dstRect = Rect(0, 0, width, height)
            frames.forEachIndexed { idx, frame ->
                val bmp = BitmapFactory.decodeByteArray(frame.jpegBytes, 0, frame.jpegBytes.size)
                if (bmp != null) {
                    val rawPtsUs = ((frame.timestampMs - startTs).coerceAtLeast(0L)) * 1000L
                    val ptsUs = max(rawPtsUs, lastQueuedPtsUs + 100_000L)
                    lastQueuedPtsUs = ptsUs
                    ptsQueue.addLast(ptsUs)

                    val canvas = inputSurface!!.lockCanvas(null)
                    try {
                        canvas.drawColor(Color.BLACK)
                        canvas.drawBitmap(bmp, null, dstRect, null)
                    } finally {
                        inputSurface!!.unlockCanvasAndPost(canvas)
                    }
                    bmp.recycle()
                    if (idx % 3 == 0) {
                        drain(endOfStream = false)
                    }
                }
            }
            drain(endOfStream = true)
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching { inputSurface?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }
}
