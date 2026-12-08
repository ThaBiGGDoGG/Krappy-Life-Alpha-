package com.example.social

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.net.Uri
import android.view.Surface
import android.view.View
import com.example.model.KrappySave
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.nio.ByteBuffer
import java.util.Random
import javax.net.ssl.SSLSocketFactory
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class LiveStreamPlatform(
    val displayName: String,
    val shortTag: String,
    val accentHex: Long,
    val defaultRtmpUrl: String,
    val dashboardUrl: String,
    val usesDiscordWebhook: Boolean = false,
) {
    YOUTUBE_LIVE(
        displayName = "YouTube Live",
        shortTag = "YT",
        accentHex = 0xFFDC2626,
        defaultRtmpUrl = "rtmp://a.rtmp.youtube.com/live2",
        dashboardUrl = "https://studio.youtube.com/",
    ),
    TWITCH(
        displayName = "Twitch",
        shortTag = "TW",
        accentHex = 0xFF9146FF,
        defaultRtmpUrl = "rtmp://live.twitch.tv/app",
        dashboardUrl = "https://dashboard.twitch.tv/",
    ),
    KICK(
        displayName = "Kick",
        shortTag = "KK",
        accentHex = 0xFF16A34A,
        defaultRtmpUrl = "rtmps://fa723fc1b171.global-contribute.live-video.net/app",
        dashboardUrl = "https://kick.com/dashboard/stream",
    ),
    TIKTOK_LIVE(
        displayName = "TikTok Live",
        shortTag = "TT",
        accentHex = 0xFF111111,
        defaultRtmpUrl = "rtmp://push-rtmp-l16.tiktokv.com/stage",
        dashboardUrl = "https://www.tiktok.com/live/creators",
    ),
    FACEBOOK_LIVE(
        displayName = "Facebook Live",
        shortTag = "FB",
        accentHex = 0xFF1877F2,
        defaultRtmpUrl = "rtmps://live-api-s.facebook.com:443/rtmp",
        dashboardUrl = "https://www.facebook.com/live/producer",
    ),
    DISCORD_LIVE_FEED(
        displayName = "Discord Live",
        shortTag = "DC",
        accentHex = 0xFF5865F2,
        defaultRtmpUrl = "",
        dashboardUrl = "https://discord.com/channels/@me",
        usesDiscordWebhook = true,
    ),
    CUSTOM_RTMP(
        displayName = "Custom RTMP",
        shortTag = "RTMP",
        accentHex = 0xFF0EA5E9,
        defaultRtmpUrl = "rtmp://",
        dashboardUrl = "https://",
    ),
}

data class LiveStreamConfig(
    val platform: LiveStreamPlatform = LiveStreamPlatform.YOUTUBE_LIVE,
    val rtmpUrl: String = LiveStreamPlatform.YOUTUBE_LIVE.defaultRtmpUrl,
    val streamKey: String = "",
    val streamTitle: String = "Krappy Life — DTLA Street Survival LIVE!",
)

data class LiveStreamState(
    val isLive: Boolean = false,
    val isConnecting: Boolean = false,
    val platform: LiveStreamPlatform = LiveStreamPlatform.YOUTUBE_LIVE,
    val elapsedSeconds: Int = 0,
    val framesSent: Int = 0,
    val bytesSentKb: Long = 0L,
    val fps: Int = 0,
    val statusMessage: String = "Ready to go live",
    val lastError: String? = null,
)

object LiveStreamPrefsStore {
    private const val PREFS_NAME = "krappy_live_stream_prefs"

