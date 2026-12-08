package com.example.scanner

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class NowPlayingSource {
    SCANNER,
    LA_RADIO,
}

enum class ScannerAction {
    PLAY,
    PAUSE,
    TOGGLE_PLAY_PAUSE,
    TOGGLE_MUTE,
    CYCLE_CHANNEL,
    PREV_CHANNEL,
    TOGGLE_POWER,
    REPLAY_DISPATCH,
    TOGGLE_BOOMBOX,
    NEXT_RADIO_STATION,
    PREV_RADIO_STATION,
    SWITCH_MEDIA_SOURCE,
    OPEN_SCANNER,
}

data class ScannerNotificationSnapshot(
    val powerOn: Boolean = false,
    val isMuted: Boolean = false,
    val channelCode: String = "CH-02",
    val frequencyMhz: String = "506.987 MHz",
    val areaTag: String = "SKID",
    val agencyBadge: String = "PD",
    val heatLevel: Int = 0,
    val batteryPct: Int = 100,
    val proScannerUnlocked: Boolean = false,
    val transmission: String = "SCANNING 240 E 6TH ST...",
    val patrolEtaSec: Int? = null,
    val isSwatRaid: Boolean = false,
    val policeDoorStatus: String? = null,
    val isRaidOrKnockAlert: Boolean = false,
    val activeSource: NowPlayingSource = NowPlayingSource.SCANNER,
    val boomboxOwned: Boolean = false,
    val boomboxPlaying: Boolean = false,
    val boomboxStationTitle: String = "KPWR POWER 106",
    val boomboxFrequency: String = "105.9 FM",
    val boomboxGenre: String = "LA HIP-HOP",
) {
    val isMediaActive: Boolean
        get() = when (activeSource) {
            NowPlayingSource.SCANNER -> powerOn && !isMuted
            NowPlayingSource.LA_RADIO -> boomboxPlaying && !isMuted
        }
}

object ScannerServiceBridge {
    private val _snapshot = MutableStateFlow(ScannerNotificationSnapshot())
    val snapshot: StateFlow<ScannerNotificationSnapshot> = _snapshot.asStateFlow()

    private val _actions = MutableSharedFlow<ScannerAction>(extraBufferCapacity = 24)
    val actions: SharedFlow<ScannerAction> = _actions.asSharedFlow()

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    fun updateSnapshot(next: ScannerNotificationSnapshot) {
        _snapshot.value = next
    }

    fun emitAction(action: ScannerAction) {
        _actions.tryEmit(action)
    }

    fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }
}

class PoliceScannerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectJob: Job? = null
    private var mediaSession: MediaSession? = null
    private var notificationManager: NotificationManager? = null

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ensureNotificationChannel()
        initMediaSession()
        ScannerServiceBridge.setServiceRunning(true)

        collectJob = serviceScope.launch {
            ScannerServiceBridge.snapshot.collect { snap ->
                updateMediaSessionState(snap)
                runCatching {
                    val notif = buildScannerNotification(snap)
                    notificationManager?.notify(NOTIFICATION_ID, notif)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopScannerForeground()
                return START_NOT_STICKY
            }
            ACTION_PLAY_PAUSE -> {
                ScannerServiceBridge.emitAction(ScannerAction.TOGGLE_PLAY_PAUSE)
            }
            ACTION_PREV -> {
                val src = ScannerServiceBridge.snapshot.value.activeSource
                ScannerServiceBridge.emitAction(
                    if (src == NowPlayingSource.LA_RADIO) {
                        ScannerAction.PREV_RADIO_STATION
                    } else {
                        ScannerAction.PREV_CHANNEL
                    },
                )
            }
            ACTION_NEXT_CHANNEL -> {
                val src = ScannerServiceBridge.snapshot.value.activeSource
                ScannerServiceBridge.emitAction(
                    if (src == NowPlayingSource.LA_RADIO) {
                        ScannerAction.NEXT_RADIO_STATION
                    } else {
                        ScannerAction.CYCLE_CHANNEL
                    },
                )
            }
            ACTION_TOGGLE_MUTE -> {
                ScannerServiceBridge.emitAction(ScannerAction.TOGGLE_MUTE)
            }
            ACTION_TOGGLE_POWER -> {
                ScannerServiceBridge.emitAction(ScannerAction.TOGGLE_POWER)
            }
        }

        val snap = ScannerServiceBridge.snapshot.value
        updateMediaSessionState(snap)
        val notification = buildScannerNotification(snap)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        ScannerServiceBridge.setServiceRunning(false)
        collectJob?.cancel()
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        mediaSession = null
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun stopScannerForeground() {
        ScannerServiceBridge.setServiceRunning(false)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
        stopSelf()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = notificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "KRAPPY Life — Now Playing & Scanner",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Now Playing media controls for APX-9500 Police Scanner & LA Radio"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun initMediaSession() {
        val session = MediaSession(this, "KrappyNowPlayingMedia")
        session.setCallback(
            object : MediaSession.Callback() {
                override fun onPlay() {
                    ScannerServiceBridge.emitAction(ScannerAction.PLAY)
                }

                override fun onPause() {
                    ScannerServiceBridge.emitAction(ScannerAction.PAUSE)
                }

                override fun onSkipToNext() {
                    val src = ScannerServiceBridge.snapshot.value.activeSource
                    ScannerServiceBridge.emitAction(
                        if (src == NowPlayingSource.LA_RADIO) {
                            ScannerAction.NEXT_RADIO_STATION
                        } else {
                            ScannerAction.CYCLE_CHANNEL
                        },
                    )
                }

                override fun onSkipToPrevious() {
                    val src = ScannerServiceBridge.snapshot.value.activeSource
                    ScannerServiceBridge.emitAction(
                        if (src == NowPlayingSource.LA_RADIO) {
                            ScannerAction.PREV_RADIO_STATION
                        } else {
                            ScannerAction.PREV_CHANNEL
                        },
                    )
                }

                override fun onStop() {
                    ScannerServiceBridge.emitAction(ScannerAction.PAUSE)
                }
            },
        )
        session.isActive = true
        mediaSession = session
    }

    private fun updateMediaSessionState(snap: ScannerNotificationSnapshot) {
        val session = mediaSession ?: return
        val playbackActions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_STOP

        val playbackState = if (snap.isMediaActive) {
            PlaybackState.STATE_PLAYING
        } else {
            PlaybackState.STATE_PAUSED
        }

        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(playbackActions)
                .setState(playbackState, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1.0f)
                .build(),
        )

        val alertTag = when {
            snap.isSwatRaid -> "SWAT RAID — DET. ALUOTTO!"
            snap.isRaidOrKnockAlert -> snap.policeDoorStatus ?: "DOOR KNOCK / RAID ALERT!"
            snap.patrolEtaSec != null -> "LAPD PATROL INBOUND ${snap.patrolEtaSec}s"
            else -> "HEAT ${snap.heatLevel}/5 • ${if (snap.proScannerUnlocked) "PRO INF" else "BATT ${snap.batteryPct}%"}"
        }

        val largeArt = runCatching {
            BitmapFactory.decodeResource(resources, R.mipmap.ic_launcher)
        }.getOrNull()

        val metaTitle = if (snap.activeSource == NowPlayingSource.LA_RADIO) {
            "${snap.boomboxStationTitle} • ${snap.boomboxFrequency}"
        } else {
            "${snap.channelCode} (${snap.areaTag}) • ${snap.frequencyMhz}"
        }
        val metaArtist = if (snap.activeSource == NowPlayingSource.LA_RADIO) {
            "LA Radio Boombox • ${snap.boomboxGenre}"
        } else {
            "KRAPPY Life — APX-9500 Police Scanner"
        }
        val metaAlbum = if (snap.activeSource == NowPlayingSource.LA_RADIO) {
            if (snap.boomboxPlaying) "NOW PLAYING • LA BOOMBOX" else "PAUSED • LA BOOMBOX"
        } else {
            alertTag
        }

        val metaBuilder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, metaTitle)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, metaArtist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, metaAlbum)
            .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, snap.transmission)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, -1L)
        if (largeArt != null) {
            metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, largeArt)
        }
        session.setMetadata(metaBuilder.build())
    }

    private fun buildScannerNotification(snap: ScannerNotificationSnapshot): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_SCANNER, true)
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val prevPendingIntent = PendingIntent.getService(
            this,
            103,
            Intent(this, PoliceScannerService::class.java).apply { action = ACTION_PREV },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val playPausePendingIntent = PendingIntent.getService(
            this,
            104,
            Intent(this, PoliceScannerService::class.java).apply { action = ACTION_PLAY_PAUSE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val nextChPendingIntent = PendingIntent.getService(
            this,
            102,
            Intent(this, PoliceScannerService::class.java).apply { action = ACTION_NEXT_CHANNEL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val mutePendingIntent = PendingIntent.getService(
            this,
            101,
            Intent(this, PoliceScannerService::class.java).apply { action = ACTION_TOGGLE_MUTE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val prevAction = Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_media_prev),
            if (snap.activeSource == NowPlayingSource.LA_RADIO) "PREV" else "CH-",
            prevPendingIntent,
        ).build()

        val playPauseIconRes = if (snap.isMediaActive) R.drawable.ic_media_pause else R.drawable.ic_media_play
        val playPauseTitle = if (snap.isMediaActive) "PAUSE" else "PLAY"
        val playPauseAction = Notification.Action.Builder(
            Icon.createWithResource(this, playPauseIconRes),
            playPauseTitle,
            playPausePendingIntent,
        ).build()

        val nextChAction = Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_media_next),
            if (snap.activeSource == NowPlayingSource.LA_RADIO) "NEXT" else "CH+",
            nextChPendingIntent,
        ).build()

        val muteAction = Notification.Action.Builder(
            Icon.createWithResource(this, if (snap.isMuted) R.drawable.ic_media_unmute else R.drawable.ic_media_mute),
            if (snap.isMuted) "UNMUTE" else "MUTE",
            mutePendingIntent,
        ).build()

        val title = when {
            snap.isSwatRaid || snap.isRaidOrKnockAlert -> "⚠ KRAPPY Life — RAID ALERT"
            snap.activeSource == NowPlayingSource.LA_RADIO -> "♫ ${snap.boomboxStationTitle} (${snap.boomboxFrequency})"
            else -> "${snap.channelCode} • ${snap.frequencyMhz}"
        }

        val batteryLabel = if (snap.proScannerUnlocked) "PRO ∞" else "${snap.batteryPct}%"
        val statusSegment = when {
            snap.isSwatRaid -> "SWAT BREACH • DET. ALUOTTO"
            !snap.policeDoorStatus.isNullOrBlank() -> snap.policeDoorStatus
            snap.patrolEtaSec != null -> "LAPD ETA ${snap.patrolEtaSec}s"
            snap.activeSource == NowPlayingSource.LA_RADIO -> if (snap.boomboxPlaying) snap.boomboxGenre else "PAUSED"
            !snap.powerOn -> "POWER OFF"
            snap.isMuted -> "MUTED"
            else -> "LIVE"
        }

        val summaryLine = if (snap.activeSource == NowPlayingSource.LA_RADIO) {
            "LA RADIO • $statusSegment • ${snap.channelCode} ${if (snap.powerOn) "SCANNER ON" else "STANDBY"}"
        } else {
            "[${snap.areaTag}/${snap.agencyBadge}] • HEAT ${snap.heatLevel}/5 • $batteryLabel • $statusSegment"
        }

        val accentColor = when {
            snap.isSwatRaid || snap.isRaidOrKnockAlert -> 0xFF7F1D1D.toInt()
            snap.patrolEtaSec != null || snap.heatLevel >= 4 -> 0xFF6B3A00.toInt()
            snap.activeSource == NowPlayingSource.LA_RADIO -> 0xFF1F1638.toInt()
            else -> 0xFF0C2213.toInt()
        }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        builder
            .setSmallIcon(android.R.drawable.stat_sys_headset)
            .setContentTitle(title)
            .setContentText(summaryLine)
            .setSubText(
                if (snap.activeSource == NowPlayingSource.LA_RADIO) snap.boomboxFrequency else snap.channelCode,
            )
            .setContentIntent(openPendingIntent)
            .setOngoing(snap.isMediaActive || snap.powerOn || snap.boomboxPlaying)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setColor(accentColor)
            .addAction(prevAction)
            .addAction(playPauseAction)
            .addAction(nextChAction)
            .addAction(muteAction)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setColorized(true)
        }

        val token = mediaSession?.sessionToken
        if (token != null) {
            builder.style = Notification.MediaStyle()
                .setMediaSession(token)
                .setShowActionsInCompactView(0, 1, 2)
        } else {
            builder.style = Notification.BigTextStyle()
                .bigText("$summaryLine\n${snap.transmission}")
                .setBigContentTitle(title)
        }

        return builder.build()
    }

    companion object {
        const val CHANNEL_ID = "krappy_police_scanner"
        const val NOTIFICATION_ID = 2406
        const val EXTRA_OPEN_SCANNER = "extra_open_scanner"

        const val ACTION_START_OR_UPDATE = "com.example.scanner.ACTION_START_OR_UPDATE"
        const val ACTION_STOP = "com.example.scanner.ACTION_STOP"
        const val ACTION_TOGGLE_MUTE = "com.example.scanner.ACTION_TOGGLE_MUTE"
        const val ACTION_NEXT_CHANNEL = "com.example.scanner.ACTION_NEXT_CHANNEL"
        const val ACTION_PREV = "com.example.scanner.ACTION_PREV"
        const val ACTION_PLAY_PAUSE = "com.example.scanner.ACTION_PLAY_PAUSE"
        const val ACTION_TOGGLE_POWER = "com.example.scanner.ACTION_TOGGLE_POWER"

        fun startOrUpdate(context: Context) {
            val intent = Intent(context, PoliceScannerService::class.java).apply {
                action = ACTION_START_OR_UPDATE
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, PoliceScannerService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching {
                context.startService(intent)
            }
        }
    }
}
