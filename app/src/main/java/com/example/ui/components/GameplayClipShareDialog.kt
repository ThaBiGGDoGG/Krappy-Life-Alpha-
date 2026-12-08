package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.KrappySave
import com.example.social.DiscordPresenceManager
import com.example.social.DiscordPresencePayload
import com.example.social.ExportedShareMedia
import com.example.social.GameplayReplayRecorder
import com.example.social.GameplayShareExporter
import com.example.social.LiveGameplayStreamer
import com.example.social.LiveStreamConfig
import com.example.social.LiveStreamPlatform
import com.example.social.LiveStreamPrefsStore
import com.example.social.ShareCaptureMode
import com.example.social.SocialConnectionsManager
import com.example.social.SocialPlatform
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ConcreteSurface
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import kotlinx.coroutines.launch

@Composable
fun GameplayClipShareDialog(
    payload: DiscordPresencePayload?,
    save: KrappySave,
    recorder: GameplayReplayRecorder,
    liveStreamer: LiveGameplayStreamer,
    initialGameBitmap: Bitmap?,
    discordWebhookUrl: String,
    onDiscordWebhookUpdated: (String) -> Unit,
    openLiveTabInitially: Boolean = false,
    preferVideoTabInitially: Boolean = false,
    arcadeGameTitle: String? = null,
    arcadeHighlightSummary: String? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedMode by remember(openLiveTabInitially, preferVideoTabInitially) {
        mutableStateOf(
            when {
                openLiveTabInitially -> ShareCaptureMode.LIVE_STREAM
                preferVideoTabInitially -> ShareCaptureMode.GAMEPLAY_CLIP_30S
                else -> ShareCaptureMode.STATS_SCREENSHOT
            }
        )
    }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var isExporting by remember { mutableStateOf(true) }
    var exportedMedia by remember { mutableStateOf<ExportedShareMedia?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isUploadingDiscord by remember { mutableStateOf(false) }

    var expandedConnectPlatform by remember { mutableStateOf<SocialPlatform?>(null) }
    var connections by remember { mutableStateOf(SocialConnectionsManager.loadAll(context)) }
    var handleDraft by remember { mutableStateOf("") }
    var webhookDraft by remember(discordWebhookUrl) { mutableStateOf(discordWebhookUrl) }

    // Live Stream state & config
    val liveState by liveStreamer.state.collectAsState()
    var liveConfig by remember { mutableStateOf(LiveStreamPrefsStore.load(context)) }
    var showStreamKey by remember { mutableStateOf(false) }

    val bufferedSeconds by recorder.bufferedSeconds.collectAsState()
    val arcadeBufferedSeconds by recorder.arcadeBufferedSeconds.collectAsState()

    val shareCaption = remember(payload, save, selectedMode, exportedMedia, arcadeGameTitle, arcadeHighlightSummary) {
        val header = when {
            !arcadeGameTitle.isNullOrBlank() && selectedMode == ShareCaptureMode.GAMEPLAY_CLIP_30S -> {
                val secs = exportedMedia?.durationSeconds?.coerceAtLeast(1)
                    ?: arcadeBufferedSeconds.coerceAtLeast(bufferedSeconds).coerceAtLeast(1)
                val summarySuffix = arcadeHighlightSummary?.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()
                "🎬 $arcadeGameTitle Highlight Reel (${secs}s)$summarySuffix"
            }
            !arcadeGameTitle.isNullOrBlank() -> {
                val summarySuffix = arcadeHighlightSummary?.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()
                "📸 $arcadeGameTitle Screenshot$summarySuffix"
            }
            selectedMode == ShareCaptureMode.STATS_SCREENSHOT -> {
                "📸 Krappy Life Live Stats Snapshot — Day ${save.dayCount}"
            }
            else -> {
                val secs = exportedMedia?.durationSeconds?.coerceAtLeast(1) ?: bufferedSeconds.coerceAtLeast(1)
                "🎬 Last ${secs}s Gameplay Highlight — Krappy Life (Day ${save.dayCount})"
            }
        }
        val body = payload?.fullShareMessage ?: buildString {
            appendLine("📍 240 E 6th St, DTLA")
            appendLine("❤️ Health: ${save.energy.toInt()}% • 🍔 Hunger: ${save.hunger.toInt()}% • 💵 Cash: \$${save.coins}")
            append(DiscordPresencePayload.SHARE_HASHTAGS)
        }
        "$header\n$body"
    }

    LaunchedEffect(selectedMode, refreshNonce, initialGameBitmap, arcadeGameTitle) {
        if (selectedMode == ShareCaptureMode.LIVE_STREAM) {
            isExporting = false
            return@LaunchedEffect
        }
        isExporting = true
        exportedMedia = when (selectedMode) {
            ShareCaptureMode.STATS_SCREENSHOT -> {
                GameplayShareExporter.exportStatsScreenshot(
                    context = context,
                    capturedGameBitmap = initialGameBitmap,
                    save = save,
                    payload = payload,
                )
            }
            ShareCaptureMode.GAMEPLAY_CLIP_30S -> {
                GameplayShareExporter.exportLast30SecondsClip(
                    context = context,
                    recorder = recorder,
                    fallbackBitmap = initialGameBitmap,
                    save = save,
                    payload = payload,
                    arcadeTitle = arcadeGameTitle,
                    arcadeSummary = arcadeHighlightSummary,
                )
            }
            ShareCaptureMode.LIVE_STREAM -> exportedMedia
        }
        isExporting = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = BrickDark,
            border = BorderStroke(2.dp, if (liveState.isLive) NeonRed else BorderPixel),
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp)
                .testTag("gameplay_clip_share_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = if (liveState.isLive) Icons.Default.RadioButtonChecked else Icons.Default.Share,
                            contentDescription = null,
                            tint = if (liveState.isLive) NeonRed else StreetAmber,
                        )
                        Column {
                            Text(
                                text = "SHARE & LIVE STREAM",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ChalkWhite,
                            )
                            Text(
                                text = "Screen PNG, 30s Replay MP4, or Live RTMP/Discord",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChalkWhite.copy(alpha = 0.72f),
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_close_share_dialog"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close share dialog", tint = ChalkWhite)
                    }
                }

                // 3-Mode Switcher: Stats PNG | Last 30s MP4 | Go Live
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val isStats = selectedMode == ShareCaptureMode.STATS_SCREENSHOT
                    val isClip = selectedMode == ShareCaptureMode.GAMEPLAY_CLIP_30S
                    val isLiveTab = selectedMode == ShareCaptureMode.LIVE_STREAM

                    Button(
                        onClick = { selectedMode = ShareCaptureMode.STATS_SCREENSHOT },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isStats) StreetAmber else SteelPanel,
                            contentColor = if (isStats) AsphaltBlack else ChalkWhite,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_mode_stats_screenshot"),
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "SCREEN",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Button(
                        onClick = { selectedMode = ShareCaptureMode.GAMEPLAY_CLIP_30S },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isClip) RainCyan else SteelPanel,
                            contentColor = if (isClip) AsphaltBlack else ChalkWhite,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_mode_clip_30s"),
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (!arcadeGameTitle.isNullOrBlank()) {
                                "REEL (${arcadeBufferedSeconds.coerceAtLeast(bufferedSeconds).coerceIn(1, 45)}s)"
                            } else {
                                "30s (${bufferedSeconds.coerceIn(1, 30)}s)"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Button(
                        onClick = { selectedMode = ShareCaptureMode.LIVE_STREAM },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLiveTab || liveState.isLive) NeonRed else SteelPanel,
                            contentColor = ChalkWhite,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_mode_go_live"),
                    ) {
                        Icon(Icons.Default.RadioButtonChecked, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (liveState.isLive) "LIVE!" else "GO LIVE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (selectedMode == ShareCaptureMode.LIVE_STREAM) {
                    // LIVE STREAMING PANEL
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ConcreteSurface, RoundedCornerShape(8.dp))
                            .border(
                                width = 1.5.dp,
                                color = if (liveState.isLive) NeonRed else BorderPixel,
                                shape = RoundedCornerShape(8.dp),
                            )
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Status Banner
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AsphaltBlack, RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                liveState.isLive -> NeonRed
                                                liveState.isConnecting -> StreetAmber
                                                else -> BodegaGreen
                                            }
                                        ),
                                )
                                Column {
                                    Text(
                                        text = liveState.statusMessage,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (liveState.isLive) NeonRed else ChalkWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val statsLine = if (liveState.isLive || liveState.framesSent > 0) {
                                        "Time ${liveState.elapsedSeconds}s • ${liveState.framesSent} frames • ${liveState.bytesSentKb} KB sent"
                                    } else {
                                        "Streams live H.264 gameplay directly from your screen"
                                    }
                                    Text(
                                        text = statsLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChalkWhite.copy(alpha = 0.7f),
                                    )
                                }
                            }
                        }

                        if (!liveState.lastError.isNullOrBlank()) {
                            Text(
                                text = liveState.lastError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonRed,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(AsphaltBlack.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                    .padding(8.dp),
                            )
                        }

                        Text(
                            text = "SELECT STREAMING DESTINATION",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = StreetAmber,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            LiveStreamPlatform.entries.forEach { plat ->
                                val isSel = liveConfig.platform == plat
                                Button(
                                    enabled = !liveState.isLive && !liveState.isConnecting,
                                    onClick = {
                                        val loaded = LiveStreamPrefsStore.loadForPlatform(context, plat)
                                        liveConfig = loaded.copy(streamTitle = liveConfig.streamTitle)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSel) Color(plat.accentHex) else SteelPanel,
                                        contentColor = ChalkWhite,
                                    ),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_live_platform_${plat.name.lowercase()}"),
                                ) {
                                    Text(
                                        text = plat.displayName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = liveConfig.streamTitle,
                            onValueChange = { liveConfig = liveConfig.copy(streamTitle = it) },
                            singleLine = true,
                            enabled = !liveState.isLive,
                            label = { Text("Live Stream Title", fontSize = 11.sp) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = ChalkWhite,
                                unfocusedTextColor = ChalkWhite,
                                focusedBorderColor = StreetAmber,
                                unfocusedBorderColor = BorderPixel,
                                focusedLabelColor = StreetAmber,
                                unfocusedLabelColor = ChalkWhite.copy(alpha = 0.7f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (liveConfig.platform.usesDiscordWebhook) {
                            OutlinedTextField(
                                value = webhookDraft,
                                onValueChange = {
                                    webhookDraft = it
                                    onDiscordWebhookUpdated(it.trim())
                                },
                                singleLine = true,
                                enabled = !liveState.isLive,
                                label = { Text("Discord Live Feed Webhook URL", fontSize = 11.sp) },
                                placeholder = { Text("https://discord.com/api/webhooks/...", fontSize = 11.sp) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = ChalkWhite,
                                    unfocusedTextColor = ChalkWhite,
                                    focusedBorderColor = BodegaGreen,
                                    unfocusedBorderColor = BorderPixel,
                                    focusedLabelColor = BodegaGreen,
                                    unfocusedLabelColor = ChalkWhite.copy(alpha = 0.7f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_live_discord_webhook"),
                            )
                        } else {
                            OutlinedTextField(
                                value = liveConfig.rtmpUrl,
                                onValueChange = { liveConfig = liveConfig.copy(rtmpUrl = it) },
                                singleLine = true,
                                enabled = !liveState.isLive,
                                label = { Text("${liveConfig.platform.displayName} RTMP / RTMPS Server URL", fontSize = 11.sp) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = ChalkWhite,
                                    unfocusedTextColor = ChalkWhite,
                                    focusedBorderColor = RainCyan,
                                    unfocusedBorderColor = BorderPixel,
                                    focusedLabelColor = RainCyan,
                                    unfocusedLabelColor = ChalkWhite.copy(alpha = 0.7f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_live_rtmp_url"),
                            )

                            OutlinedTextField(
                                value = liveConfig.streamKey,
                                onValueChange = { liveConfig = liveConfig.copy(streamKey = it) },
                                singleLine = true,
                                enabled = !liveState.isLive,
                                visualTransformation = if (showStreamKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showStreamKey = !showStreamKey }) {
                                        Icon(
                                            imageVector = if (showStreamKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (showStreamKey) "Hide stream key" else "Show stream key",
                                            tint = ChalkWhite,
                                        )
                                    }
                                },
                                label = { Text("${liveConfig.platform.displayName} Stream Key", fontSize = 11.sp) },
                                placeholder = { Text("Paste stream key from dashboard", fontSize = 11.sp) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = ChalkWhite,
                                    unfocusedTextColor = ChalkWhite,
                                    focusedBorderColor = StreetAmber,
                                    unfocusedBorderColor = BorderPixel,
                                    focusedLabelColor = StreetAmber,
                                    unfocusedLabelColor = ChalkWhite.copy(alpha = 0.7f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_live_stream_key"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (liveConfig.platform != LiveStreamPlatform.CUSTOM_RTMP) {
                                OutlinedButton(
                                    onClick = {
                                        val opened = LiveStreamPrefsStore.openPlatformStudio(context, liveConfig.platform)
                                        statusMessage = if (opened) {
                                            "Opened ${liveConfig.platform.displayName} Live Dashboard to copy your key"
                                        } else {
                                            "Open ${liveConfig.platform.dashboardUrl} in a browser"
                                        }
                                    },
                                    border = BorderStroke(1.dp, RainCyan),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_open_live_studio"),
                                ) {
                                    Icon(Icons.Default.OpenInNew, contentDescription = null, tint = RainCyan, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("GET KEY", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = RainCyan)
                                }
                            }

                            Button(
                                onClick = {
                                    if (liveState.isLive || liveState.isConnecting) {
                                        liveStreamer.stopStream()
                                    } else {
                                        LiveStreamPrefsStore.save(context, liveConfig)
                                        liveStreamer.startStream(
                                            context = context,
                                            recorder = recorder,
                                            config = liveConfig,
                                            discordWebhookUrl = webhookDraft,
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (liveState.isLive || liveState.isConnecting) SteelPanel else NeonRed,
                                    contentColor = ChalkWhite,
                                ),
                                border = if (liveState.isLive) BorderStroke(1.5.dp, NeonRed) else null,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_toggle_live_stream"),
                            ) {
                                Icon(
                                    imageVector = if (liveState.isLive || liveState.isConnecting) Icons.Default.Stop else Icons.Default.RadioButtonChecked,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        liveState.isLive -> "STOP LIVE STREAM"
                                        liveState.isConnecting -> "CANCEL CONNECT"
                                        else -> "START LIVE STREAM"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                } else {
                    // CAPTURE PREVIEW (STATS SCREENSHOT OR PREVIOUS 30s GAMEPLAY)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AsphaltBlack)
                            .border(1.5.dp, BorderPixel, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val media = exportedMedia
                        if (isExporting || media == null) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(color = StreetAmber, modifier = Modifier.size(28.dp))
                                Text(
                                    text = if (selectedMode == ShareCaptureMode.STATS_SCREENSHOT) {
                                        "Capturing game screen PNG..."
                                    } else {
                                        "Encoding last ${bufferedSeconds.coerceAtLeast(1)}s gameplay clip..."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChalkWhite,
                                )
                            }
                        } else {
                            val previewBmp = media.previewBitmap
                            if (previewBmp != null && !previewBmp.isRecycled) {
                                Image(
                                    bitmap = previewBmp.asImageBitmap(),
                                    contentDescription = if (media.mode == ShareCaptureMode.STATS_SCREENSHOT) {
                                        "Captured stats screenshot preview"
                                    } else {
                                        "Captured 30 second gameplay preview"
                                    },
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(bottom = 32.dp),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .background(AsphaltBlack.copy(alpha = 0.85f))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = media.note,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BodegaGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { refreshNonce += 1 },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("btn_refresh_share_capture"),
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Rebuild capture",
                                        tint = StreetAmber,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (!statusMessage.isNullOrBlank()) {
                        Text(
                            text = statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = StreetAmber,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AsphaltBlack.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }

                    // Connected Social Platforms List
                    Text(
                        text = "SOCIAL PLATFORMS (CONNECT & POST MEDIA)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ChalkWhite.copy(alpha = 0.8f),
                    )

                    SocialPlatform.entries.forEach { platform ->
                        val conn = connections[platform]
                        val isExpanded = expandedConnectPlatform == platform
                        val hasWebhook = platform == SocialPlatform.DISCORD &&
                            DiscordPresenceManager.isValidDiscordWebhook(discordWebhookUrl)
                        val isConnected = (conn?.isConnected == true) || hasWebhook
                        val statusLabel = when {
                            hasWebhook -> "WEBHOOK CONNECTED"
                            conn?.isConnected == true && conn.linkedHandle.isNotBlank() -> "LINKED: ${conn.linkedHandle}"
                            conn?.isConnected == true -> "CONNECTED"
                            conn?.installedPackage != null -> "APP INSTALLED"
                            else -> "WEB / SYSTEM SHARE"
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ConcreteSurface, RoundedCornerShape(8.dp))
                                .border(
                                    width = 1.dp,
                                    color = if (isConnected) BodegaGreen else BorderPixel,
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(platform.accentHex)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = platform.badgeTag,
                                        color = ChalkWhite,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = platform.displayName,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = ChalkWhite,
                                        )
                                        if (isConnected) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = "${platform.displayName} connected",
                                                tint = BodegaGreen,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isConnected) BodegaGreen else ChalkWhite.copy(alpha = 0.65f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (isExpanded) {
                                            expandedConnectPlatform = null
                                        } else {
                                            handleDraft = conn?.linkedHandle.orEmpty()
                                            webhookDraft = discordWebhookUrl
                                            expandedConnectPlatform = platform
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, if (isConnected) BodegaGreen else StreetAmber),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_connect_${platform.name.lowercase()}"),
                                ) {
                                    Icon(
                                        Icons.Default.Link,
                                        contentDescription = null,
                                        tint = if (isConnected) BodegaGreen else StreetAmber,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isExpanded) "HIDE" else if (isConnected) "EDIT" else "CONNECT",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isConnected) BodegaGreen else StreetAmber,
                                    )
                                }

                                Button(
                                    enabled = !isExporting && exportedMedia != null && !isUploadingDiscord,
                                    onClick = {
                                        val media = exportedMedia ?: return@Button
                                        if (platform == SocialPlatform.DISCORD &&
                                            DiscordPresenceManager.isValidDiscordWebhook(discordWebhookUrl) &&
                                            payload != null
                                        ) {
                                            isUploadingDiscord = true
                                            statusMessage = "Uploading ${if (media.mimeType.startsWith("video/")) "30s clip" else "screenshot"} to Discord..."
                                            scope.launch {
                                                val uploadRes = DiscordPresenceManager.pushWebhookWithMedia(
                                                    webhookUrl = discordWebhookUrl,
                                                    payload = payload,
                                                    mediaFile = media.file,
                                                    mimeType = media.mimeType,
                                                    captionText = shareCaption,
                                                    context = context,
                                                )
                                                isUploadingDiscord = false
                                                statusMessage = uploadRes.fold(
                                                    onSuccess = { "Updated Discord channel with new media post!" },
                                                    onFailure = { err ->
                                                        val fallback = SocialConnectionsManager.shareMediaToPlatform(
                                                            context = context,
                                                            platform = SocialPlatform.DISCORD,
                                                            mediaFile = media.file,
                                                            mimeType = media.mimeType,
                                                            captionText = shareCaption,
                                                        )
                                                        "Webhook error (${err.message}); ${fallback.message}"
                                                    },
                                                )
                                            }
                                        } else {
                                            val res = SocialConnectionsManager.shareMediaToPlatform(
                                                context = context,
                                                platform = platform,
                                                mediaFile = media.file,
                                                mimeType = media.mimeType,
                                                captionText = shareCaption,
                                            )
                                            statusMessage = res.message
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(platform.accentHex),
                                        contentColor = ChalkWhite,
                                    ),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_share_${platform.name.lowercase()}"),
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("SHARE", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }

                            if (isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(AsphaltBlack.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    OutlinedTextField(
                                        value = handleDraft,
                                        onValueChange = { handleDraft = it },
                                        singleLine = true,
                                        label = { Text("${platform.displayName} Handle (${platform.handleHint})", fontSize = 11.sp) },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = ChalkWhite,
                                            unfocusedTextColor = ChalkWhite,
                                            focusedBorderColor = StreetAmber,
                                            unfocusedBorderColor = BorderPixel,
                                            focusedLabelColor = StreetAmber,
                                            unfocusedLabelColor = ChalkWhite.copy(alpha = 0.7f),
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    if (platform == SocialPlatform.DISCORD) {
                                        OutlinedTextField(
                                            value = webhookDraft,
                                            onValueChange = { webhookDraft = it },
                                            singleLine = true,
                                            label = { Text("Discord Channel Webhook URL (direct media upload)", fontSize = 11.sp) },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = ChalkWhite,
                                                unfocusedTextColor = ChalkWhite,
                                                focusedBorderColor = BodegaGreen,
                                                unfocusedBorderColor = BorderPixel,
                                                focusedLabelColor = BodegaGreen,
                                                unfocusedLabelColor = ChalkWhite.copy(alpha = 0.7f),
                                            ),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                val openRes = SocialConnectionsManager.openPlatformConnectSite(context, platform)
                                                statusMessage = openRes.message
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, RainCyan),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        ) {
                                            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = RainCyan, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("OPEN SITE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = RainCyan)
                                        }

                                        Button(
                                            onClick = {
                                                if (platform == SocialPlatform.DISCORD) {
                                                    onDiscordWebhookUpdated(webhookDraft.trim())
                                                }
                                                val markConnected = handleDraft.isNotBlank() ||
                                                    (platform == SocialPlatform.DISCORD && DiscordPresenceManager.isValidDiscordWebhook(webhookDraft))
                                                SocialConnectionsManager.saveConnection(
                                                    context = context,
                                                    platform = platform,
                                                    connected = markConnected,
                                                    handle = handleDraft,
                                                )
                                                connections = SocialConnectionsManager.loadAll(context)
                                                expandedConnectPlatform = null
                                                statusMessage = if (markConnected) {
                                                    "Saved ${platform.displayName} connection!"
                                                } else {
                                                    "Updated ${platform.displayName} settings"
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        ) {
                                            Text("SAVE LINK", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // System Media Share Sheet Button
                    Button(
                        enabled = !isExporting && exportedMedia != null,
                        onClick = {
                            val media = exportedMedia ?: return@Button
                            val res = SocialConnectionsManager.shareMediaToPlatform(
                                context = context,
                                platform = null,
                                mediaFile = media.file,
                                mimeType = media.mimeType,
                                captionText = shareCaption,
                            )
                            statusMessage = res.message
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_share_system"),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (selectedMode == ShareCaptureMode.STATS_SCREENSHOT) {
                                "SHARE STATS SCREENSHOT (ALL APPS)"
                            } else {
                                "SHARE 30s GAMEPLAY VIDEO (ALL APPS)"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    }
                }
            }
        }
    }
}