    fun load(context: Context): LiveStreamConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val platformName = prefs.getString("platform", LiveStreamPlatform.YOUTUBE_LIVE.name)
            ?: LiveStreamPlatform.YOUTUBE_LIVE.name
        val platform = LiveStreamPlatform.entries.firstOrNull { it.name == platformName }
            ?: LiveStreamPlatform.YOUTUBE_LIVE
        val rtmpUrl = prefs.getString("rtmp_url_${platform.name}", platform.defaultRtmpUrl)
            ?: platform.defaultRtmpUrl
        val streamKey = prefs.getString("stream_key_${platform.name}", "").orEmpty()
        val title = prefs.getString("stream_title", "Krappy Life — DTLA Street Survival LIVE!")
            ?: "Krappy Life — DTLA Street Survival LIVE!"
        return LiveStreamConfig(platform, rtmpUrl, streamKey, title)
    }

    fun loadForPlatform(context: Context, platform: LiveStreamPlatform): LiveStreamConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rtmpUrl = prefs.getString("rtmp_url_${platform.name}", platform.defaultRtmpUrl)
            ?: platform.defaultRtmpUrl
        val streamKey = prefs.getString("stream_key_${platform.name}", "").orEmpty()
        val title = prefs.getString("stream_title", "Krappy Life — DTLA Street Survival LIVE!")
            ?: "Krappy Life — DTLA Street Survival LIVE!"
        return LiveStreamConfig(platform, rtmpUrl, streamKey, title)
    }

    fun save(context: Context, config: LiveStreamConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("platform", config.platform.name)
            .putString("rtmp_url_${config.platform.name}", config.rtmpUrl.trim())
            .putString("stream_key_${config.platform.name}", config.streamKey.trim())
            .putString("stream_title", config.streamTitle.trim())
            .apply()
    }

    fun openPlatformStudio(context: Context, platform: LiveStreamPlatform): Boolean {
        val targetUrl = if (platform.dashboardUrl.startsWith("https://") && platform.dashboardUrl.length > 8) {
            platform.dashboardUrl
        } else {
            return false
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }
}

class LiveGameplayStreamer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var streamJob: Job? = null

    private val _state = MutableStateFlow(LiveStreamState())
    val state: StateFlow<LiveStreamState> = _state.asStateFlow()

    @Volatile
    private var latestViewProvider: (() -> View?)? = null

    @Volatile
    private var latestSaveProvider: (() -> KrappySave)? = null

    @Volatile
    private var latestPayloadProvider: (() -> DiscordPresencePayload?)? = null

    fun attachLiveProviders(
        viewProvider: () -> View?,
        saveProvider: () -> KrappySave,
        payloadProvider: () -> DiscordPresencePayload?,
    ) {
        latestViewProvider = viewProvider
        latestSaveProvider = saveProvider
        latestPayloadProvider = payloadProvider
    }

    fun startStream(
        context: Context,
        recorder: GameplayReplayRecorder,
        config: LiveStreamConfig,
        discordWebhookUrl: String,
    ) {
        stopStream()
        LiveStreamPrefsStore.save(context, config)

        if (config.platform.usesDiscordWebhook) {
            if (!DiscordPresenceManager.isValidDiscordWebhook(discordWebhookUrl)) {
                _state.value = LiveStreamState(
                    isLive = false,
                    isConnecting = false,
                    platform = config.platform,
                    statusMessage = "Discord Webhook required",
                    lastError = "Enter a valid Discord Webhook URL to stream live snapshots & stats.",
                )
                return
            }
            streamJob = scope.launch {
                runDiscordLiveFeedLoop(context, recorder, config, discordWebhookUrl)
            }
            return
        }

        val cleanUrl = config.rtmpUrl.trim()
        val cleanKey = config.streamKey.trim()
        if (!cleanUrl.startsWith("rtmp://") && !cleanUrl.startsWith("rtmps://")) {
            _state.value = LiveStreamState(
                platform = config.platform,
                statusMessage = "Invalid RTMP URL",
                lastError = "Server URL must start with rtmp:// or rtmps://",
            )
            return
        }
        if (cleanKey.isBlank()) {
            _state.value = LiveStreamState(
                platform = config.platform,
                statusMessage = "Stream Key required",
                lastError = "Paste your ${config.platform.displayName} Stream Key (tap GET STREAM KEY above).",
            )
            return
        }

        streamJob = scope.launch {
            runRtmpLiveStreamLoop(recorder, config)
        }
    }

    fun stopStream() {
        val wasActive = _state.value.isLive || _state.value.isConnecting
        streamJob?.cancel()
        streamJob = null
        if (wasActive) {
            _state.value = _state.value.copy(
                isLive = false,
                isConnecting = false,
                fps = 0,
                statusMessage = "Stream ended (${_state.value.elapsedSeconds}s • ${_state.value.bytesSentKb} KB sent)",
            )
        }
    }

    private suspend fun runDiscordLiveFeedLoop(
        context: Context,
        recorder: GameplayReplayRecorder,
        config: LiveStreamConfig,
        webhookUrl: String,
    ) {
        val startMs = System.currentTimeMillis()
        _state.value = LiveStreamState(
            isLive = true,
            isConnecting = false,
            platform = config.platform,
            statusMessage = "LIVE to Discord Channel Feed",
        )
        var framesPushed = 0
        var totalKb = 0L

        while (scope.isActive && _state.value.isLive) {
            val view = latestViewProvider?.invoke()
            val save = latestSaveProvider?.invoke()
            val payload = latestPayloadProvider?.invoke()
            if (view != null && save != null && payload != null) {
                val (liveW, liveH) = GameplayReplayRecorder.computeProportionalSize(
                    srcWidth = view.width,
                    srcHeight = view.height,
                    maxShortEdge = 540,
                )
                val bmp = recorder.captureViewBitmap(view, liveW, liveH)
                if (bmp != null) {
                    val file = File(File(context.cacheDir, "shares").apply { mkdirs() }, "krappy_live_frame.png")
                    FileOutputStream(file).use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
                    }
                    bmp.recycle()
                    val elapsed = ((System.currentTimeMillis() - startMs) / 1000L).toInt()
                    val caption = "🔴 **LIVE STREAM** — ${config.streamTitle} (${elapsed}s) • ❤️ ${payload.healthPct}% • 💵 $${save.coins}\n${DiscordPresencePayload.SHARE_HASHTAGS}"
                    val res = DiscordPresenceManager.pushWebhookWithMedia(
                        webhookUrl = webhookUrl,
                        payload = payload,
                        mediaFile = file,
                        mimeType = "image/png",
                        captionText = caption,
                        context = context,
                    )
                    if (res.isSuccess) {
                        framesPushed++
                        totalKb += (file.length() / 1024L).coerceAtLeast(1L)
                        _state.value = _state.value.copy(
                            elapsedSeconds = elapsed,
                            framesSent = framesPushed,
                            bytesSentKb = totalKb,
                            fps = 1,
                            statusMessage = "LIVE on Discord Feed • $framesPushed updates sent",
                            lastError = null,
                        )
                    } else {
                        _state.value = _state.value.copy(
                            elapsedSeconds = elapsed,
                            lastError = res.exceptionOrNull()?.message,
                        )
                    }
                }
            }
            val elapsedNow = ((System.currentTimeMillis() - startMs) / 1000L).toInt()
            _state.value = _state.value.copy(elapsedSeconds = elapsedNow)
            delay(4500L)
        }
    }

    private suspend fun runRtmpLiveStreamLoop(
        recorder: GameplayReplayRecorder,
        config: LiveStreamConfig,
    ) {
        _state.value = LiveStreamState(
            isLive = false,
            isConnecting = true,
            platform = config.platform,
            statusMessage = "Connecting to ${config.platform.displayName} RTMP ingest...",
            lastError = null,
        )

        var rtmpClient: RtmpIngestPublisher? = null
        var encoder: MediaCodec? = null
        var inputSurface: Surface? = null

        try {
            val view = latestViewProvider?.invoke()
            val (encW, encH) = if (view != null && view.width > 0 && view.height > 0) {
                GameplayReplayRecorder.computeAlignedDimensions(
                    srcWidth = view.width,
                    srcHeight = view.height,
                    shortEdgeTarget = 480,
                )
            } else {
                480 to 848
            }

            val client = RtmpIngestPublisher(config.rtmpUrl, config.streamKey)
            rtmpClient = client
            client.connectAndPublish(encW, encH, 12, 1_000_000)

            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, encW, encH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 1_000_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, 12)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder = codec
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = codec.createInputSurface()
            codec.start()

            val startMs = System.currentTimeMillis()
            var sentSequenceHeader = false
            var framesCount = 0
            var totalBytes = 0L
            var lastFpsWindowMs = startMs
            var framesInWindow = 0
            var currentFps = 0

            val bufferInfo = MediaCodec.BufferInfo()
            val livePaintBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(215, 220, 38, 38) }
            val hudBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(190, 15, 17, 22) }
            val whiteTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            val dstRect = Rect(0, 0, encW, encH)

            _state.value = LiveStreamState(
                isLive = true,
                isConnecting = false,
                platform = config.platform,
                statusMessage = "LIVE on ${config.platform.displayName}",
            )

            while (scope.isActive) {
                val frameStartMs = System.currentTimeMillis()
                val liveView = latestViewProvider?.invoke()
                val frameBmp = if (liveView != null) {
                    recorder.captureViewBitmap(liveView, encW, encH)
                } else {
                    null
                }

                val canvas = inputSurface.lockCanvas(null)
                try {
                    if (frameBmp != null) {
                        canvas.drawBitmap(frameBmp, null, dstRect, null)
                        frameBmp.recycle()
                    } else {
                        canvas.drawColor(Color.parseColor("#14151A"))
                    }
                    // Clean broadcast LIVE badge + telemetry bar
                    canvas.drawRoundRect(12f, 12f, 118f, 40f, 8f, 8f, livePaintBg)
                    canvas.drawText("● LIVE", 22f, 32f, whiteTextPaint)

                    val save = latestSaveProvider?.invoke()
                    val footerText = if (save != null) {
                        "KRAPPY LIFE • D${save.dayCount} • $${save.coins}"
                    } else {
                        "KRAPPY LIFE LIVE"
                    }
                    canvas.drawRect(0f, encH - 34f, encW.toFloat(), encH.toFloat(), hudBgPaint)
                    canvas.drawText(footerText, 12f, encH - 11f, whiteTextPaint)
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                // Drain encoded H.264 packets -> RTMP FLV stream
                while (true) {
                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 4_000L)
                    if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) break
                    if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (!sentSequenceHeader) {
                            val outFmt = codec.outputFormat
                            val sps = outFmt.getByteBuffer("csd-0")?.let { toByteArray(it) }
                            val pps = outFmt.getByteBuffer("csd-1")?.let { toByteArray(it) }
                            if (sps != null && pps != null) {
                                totalBytes += client.sendAvcSequenceHeader(sps, pps, 0)
                                sentSequenceHeader = true
                            }
                        }
                    } else if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val packet = ByteArray(bufferInfo.size)
                            outBuf.get(packet)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                if (!sentSequenceHeader) {
                                    val (sps, pps) = extractSpsPpsFromAnnexB(packet)
                                    if (sps != null && pps != null) {
                                        totalBytes += client.sendAvcSequenceHeader(sps, pps, 0)
                                        sentSequenceHeader = true
                                    }
                                }
                            } else if (sentSequenceHeader) {
                                val tsMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L).toInt()
                                val isKey = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME) != 0
                                totalBytes += client.sendAvcVideoFrame(packet, isKey, tsMs)
                                framesCount++
                                framesInWindow++
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                    }
                }

                val now = System.currentTimeMillis()
                if (now - lastFpsWindowMs >= 1000L) {
                    currentFps = framesInWindow
                    framesInWindow = 0
                    lastFpsWindowMs = now
                }
                val elapsedSec = ((now - startMs) / 1000L).toInt()
                _state.value = _state.value.copy(
                    isLive = true,
                    isConnecting = false,
                    elapsedSeconds = elapsedSec,
                    framesSent = framesCount,
                    bytesSentKb = totalBytes / 1024L,
                    fps = currentFps,
                    statusMessage = "LIVE on ${config.platform.displayName} • ${currentFps}fps",
                )

                val spent = System.currentTimeMillis() - frameStartMs
                val targetDelay = (83L - spent).coerceAtLeast(10L)
                delay(targetDelay)
            }
        } catch (t: Throwable) {
            if (t !is kotlinx.coroutines.CancellationException) {
                _state.value = _state.value.copy(
                    isLive = false,
                    isConnecting = false,
                    fps = 0,
                    statusMessage = "Stream disconnected",
                    lastError = t.message ?: "Unable to connect to RTMP server",
                )
            }
        } finally {
            runCatching { encoder?.signalEndOfInputStream() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { inputSurface?.release() }
            runCatching { rtmpClient?.close() }
        }
    }

    private fun toByteArray(buf: ByteBuffer): ByteArray {
        val dup = buf.duplicate()
        dup.clear()
        val arr = ByteArray(dup.remaining())
        dup.get(arr)
        return arr
    }

    private fun extractSpsPpsFromAnnexB(annexB: ByteArray): Pair<ByteArray?, ByteArray?> {
        var sps: ByteArray? = null
        var pps: ByteArray? = null
        for (nalu in splitAnnexBNalus(annexB)) {
            if (nalu.isEmpty()) continue
            val type = nalu[0].toInt() and 0x1F
            if (type == 7 && sps == null) sps = nalu
            if (type == 8 && pps == null) pps = nalu
        }
        return sps to pps
    }
}

internal fun splitAnnexBNalus(data: ByteArray): List<ByteArray> {
    val result = mutableListOf<ByteArray>()
    var i = 0
    var naluStart = -1
    while (i < data.size) {
        val is4ByteStart = i + 3 < data.size &&
            data[i] == 0.toByte() && data[i + 1] == 0.toByte() &&
            data[i + 2] == 0.toByte() && data[i + 3] == 1.toByte()
        val is3ByteStart = !is4ByteStart && i + 2 < data.size &&
            data[i] == 0.toByte() && data[i + 1] == 0.toByte() && data[i + 2] == 1.toByte()
        if (is4ByteStart || is3ByteStart) {
            if (naluStart >= 0 && i > naluStart) {
                result.add(data.copyOfRange(naluStart, i))
            }
            val len = if (is4ByteStart) 4 else 3
            naluStart = i + len
            i += len
        } else {
            i++
        }
    }
    if (naluStart >= 0 && naluStart < data.size) {
        result.add(data.copyOfRange(naluStart, data.size))
    } else if (result.isEmpty() && data.isNotEmpty()) {
        result.add(data)
    }
    return result
}

private class RtmpIngestPublisher(
    private val serverUrl: String,
    private val streamKey: String,
) {
    private var socket: Socket? = null
    private lateinit var input: DataInputStream
    private lateinit var output: BufferedOutputStream

    private var outChunkSize = 128
    private var inChunkSize = 128
    private var streamId = 1

    fun connectAndPublish(width: Int, height: Int, fps: Int, videoBitrate: Int) {
        val uri = URI(serverUrl.trim())
        val isTls = uri.scheme.equals("rtmps", ignoreCase = true)
        val host = uri.host ?: throw IllegalArgumentException("Invalid RTMP host in $serverUrl")
        val port = if (uri.port > 0) uri.port else if (isTls) 443 else 1935
        val rawPath = uri.path.orEmpty().trim('/')
        val appName = if (rawPath.isBlank()) "live" else rawPath
        val tcUrl = "${if (isTls) "rtmps" else "rtmp"}://$host:$port/$appName"

        val sock = if (isTls) {
            SSLSocketFactory.getDefault().createSocket(host, port)
        } else {
            Socket().apply { connect(InetSocketAddress(host, port), 6000) }
        }
        sock.soTimeout = 7000
        sock.tcpNoDelay = true
        socket = sock
        input = DataInputStream(BufferedInputStream(sock.getInputStream()))
        output = BufferedOutputStream(sock.getOutputStream(), 16384)

        performHandshake()

        // Increase chunk size to 4096 bytes for efficient video packets
        sendSetChunkSize(4096)

        // 1. connect
        val connectCmd = buildAmf0 {
            writeString("connect")
            writeNumber(1.0)
            writeObjectStart()
            writeProp("app", appName)
            writeProp("type", "nonprivate")
            writeProp("flashVer", "FMLE/3.0 (compatible; KrappyLife/1.0)")
            writeProp("tcUrl", tcUrl)
            writePropBool("fpad", false)
            writePropNum("capabilities", 15.0)
            writePropNum("audioCodecs", 0.0)
            writePropNum("videoCodecs", 128.0)
            writePropNum("videoFunction", 1.0)
            writePropNum("objectEncoding", 0.0)
            writeObjectEnd()
        }
        sendChunkedMessage(csid = 3, timestampMs = 0, msgType = 20, streamId = 0, payload = connectCmd)
        drainServerAck(expectedTxId = 1.0)

        // 2. releaseStream + FCPublish (expected by YouTube/Twitch/Facebook RTMP ingest)
        sendChunkedMessage(3, 0, 20, 0, buildAmf0 {
            writeString("releaseStream")
            writeNumber(2.0)
            writeNull()
            writeString(streamKey)
        })
        sendChunkedMessage(3, 0, 20, 0, buildAmf0 {
            writeString("FCPublish")
            writeNumber(3.0)
            writeNull()
            writeString(streamKey)
        })

        // 3. createStream
        sendChunkedMessage(3, 0, 20, 0, buildAmf0 {
            writeString("createStream")
            writeNumber(4.0)
            writeNull()
        })
        streamId = drainServerAck(expectedTxId = 4.0) ?: 1

        // 4. publish
        sendChunkedMessage(8, 0, 20, streamId, buildAmf0 {
            writeString("publish")
            writeNumber(5.0)
            writeNull()
            writeString(streamKey)
            writeString("live")
        })
        drainBriefStatus()

        // 5. @setDataFrame -> onMetaData
        val metadata = buildAmf0 {
            writeString("@setDataFrame")
            writeString("onMetaData")
            writeEcmaArrayHeader(5)
            writePropNum("width", width.toDouble())
            writePropNum("height", height.toDouble())
            writePropNum("videodatarate", (videoBitrate / 1000).toDouble())
            writePropNum("framerate", fps.toDouble())
            writePropNum("videocodecid", 7.0)
            writeObjectEnd()
        }
        sendChunkedMessage(4, 0, 18, streamId, metadata)
    }

    fun sendAvcSequenceHeader(spsRaw: ByteArray, ppsRaw: ByteArray, tsMs: Int): Long {
        val sps = splitAnnexBNalus(spsRaw).firstOrNull() ?: spsRaw
        val pps = splitAnnexBNalus(ppsRaw).firstOrNull() ?: ppsRaw
        if (sps.size < 4) return 0L

        val out = ByteArrayOutputStream(16 + sps.size + pps.size)
        // FLV Video Tag: keyframe(1) + AVC(7) -> 0x17, AVCPacketType=0 (SeqHeader), CompositionTime=0
        out.write(byteArrayOf(0x17, 0x00, 0x00, 0x00, 0x00))
        // AVCDecoderConfigurationRecord
        out.write(0x01)
        out.write(sps[1].toInt())
        out.write(sps[2].toInt())
        out.write(sps[3].toInt())
        out.write(0xFF) // lengthSizeMinusOne = 3 (4-byte NALU lengths)
        out.write(0xE1) // numOfSequenceParameterSets = 1
        out.write((sps.size ushr 8) and 0xFF)
        out.write(sps.size and 0xFF)
        out.write(sps)
        out.write(0x01) // numOfPictureParameterSets = 1
        out.write((pps.size ushr 8) and 0xFF)
        out.write(pps.size and 0xFF)
        out.write(pps)

        val packet = out.toByteArray()
        sendChunkedMessage(csid = 6, timestampMs = tsMs, msgType = 9, streamId = streamId, payload = packet)
        return packet.size.toLong()
    }

    fun sendAvcVideoFrame(annexB: ByteArray, isKeyFrame: Boolean, tsMs: Int): Long {
        val nalus = splitAnnexBNalus(annexB)
        val body = ByteArrayOutputStream(annexB.size + 16)
        body.write(if (isKeyFrame) 0x17 else 0x27)
        body.write(0x01) // AVC NALU
        body.write(0x00)
        body.write(0x00)
        body.write(0x00)
        var wroteNalu = false
        for (nalu in nalus) {
            if (nalu.isEmpty()) continue
            val len = nalu.size
            body.write((len ushr 24) and 0xFF)
            body.write((len ushr 16) and 0xFF)
            body.write((len ushr 8) and 0xFF)
            body.write(len and 0xFF)
            body.write(nalu)
            wroteNalu = true
        }
        if (!wroteNalu) return 0L
        val packet = body.toByteArray()
        sendChunkedMessage(csid = 6, timestampMs = tsMs, msgType = 9, streamId = streamId, payload = packet)
        return packet.size.toLong()
    }

    fun close() {
        runCatching { socket?.close() }
        socket = null
    }

    private fun performHandshake() {
        val c1 = ByteArray(1536)
        Random().nextBytes(c1)
        c1[0] = 0; c1[1] = 0; c1[2] = 0; c1[3] = 0
        c1[4] = 0; c1[5] = 0; c1[6] = 0; c1[7] = 0

        output.write(0x03)
        output.write(c1)
        output.flush()

        val s0 = input.readByte().toInt()
        if (s0 != 0x03) throw IOException("Unsupported RTMP version: $s0")
        val s1 = ByteArray(1536)
        input.readFully(s1)
        val s2 = ByteArray(1536)
        input.readFully(s2)

        output.write(s1)
        output.flush()
    }

    private fun sendSetChunkSize(newSize: Int) {
        val payload = byteArrayOf(
            ((newSize ushr 24) and 0x7F).toByte(),
            ((newSize ushr 16) and 0xFF).toByte(),
            ((newSize ushr 8) and 0xFF).toByte(),
            (newSize and 0xFF).toByte(),
        )
        sendChunkedMessage(csid = 2, timestampMs = 0, msgType = 1, streamId = 0, payload = payload)
        outChunkSize = newSize
    }

    private fun sendChunkedMessage(
        csid: Int,
        timestampMs: Int,
        msgType: Int,
        streamId: Int,
        payload: ByteArray,
    ) {
        val len = payload.size
        // Basic header (fmt=0)
        output.write(csid and 0x3F)
        // Message header (11 bytes): 3-byte timestamp, 3-byte len, 1-byte type, 4-byte LE streamId
        val ts = min(timestampMs, 0xFFFFFF)
        output.write((ts ushr 16) and 0xFF)
        output.write((ts ushr 8) and 0xFF)
        output.write(ts and 0xFF)
        output.write((len ushr 16) and 0xFF)
        output.write((len ushr 8) and 0xFF)
        output.write(len and 0xFF)
        output.write(msgType and 0xFF)
        output.write(streamId and 0xFF)
        output.write((streamId ushr 8) and 0xFF)
        output.write((streamId ushr 16) and 0xFF)
        output.write((streamId ushr 24) and 0xFF)

        var offset = 0
        while (offset < len) {
            val slice = min(outChunkSize, len - offset)
            output.write(payload, offset, slice)
            offset += slice
            if (offset < len) {
                output.write(0xC0 or (csid and 0x3F))
            }
        }
        output.flush()
    }

    private fun drainServerAck(expectedTxId: Double): Int? {
        val deadline = System.currentTimeMillis() + 5000L
        val lastLen = IntArray(64)
        val lastType = IntArray(64)
        val buffers = Array<ByteArrayOutputStream?>(64) { null }

        while (System.currentTimeMillis() < deadline) {
            val basic = try {
                input.readUnsignedByte()
            } catch (_: EOFException) {
                throw IOException("RTMP server closed connection")
            }
            val fmt = (basic ushr 6) and 0x03
            val csid = (basic and 0x3F).coerceIn(0, 63)
            when (fmt) {
                0 -> {
                    input.skipBytes(3) // ts
                    lastLen[csid] = readUInt24()
                    lastType[csid] = input.readUnsignedByte()
                    input.skipBytes(4) // streamId
                }
                1 -> {
                    input.skipBytes(3)
                    lastLen[csid] = readUInt24()
                    lastType[csid] = input.readUnsignedByte()
                }
                2 -> {
                    input.skipBytes(3)
                }
                3 -> Unit
            }

            val targetLen = lastLen[csid]
            val buf = buffers[csid] ?: ByteArrayOutputStream(max(128, targetLen)).also { buffers[csid] = it }
            val toRead = min(inChunkSize, targetLen - buf.size()).coerceAtLeast(0)
            if (toRead > 0) {
                val chunk = ByteArray(toRead)
                input.readFully(chunk)
                buf.write(chunk)
            }

            if (buf.size() >= targetLen) {
                val msg = buf.toByteArray()
                buffers[csid] = null
                val type = lastType[csid]
                if (type == 1 && msg.size >= 4) {
                    inChunkSize = ((msg[0].toInt() and 0x7F) shl 24) or
                        ((msg[1].toInt() and 0xFF) shl 16) or
                        ((msg[2].toInt() and 0xFF) shl 8) or
                        (msg[3].toInt() and 0xFF)
                } else if (type == 20 && msg.isNotEmpty()) {
                    val decoded = parseSimpleAmf0Command(msg)
                    if (decoded.first == "_error") {
                        throw IOException("RTMP server rejected command (tx=${decoded.second})")
                    }
                    if (decoded.first == "_result" && decoded.second == expectedTxId) {
                        return decoded.third?.toInt()
                    }
                }
            }
        }
        return null
    }

    private fun drainBriefStatus() {
        runCatching {
            val prevTimeout = socket?.soTimeout ?: 7000
            socket?.soTimeout = 450
            try {
                if (input.available() > 0) {
                    drainServerAck(expectedTxId = -999.0)
                }
            } catch (_: Throwable) {
                // Non-fatal timeout while checking immediate publish status
            } finally {
                socket?.soTimeout = prevTimeout
            }
        }
    }

    private fun readUInt24(): Int {
        val b0 = input.readUnsignedByte()
        val b1 = input.readUnsignedByte()
        val b2 = input.readUnsignedByte()
        return (b0 shl 16) or (b1 shl 8) or b2
    }

    private fun parseSimpleAmf0Command(bytes: ByteArray): Triple<String, Double, Double?> {
        var pos = 0
        fun readStr(): String {
            if (pos >= bytes.size || bytes[pos] != 0x02.toByte()) return ""
            pos++
            if (pos + 2 > bytes.size) return ""
            val len = ((bytes[pos].toInt() and 0xFF) shl 8) or (bytes[pos + 1].toInt() and 0xFF)
            pos += 2
            val end = (pos + len).coerceAtMost(bytes.size)
            val s = String(bytes, pos, end - pos, Charsets.UTF_8)
            pos = end
            return s
        }
        fun readNum(): Double? {
            if (pos >= bytes.size || bytes[pos] != 0x00.toByte() || pos + 9 > bytes.size) return null
            pos++
            var bits = 0L
            for (i in 0 until 8) {
                bits = (bits shl 8) or (bytes[pos + i].toLong() and 0xFFL)
            }
            pos += 8
            return java.lang.Double.longBitsToDouble(bits)
        }
        val cmd = readStr()
        val tx = readNum() ?: -1.0
        if (pos < bytes.size && bytes[pos] == 0x05.toByte()) pos++
        val trailingNum = readNum()
        return Triple(cmd, tx, trailingNum)
    }

    private class Amf0Writer {
        private val out = ByteArrayOutputStream(256)
        fun writeString(value: String) {
            val b = value.toByteArray(Charsets.UTF_8)
            out.write(0x02)
            out.write((b.size ushr 8) and 0xFF)
            out.write(b.size and 0xFF)
            out.write(b)
        }
        fun writeNumber(value: Double) {
            out.write(0x00)
            val bits = java.lang.Double.doubleToRawLongBits(value)
            for (shift in 56 downTo 0 step 8) {
                out.write(((bits ushr shift) and 0xFFL).toInt())
            }
        }
        fun writeBoolean(value: Boolean) {
            out.write(0x01)
            out.write(if (value) 1 else 0)
        }
        fun writeNull() {
            out.write(0x05)
        }
        fun writeObjectStart() {
            out.write(0x03)
        }
        fun writeEcmaArrayHeader(count: Int) {
            out.write(0x08)
            out.write((count ushr 24) and 0xFF)
            out.write((count ushr 16) and 0xFF)
            out.write((count ushr 8) and 0xFF)
            out.write(count and 0xFF)
        }
        private fun writeKey(key: String) {
            val b = key.toByteArray(Charsets.UTF_8)
            out.write((b.size ushr 8) and 0xFF)
            out.write(b.size and 0xFF)
            out.write(b)
        }
        fun writeProp(key: String, value: String) {
            writeKey(key)
            writeString(value)
        }
        fun writePropNum(key: String, value: Double) {
            writeKey(key)
            writeNumber(value)
        }
        fun writePropBool(key: String, value: Boolean) {
            writeKey(key)
            writeBoolean(value)
        }
        fun writeObjectEnd() {
            out.write(0x00)
            out.write(0x00)
            out.write(0x09)
        }
        fun toByteArray(): ByteArray = out.toByteArray()
    }

    private inline fun buildAmf0(block: Amf0Writer.() -> Unit): ByteArray =
        Amf0Writer().apply(block).toByteArray()
}
