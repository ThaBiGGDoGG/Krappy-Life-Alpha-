package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeUp
import com.example.scanner.NowPlayingSource
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.simulation.PoliceScannerEngine
import com.example.simulation.PoliceScannerState
import com.example.simulation.ScannerAgency
import com.example.simulation.ScannerAlertSeverity
import com.example.simulation.ScannerColorTheme
import com.example.simulation.ScannerThreatBlip
import com.example.simulation.ScannerVisualTier
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.DimSlate
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SilkscreenFamily
import com.example.ui.theme.StreetAmber
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Luxury, high-end APX-9500 Tactical Digital SDR Communications Console.
 * Engineered for the slide-out drawer with CNC titanium chassis, live RF spectrum waterfall,
 * directional radar threat tracking, P25-PH2 hardware decryption, and memory bank presets.
 */
@Composable
fun PoliceScannerOverlay(
    state: PoliceScannerState,
    coins: Long,
    onToggleOrAcquire: () -> Unit,
    onCycleChannel: () -> Unit,
    onToggleHold: () -> Unit = {},
    onCycleBank: () -> Unit = {},
    onCycleArea: () -> Unit = {},
    onSelectChannelPreset: ((Int) -> Unit)? = null,
    onReplayDispatch: (() -> Unit)? = null,
    visualTier: ScannerVisualTier = ScannerVisualTier.TIER_1_BASIC,
    tierProgressLabel: String = "",
    backgroundLockScreenActive: Boolean = false,
    onBackgroundAudioToggle: (Boolean) -> Unit = {},
    hasNotificationPermission: Boolean = true,
    colorTheme: ScannerColorTheme = ScannerColorTheme.SPECTRUM,
    onColorThemeSelected: (ScannerColorTheme) -> Unit = {},
    neonGlowEnabled: Boolean = true,
    onNeonGlowToggle: (Boolean) -> Unit = {},
    externalShowOptionsDialog: Boolean? = null,
    onExternalOptionsDialogChange: ((Boolean) -> Unit)? = null,
    showInlineHeaderBar: Boolean = false,
    proScannerUnlocked: Boolean = false,
    ttsEnabled: Boolean = true,
    onTtsEnabledToggle: (Boolean) -> Unit = {},
    onTtsSpeakingChanged: (Boolean) -> Unit = {},
    activeMediaSource: NowPlayingSource = NowPlayingSource.SCANNER,
    onSwitchMediaSource: (NowPlayingSource) -> Unit = {},
    boomboxOwned: Boolean = false,
    boomboxPlaying: Boolean = false,
    boomboxStationTitle: String = "KPWR POWER 106",
    boomboxFrequency: String = "105.9 FM",
    isAudioMuted: Boolean = false,
    onToggleMute: () -> Unit = {},
    onPrevChannel: () -> Unit = {},
    onToggleMediaPlayPause: () -> Unit = {},
    onNextMediaTrack: () -> Unit = {},
    onPrevMediaTrack: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // Unowned State: Mil-Spec Acquisition Chip
    if (!state.isOwned) {
        val canAfford = coins >= PoliceScannerEngine.SCANNER_PRICE
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF262C36), Color(0xFF13171F), Color(0xFF0C0E14)),
                    ),
                )
                .border(2.dp, if (canAfford) StreetAmber else DimSlate, RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleOrAcquire)
                .padding(14.dp)
                .testTag("scanner_acquire_chip"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(Color(0xFF1B202A), CircleShape)
                    .border(1.5.dp, if (canAfford) StreetAmber else DimSlate, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Radio,
                    contentDescription = "APX-9500 Tactical SDR",
                    tint = if (canAfford) StreetAmber else DimSlate,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = "APX-9500 TACTICAL DIGITAL SDR",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp),
                color = ChalkWhite,
            )
            Text(
                text = "MIL-STD-810H • 50-CH P25-PH2 DIGITAL TRUNKING",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = RainCyan,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (canAfford) StreetAmber.copy(alpha = 0.2f) else DimSlate.copy(alpha = 0.2f))
                    .border(1.dp, if (canAfford) StreetAmber else DimSlate, RoundedCornerShape(6.dp))
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (canAfford) "PURCHASE SYSTEM • $${PoliceScannerEngine.SCANNER_PRICE}" else "SURPLUS DEPOT • NEED $${PoliceScannerEngine.SCANNER_PRICE}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (canAfford) StreetAmber else ChalkWhite.copy(alpha = 0.6f),
                )
            }
        }
        return
    }

    var internalShowOptionsDialog by remember { mutableStateOf(false) }
    val showOptionsDialog = externalShowOptionsDialog ?: internalShowOptionsDialog
    val setShowOptionsDialog: (Boolean) -> Unit = { open ->
        internalShowOptionsDialog = open
        onExternalOptionsDialogChange?.invoke(open)
    }
    var backgroundAudioActive by remember(backgroundLockScreenActive) { mutableStateOf(backgroundLockScreenActive) }

    // Pulse & Animation Clock
    var animStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.isPowerOn, state.isLockedOnThreat, state.isReceivingCarrier, state.severity) {
        if (!state.isPowerOn) {
            animStep = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(if (state.isLockedOnThreat) 110L else if (state.isReceivingCarrier) 140L else 200L)
            animStep = (animStep + 1) % 10000
        }
    }

    // Typewriter reveal counter
    var revealChars by remember(state.currentTransmission, state.isPowerOn) {
        mutableIntStateOf(if (state.isPowerOn) 8 else state.currentTransmission.length)
    }
    LaunchedEffect(state.currentTransmission, state.isPowerOn) {
        if (!state.isPowerOn) return@LaunchedEffect
        val fullLen = state.currentTransmission.length
        while (revealChars < fullLen) {
            delay(18L)
            revealChars = (revealChars + 4).coerceAtMost(fullLen)
        }
    }

    val ch = state.activeChannel
    val agencyColor = when (ch.agency) {
        ScannerAgency.POLICE -> RainCyan
        ScannerAgency.TACTICAL -> StreetAmber
        ScannerAgency.FIRE -> Color(0xFFFF6D00)
        ScannerAgency.AMBULANCE -> Color(0xFF26C6DA)
        ScannerAgency.URBAN -> Color(0xFFA5D6A7)
    }

    val isAlert = state.isPowerOn && (state.severity == ScannerAlertSeverity.WARNING || state.severity == ScannerAlertSeverity.LOCKED)
    val isAdvisory = state.isPowerOn && state.severity == ScannerAlertSeverity.ADVISORY

    val oledBg = when {
        !state.isPowerOn -> Color(0xFF090D0B)
        isAlert -> Color(0xFF1F1106)
        state.isReceivingCarrier && ch.agency == ScannerAgency.FIRE -> Color(0xFF241306)
        state.isReceivingCarrier && ch.agency == ScannerAgency.AMBULANCE -> Color(0xFF071C20)
        isAdvisory -> Color(0xFF1B1607)
        else -> Color(0xFF081C10)
    }

    val oledFg = when {
        !state.isPowerOn -> Color(0xFF38463B)
        isAlert -> StreetAmber
        state.isReceivingCarrier && ch.agency == ScannerAgency.FIRE -> Color(0xFFFFAB40)
        state.isReceivingCarrier && ch.agency == ScannerAgency.AMBULANCE -> Color(0xFF80DEEA)
        isAdvisory -> Color(0xFFFFD54F)
        else -> Color(0xFF76FF03)
    }

    // Continuous GPU-smooth sweep phase for upgraded CRT scan-lines, radar sweep cones, & holographic seams
    val infiniteTransition = rememberInfiniteTransition(label = "scanner_tech_fx")
    val continuousSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isAlert) 1900 else 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "scanner_continuous_sweep",
    )
    val holographicPulse by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scanner_holo_pulse",
    )

    val defaultTierAccent = when (visualTier) {
        ScannerVisualTier.TIER_1_BASIC -> RainCyan
        ScannerVisualTier.TIER_2_ENHANCED -> Color(0xFF4ADE80)
        ScannerVisualTier.TIER_3_PRO -> Color(0xFF38BDF8)
        ScannerVisualTier.TIER_4_APEX -> Color(0xFFFBBF24)
    }
    val tierAccentColor = remember(colorTheme, visualTier) {
        if (colorTheme == ScannerColorTheme.SPECTRUM) {
            defaultTierAccent
        } else {
            runCatching { Color(android.graphics.Color.parseColor(colorTheme.primaryHex)) }
                .getOrDefault(defaultTierAccent)
        }
    }
    val secondaryAccentColor = remember(colorTheme, tierAccentColor) {
        runCatching { Color(android.graphics.Color.parseColor(colorTheme.secondaryHex)) }
            .getOrDefault(tierAccentColor)
    }

    val chassisGradient = when {
        colorTheme == ScannerColorTheme.CYAN -> listOf(
            Color(0xFF102838),
            Color(0xFF0D1D2B),
            Color(0xFF091420),
            Color(0xFF060C14),
        )
        colorTheme == ScannerColorTheme.AMBER -> listOf(
            Color(0xFF2B200D),
            Color(0xFF1E170B),
            Color(0xFF141009),
            Color(0xFF0B0907),
        )
        colorTheme == ScannerColorTheme.GREEN -> listOf(
            Color(0xFF112C1E),
            Color(0xFF0D2017),
            Color(0xFF091611),
            Color(0xFF060E0B),
        )
        colorTheme == ScannerColorTheme.RED -> listOf(
            Color(0xFF2F1218),
            Color(0xFF220E14),
            Color(0xFF160B10),
            Color(0xFF0D070A),
        )
        colorTheme == ScannerColorTheme.PURPLE -> listOf(
            Color(0xFF251538),
            Color(0xFF1B112B),
            Color(0xFF120C1E),
            Color(0xFF090712),
        )
        visualTier == ScannerVisualTier.TIER_1_BASIC -> listOf(
            Color(0xFF282F3B),
            Color(0xFF1E232C),
            Color(0xFF13171F),
            Color(0xFF0D1016),
        )
        visualTier == ScannerVisualTier.TIER_2_ENHANCED -> listOf(
            Color(0xFF1A2D2B),
            Color(0xFF142122),
            Color(0xFF0E161A),
            Color(0xFF090E12),
        )
        visualTier == ScannerVisualTier.TIER_3_PRO -> listOf(
            Color(0xFF13253E),
            Color(0xFF101B2E),
            Color(0xFF0B1220),
            Color(0xFF070C16),
        )
        else -> listOf(
            Color(0xFF211A34),
            Color(0xFF171326),
            Color(0xFF0E0D1B),
            Color(0xFF070811),
        )
    }

    val chassisBorderColor = when {
        isAlert && animStep % 2 == 0 -> NeonRed
        visualTier == ScannerVisualTier.TIER_4_APEX && state.isPowerOn ->
            tierAccentColor.copy(alpha = holographicPulse * 0.9f)
        state.isPowerOn ->
            tierAccentColor.copy(alpha = 0.72f)
        else -> Color(0xFF4A5568)
    }

    // Interactive hardware state for squelch, attenuator, and priority
    var squelchLevel by remember { mutableIntStateOf(4) }
    var attenuatorMode by remember { mutableIntStateOf(0) } // 0 = 0dB, 1 = -10dB, 2 = +6dB PRE
    var priorityActive by remember { mutableStateOf(true) }

    // Luxury Tactical CNC Chassis (upgrades visually from MK-I Field to MK-IV Apex Blackout)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(chassisGradient))
            .border(if (visualTier.level >= 3) 2.dp else 1.5.dp, chassisBorderColor, RoundedCornerShape(10.dp))
            .testTag("deluxe_tactical_scanner"),
    ) {
        // Upgraded Chassis Corner Reticles & Cybernetic Fiber-Optic Rail Overlay (non-blocking)
        if (visualTier.level >= 2) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val bracketLen = 14f
                val inset = 6f
                val bracketColor = tierAccentColor.copy(alpha = if (state.isPowerOn) 0.55f else 0.2f)
                val sw = if (visualTier.level >= 3) 2.2f else 1.5f

                // Top-left, top-right, bottom-left, bottom-right tactical corner ticks
                drawLine(bracketColor, Offset(inset, inset), Offset(inset + bracketLen, inset), sw)
                drawLine(bracketColor, Offset(inset, inset), Offset(inset, inset + bracketLen), sw)
                drawLine(bracketColor, Offset(size.width - inset, inset), Offset(size.width - inset - bracketLen, inset), sw)
                drawLine(bracketColor, Offset(size.width - inset, inset), Offset(size.width - inset, inset + bracketLen), sw)
                drawLine(bracketColor, Offset(inset, size.height - inset), Offset(inset + bracketLen, size.height - inset), sw)
                drawLine(bracketColor, Offset(inset, size.height - inset), Offset(inset, size.height - inset - bracketLen), sw)
                drawLine(bracketColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset - bracketLen, size.height - inset), sw)
                drawLine(bracketColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - bracketLen), sw)

                // Tier 3+ fiber-optic seam trace along top & bottom edges
                if (visualTier.level >= 3 && state.isPowerOn) {
                    val railAlpha = if (visualTier == ScannerVisualTier.TIER_4_APEX) 0.45f * holographicPulse else 0.30f
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, tierAccentColor.copy(alpha = railAlpha), RainCyan.copy(alpha = railAlpha), Color.Transparent),
                        ),
                        start = Offset(24f, 2.5f),
                        end = Offset(size.width - 24f, 2.5f),
                        strokeWidth = 2f,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
        // --- 1. TOP MIL-SPEC BEZEL (Only rendered standalone; when hosted in slide-out drawer this data lives in the drawer top bar) ---
        if (showInlineHeaderBar) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                // Hex bolt / Cybernetic core emblem
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .background(tierAccentColor, RoundedCornerShape(2.dp))
                        .border(1.dp, Color(0xFF0A0D12), RoundedCornerShape(2.dp)),
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = "APX-9500 ${visualTier.codeName}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp,
                            ),
                            color = if (visualTier == ScannerVisualTier.TIER_4_APEX) Color(0xFFFDE68A) else Color(0xFFE2C485),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        // Visual Upgrade Tier Pill + Level Pips
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(tierAccentColor.copy(alpha = 0.16f))
                                .border(1.dp, tierAccentColor.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                .testTag("scanner_upgrade_tier_badge"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            repeat(4) { idx ->
                                val lit = idx < visualTier.level
                                Box(
                                    modifier = Modifier
                                        .size(width = 3.dp, height = 6.dp)
                                        .background(
                                            if (lit) tierAccentColor else tierAccentColor.copy(alpha = 0.18f),
                                            RoundedCornerShape(1.dp),
                                        ),
                                )
                            }
                            Spacer(modifier = Modifier.width(1.dp))
                            Text(
                                text = visualTier.badgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp, fontWeight = FontWeight.ExtraBold),
                                color = tierAccentColor,
                            )
                        }
                    }
                    Text(
                        text = visualTier.hardwareSpec,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp),
                        color = tierAccentColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Power button + Battery + Encryption Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                // Encryption indicator
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (state.isPowerOn) Color(0xFF0D2818) else Color(0xFF181C22))
                        .border(1.dp, if (state.isPowerOn) tierAccentColor.copy(alpha = 0.85f) else DimSlate, RoundedCornerShape(3.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Decryption Hardware Active",
                        tint = if (state.isPowerOn) tierAccentColor else DimSlate,
                        modifier = Modifier.size(9.dp),
                    )
                    Text(
                        text = if (state.isPowerOn) visualTier.decryptLabel else "ENC",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp, fontWeight = FontWeight.Bold),
                        color = if (state.isPowerOn) tierAccentColor else DimSlate,
                    )
                }

                // Battery Readout
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.BatteryChargingFull,
                        contentDescription = "Battery",
                        tint = if (!proScannerUnlocked && state.battery < 20.0) NeonRed else BodegaGreen,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = if (proScannerUnlocked) "INF" else "${state.battery.toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
                        color = ChalkWhite,
                    )
                }

                // Power Toggle Button
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (state.isPowerOn) BodegaGreen.copy(alpha = 0.25f) else Color(0xFF232832))
                        .border(1.5.dp, if (state.isPowerOn) BodegaGreen else Color(0xFF4A5568), RoundedCornerShape(6.dp))
                        .clickable(onClick = onToggleOrAcquire)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("scanner_power_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PowerSettingsNew,
                            contentDescription = "Power",
                            tint = if (state.isPowerOn) BodegaGreen else ChalkWhite.copy(alpha = 0.6f),
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = if (state.isPowerOn) "PWR ON" else "STANDBY",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
                            color = if (state.isPowerOn) BodegaGreen else ChalkWhite.copy(alpha = 0.7f),
                        )
                    }
                }

                IconButton(
                    onClick = { setShowOptionsDialog(true) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("scanner_options_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Scanner Options",
                        tint = tierAccentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        }

        // --- 2. DUAL HIGH-INTENSITY STATUS BEACONS & RF METRICS BAR ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF0A0E14))
                .border(1.dp, tierAccentColor.copy(alpha = if (visualTier.level >= 2) 0.35f else 0.18f), RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // LED Beacons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TacticalLedBeacon("SIG", active = state.isPowerOn, color = BodegaGreen, blink = false)
                TacticalLedBeacon("RX", active = state.isReceivingCarrier, color = agencyColor, blink = animStep % 2 == 0)
                TacticalLedBeacon("BOLO", active = isAlert, color = NeonRed, blink = animStep % 2 == 0)
            }

            // Signal Metrics (Gain scales by Hardware Tier)
            Text(
                text = if (state.isPowerOn) "-68 dBm • SNR 42dB • ${visualTier.gainLabel}" else "RF SLEEP • 0.00 MHz",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontFamily = SilkscreenFamily),
                color = if (state.isPowerOn) tierAccentColor else DimSlate,
            )
        }

        // --- 2B. TECH MODULE UPGRADE STATUS BAR ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF0B0F17))
                .border(1.dp, Color(0xFF1F2A3A), RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 3.dp)
                .testTag("scanner_tech_modules_row"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScannerTechModuleChip("CRT", active = visualTier.level >= 2, accent = Color(0xFF4ADE80))
                ScannerTechModuleChip("IQ TRACE", active = visualTier.level >= 3, accent = Color(0xFF38BDF8))
                ScannerTechModuleChip("SWEEP CONE", active = visualTier.level >= 3, accent = Color(0xFF38BDF8))
                ScannerTechModuleChip("THREAT LOCK", active = visualTier.level >= 4, accent = Color(0xFFFBBF24))
            }
            Text(
                text = tierProgressLabel.ifBlank {
                    if (visualTier == ScannerVisualTier.TIER_4_APEX) "MAX" else "TIER ${visualTier.level}/4"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp, fontWeight = FontWeight.Bold),
                color = tierAccentColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // --- 3. REAL-TIME RF SPECTRUM WATERFALL / IQ OSCILLOSCOPE ANALYZER ---
        val waterfallHeight = when {
            visualTier.level >= 3 -> 50.dp
            visualTier.level == 2 -> 42.dp
            else -> 34.dp
        }
        RfSpectrumWaterfall(
            isPowerOn = state.isPowerOn,
            isReceiving = state.isReceivingCarrier,
            isLocked = state.isLockedOnThreat,
            animStep = animStep,
            sweepPhase = continuousSweep,
            carrierColor = if (colorTheme == ScannerColorTheme.SPECTRUM) agencyColor else secondaryAccentColor,
            visualTier = visualTier,
            tierAccentColor = tierAccentColor,
            useCustomThemeColor = colorTheme != ScannerColorTheme.SPECTRUM,
            modifier = Modifier
                .fillMaxWidth()
                .height(waterfallHeight)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF070B11))
                .border(1.dp, tierAccentColor.copy(alpha = if (visualTier.level >= 2) 0.45f else 0.2f), RoundedCornerShape(4.dp))
                .testTag("scanner_rf_waterfall"),
        )

        // --- 4. HIGH-RESOLUTION BACKLIT OLED DISPLAY MATRIX (WITH CRT SCAN-LINES ON TIER 2+) ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(oledBg)
                .border(
                    width = if (visualTier.level >= 3) 1.5.dp else 1.dp,
                    color = if (visualTier.level >= 3 && state.isPowerOn) tierAccentColor.copy(alpha = 0.5f) else Color(0xFF06090D),
                    shape = RoundedCornerShape(6.dp),
                )
                .clickable(enabled = state.isPowerOn, onClick = onCycleChannel)
                .testTag("scanner_lcd_screen"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
            // Channel & Trunking Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = if (state.isPowerOn) "${ch.code}/50" else "CH--/50",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = SilkscreenFamily,
                        ),
                        color = oledFg,
                    )
                    Text(
                        text = if (state.isPowerOn) ch.frequencyMhz else "---.---",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = SilkscreenFamily,
                        ),
                        color = if (state.isPowerOn) RainCyan else DimSlate,
                    )
                }

                // Mode Tag Pill
                val modeTag = when {
                    !state.isPowerOn -> "STANDBY"
                    state.isLockedOnThreat -> "LOCK-ON"
                    state.carrierHangTicks > 0 -> "RECEIVING"
                    state.isHoldActive -> "HOLD"
                    else -> "SWEEPING"
                }
                Text(
                    text = modeTag,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.ExtraBold),
                    color = when (modeTag) {
                        "LOCK-ON" -> NeonRed
                        "RECEIVING" -> StreetAmber
                        "HOLD" -> RainCyan
                        else -> oledFg
                    },
                    modifier = Modifier
                        .background(AsphaltBlack.copy(alpha = 0.8f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                )
            }

            // Trunk System & Dispatcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (state.isPowerOn) ch.agency.badge else "---",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
                        color = AsphaltBlack,
                        modifier = Modifier
                            .background(if (state.isPowerOn) agencyColor else DimSlate, RoundedCornerShape(2.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                    Text(
                        text = if (state.isPowerOn) "SYS: LAPD METRO (WACN:BEE00)" else "NO TRUNK CONNECTION",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                        color = oledFg.copy(alpha = 0.8f),
                    )
                }
                Text(
                    text = if (state.isPowerOn) ch.dispatcherName else "OFF-AIR",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold),
                    color = agencyColor,
                )
            }

            // Active Patrol / Wanted Countdown Banner
            if (state.isPowerOn && state.patrolEtaSec != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(NeonRed.copy(alpha = 0.25f))
                        .border(1.dp, NeonRed, RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "🚨 THREAT WARNING: POLICE EN ROUTE",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.ExtraBold),
                        color = NeonRed,
                    )
                    Text(
                        text = "ETA ${state.patrolEtaSec}s",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = SilkscreenFamily,
                        ),
                        color = NeonRed,
                    )
                }
            }

            // Typewriter Ticker Display
            val visibleText = if (state.isPowerOn) {
                val sub = state.currentTransmission.take(revealChars)
                val cursor = if (animStep % 3 != 0) "█" else " "
                "$sub$cursor"
            } else {
                state.currentTransmission
            }
            Text(
                text = visibleText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 8.5.sp,
                    lineHeight = 11.sp,
                    fontFamily = SilkscreenFamily,
                ),
                color = oledFg,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .testTag("scanner_dispatch_ticker"),
            )
            }

            // CRT Scan-Line & Reticle Overlay on OLED (Tier 2+)
            if (visualTier.level >= 2) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    // Horizontal CRT scan-lines
                    val lineSpacing = 5f
                    var y = 0f
                    val scanAlpha = if (visualTier.level >= 3) 0.13f else 0.08f
                    while (y < size.height) {
                        drawLine(
                            color = Color.Black.copy(alpha = scanAlpha),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.5f,
                        )
                        y += lineSpacing
                    }

                    // Active phosphor refresh scan beam when powered on
                    if (state.isPowerOn) {
                        val beamY = continuousSweep * size.height
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    oledFg.copy(alpha = if (visualTier.level >= 4) 0.14f else 0.08f),
                                    Color.Transparent,
                                ),
                                startY = (beamY - 12f).coerceAtLeast(0f),
                                endY = (beamY + 12f).coerceAtMost(size.height),
                            ),
                            topLeft = Offset(0f, (beamY - 12f).coerceAtLeast(0f)),
                            size = Size(size.width, 24f),
                        )
                    }

                    // Tier 3+ HUD corner targeting reticles inside OLED screen
                    if (visualTier.level >= 3) {
                        val c = (if (isAlert) NeonRed else oledFg).copy(alpha = 0.6f)
                        val r = 8f
                        drawLine(c, Offset(4f, 4f), Offset(4f + r, 4f), 1.5f)
                        drawLine(c, Offset(4f, 4f), Offset(4f, 4f + r), 1.5f)
                        drawLine(c, Offset(size.width - 4f, 4f), Offset(size.width - 4f - r, 4f), 1.5f)
                        drawLine(c, Offset(size.width - 4f, 4f), Offset(size.width - 4f, 4f + r), 1.5f)
                        drawLine(c, Offset(4f, size.height - 4f), Offset(4f + r, size.height - 4f), 1.5f)
                        drawLine(c, Offset(4f, size.height - 4f), Offset(4f, size.height - 4f - r), 1.5f)
                        drawLine(c, Offset(size.width - 4f, size.height - 4f), Offset(size.width - 4f - r, size.height - 4f), 1.5f)
                        drawLine(c, Offset(size.width - 4f, size.height - 4f), Offset(size.width - 4f, size.height - 4f - r), 1.5f)
                    }
                }
            }
        }

        // --- 5. TACTICAL DIRECTIONAL RADAR & LIVE RANGEFINDER ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0A0F16))
                .border(
                    width = 1.dp,
                    color = if (visualTier.level >= 3) tierAccentColor.copy(alpha = 0.45f) else Color(0xFF1E2634),
                    shape = RoundedCornerShape(6.dp),
                )
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val radarSize = if (visualTier.level >= 3) 86.dp else 76.dp
            // Circular Tactical Radar Scope (upgrades with azimuth rings, sweep cone & target lock vectors)
            TacticalRadarScope(
                isPowerOn = state.isPowerOn,
                animStep = animStep,
                sweepPhase = continuousSweep,
                threatBlips = state.threatBlips,
                isAlert = isAlert,
                visualTier = visualTier,
                tierAccentColor = tierAccentColor,
                modifier = Modifier
                    .size(radarSize)
                    .testTag("scanner_radar_scope"),
            )

            // Rangefinder readout list
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = if (visualTier.level >= 3) "VECTOR THREAT RADAR • ${visualTier.badgeLabel}" else "TACTICAL THREAT RANGEFINDER",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.ExtraBold),
                    color = tierAccentColor,
                )
                if (state.threatBlips.isNotEmpty()) {
                    state.threatBlips.take(3).forEach { blip ->
                        val distanceMeters = (blip.distanceNorm * 450).toInt().coerceAtLeast(25)
                        val direction = when (blip.bearingSide) {
                            -1 -> "WEST / 6TH ST"
                            1 -> "EAST / SAN JULIAN"
                            else -> "OVERHEAD / AIR-10"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = blip.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.5.sp, fontWeight = FontWeight.Bold),
                                color = if (blip.isHostile) NeonRed else RainCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${distanceMeters}m ($direction)",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp, fontFamily = SilkscreenFamily),
                                color = ChalkWhite.copy(alpha = 0.8f),
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (state.isPowerOn) "SWEEPING 360° • NO LOCAL UNITS CLOSING" else "RADAR POWERED DOWN",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.5.sp),
                        color = if (state.isPowerOn) BodegaGreen.copy(alpha = 0.8f) else DimSlate,
                    )
                }
            }
        }

        // --- 6. DIRECT MEMORY BANK PRESETS (1-TAP JUMP BUTTONS) ---
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "FAST MEMORY BANK PRESETS",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold),
                color = Color(0xFF8A99AD),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // CH-14: SWAT BOLO (index 13)
                PresetMemoryButton(
                    label = "BOLO",
                    sub = "CH-14",
                    isSelected = state.channelIndex == 13,
                    accent = NeonRed,
                    onClick = { onSelectChannelPreset?.invoke(13) ?: onCycleChannel() },
                    modifier = Modifier.weight(1f),
                )
                // CH-13: SWAT-1 (index 12)
                PresetMemoryButton(
                    label = "SWAT",
                    sub = "CH-13",
                    isSelected = state.channelIndex == 12,
                    accent = StreetAmber,
                    onClick = { onSelectChannelPreset?.invoke(12) ?: onCycleChannel() },
                    modifier = Modifier.weight(1f),
                )
                // CH-02: 6TH ST (index 1)
                PresetMemoryButton(
                    label = "6TH ST",
                    sub = "CH-02",
                    isSelected = state.channelIndex == 1,
                    accent = RainCyan,
                    onClick = { onSelectChannelPreset?.invoke(1) ?: onCycleChannel() },
                    modifier = Modifier.weight(1f),
                )
                // CH-06: FIRE-9 (index 5)
                PresetMemoryButton(
                    label = "FIRE 9",
                    sub = "CH-06",
                    isSelected = state.channelIndex == 5,
                    accent = Color(0xFFFF6D00),
                    onClick = { onSelectChannelPreset?.invoke(5) ?: onCycleChannel() },
                    modifier = Modifier.weight(1f),
                )
                // CH-16: AIR-10 (index 15)
                PresetMemoryButton(
                    label = "AIR-10",
                    sub = "CH-16",
                    isSelected = state.channelIndex == 15,
                    accent = Color(0xFF26C6DA),
                    onClick = { onSelectChannelPreset?.invoke(15) ?: onCycleChannel() },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // --- 6B. LAPD POLICE DIVISIONS DISPATCH BUTTONS ---
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "LAPD POLICE DIVISIONS",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold),
                    color = Color(0xFFD4AF37),
                )
                Text(
                    text = "DIRECT DIVISION DISPATCH",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp),
                    color = RainCyan.copy(alpha = 0.8f),
                )
            }
            val divisionsRow1 = listOf(
                PoliceDivisionChoice("CENTRAL", "CTRL", 0, "506.96", RainCyan),
                PoliceDivisionChoice("6TH ST BEAT", "6TH ST", 1, "506.98", RainCyan),
                PoliceDivisionChoice("SAN JULIAN", "SAN JUL", 2, "507.01", RainCyan),
                PoliceDivisionChoice("METRO SWAT", "SWAT", 12, "506.71", StreetAmber),
            )
            val divisionsRow2 = listOf(
                PoliceDivisionChoice("AIR SUPPORT", "AIR-10", 15, "123.02", Color(0xFF26C6DA)),
                PoliceDivisionChoice("PERSHING DT", "PERSH", 22, "482.83", Color(0xFF81C784)),
                PoliceDivisionChoice("HOLLYWOOD", "HLYWD", 35, "507.11", Color(0xFFFFB74D)),
                PoliceDivisionChoice("SUNSET STRIP", "SUNSET", 37, "484.46", Color(0xFFFF8A65)),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                divisionsRow1.forEach { div ->
                    PresetDivisionButton(
                        item = div,
                        isSelected = state.channelIndex == div.channelIndex,
                        onClick = { onSelectChannelPreset?.invoke(div.channelIndex) ?: onCycleChannel() },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                divisionsRow2.forEach { div ->
                    PresetDivisionButton(
                        item = div,
                        isSelected = state.channelIndex == div.channelIndex,
                        onClick = { onSelectChannelPreset?.invoke(div.channelIndex) ?: onCycleChannel() },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // --- 7. TACTICAL HARDWARE CONTROLS: STEP, FILTER, SQL, ATT & INSTANT AUDIO REPLAY ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // STEP CH+
            TacticalPillButton(
                title = "CH+",
                subtitle = "NEXT",
                onClick = onCycleChannel,
                enabled = state.isPowerOn,
                modifier = Modifier.weight(1f).testTag("scanner_channel_btn"),
            )
            // HOLD / SCAN
            TacticalPillButton(
                title = if (state.isHoldActive) "HOLD" else "SCAN",
                subtitle = if (state.isHoldActive) "LOCKED" else "SWEEP",
                onClick = onToggleHold,
                enabled = state.isPowerOn,
                accent = if (state.isHoldActive) RainCyan else null,
                modifier = Modifier.weight(1f).testTag("scanner_hold_btn"),
            )
            // ZONE SELECTOR
            TacticalPillButton(
                title = "ZONE",
                subtitle = state.areaFilter.shortTag,
                onClick = onCycleArea,
                enabled = state.isPowerOn,
                accent = StreetAmber,
                modifier = Modifier.weight(1.1f).testTag("scanner_area_btn"),
            )
            // BANK SELECTOR
            TacticalPillButton(
                title = "BANK",
                subtitle = state.bankFilter.shortTag,
                onClick = onCycleBank,
                enabled = state.isPowerOn,
                accent = agencyColor,
                modifier = Modifier.weight(1f).testTag("scanner_bank_btn"),
            )
        }

        // Hardware Controls Row 2: Squelch, Attenuator, Priority, and Instant Audio Buffer Replay
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Squelch Stepper
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF1B212B))
                    .border(1.dp, Color(0xFF384456), RoundedCornerShape(6.dp))
                    .clickable { squelchLevel = (squelchLevel % 5) + 1 },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "SQL: $squelchLevel/5",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
                    color = ChalkWhite,
                )
            }

            // Attenuator Stepper (0dB / -10dB / +6dB)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF1B212B))
                    .border(1.dp, Color(0xFF384456), RoundedCornerShape(6.dp))
                    .clickable { attenuatorMode = (attenuatorMode + 1) % 3 },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = when (attenuatorMode) {
                        0 -> "ATT: 0dB"
                        1 -> "ATT: -10dB"
                        else -> "ATT: +6dB"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
                    color = if (attenuatorMode > 0) RainCyan else ChalkWhite.copy(alpha = 0.8f),
                )
            }

            // Priority Mode Toggle
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (priorityActive) RainCyan.copy(alpha = 0.18f) else Color(0xFF1B212B))
                    .border(1.dp, if (priorityActive) RainCyan else Color(0xFF384456), RoundedCornerShape(6.dp))
                    .clickable { priorityActive = !priorityActive },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (priorityActive) "PRI: ON" else "PRI: OFF",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
                    color = if (priorityActive) RainCyan else DimSlate,
                )
            }

            // Replay Last Dispatch Audio Buffer
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(StreetAmber.copy(alpha = 0.22f))
                    .border(1.dp, StreetAmber, RoundedCornerShape(6.dp))
                    .clickable(enabled = state.isPowerOn) {
                        onReplayDispatch?.invoke()
                    }
                    .testTag("scanner_replay_buffer_btn"),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = "Replay Last Dispatch",
                        tint = StreetAmber,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = "REPLAY",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.ExtraBold),
                        color = StreetAmber,
                    )
                }
            }
        }

        // --- 8. NOW PLAYING MEDIA CONTROLS & PICTURE-IN-PICTURE LAUNCHER ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0C111A))
                .border(1.dp, tierAccentColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                .padding(8.dp)
                .testTag("scanner_pip_media_deck"),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "NOW PLAYING & PiP WINDOW",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = tierAccentColor,
                )
                if (boomboxOwned) {
                    val isRadio = activeMediaSource == NowPlayingSource.LA_RADIO
                    Box(
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background((if (isRadio) StreetAmber else RainCyan).copy(alpha = 0.18f))
                            .border(1.dp, if (isRadio) StreetAmber else RainCyan, RoundedCornerShape(4.dp))
                            .clickable {
                                onSwitchMediaSource(
                                    if (isRadio) NowPlayingSource.SCANNER else NowPlayingSource.LA_RADIO,
                                )
                            }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                            .testTag("scanner_media_source_toggle"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isRadio) "SRC: LA RADIO ⇄" else "SRC: SCANNER ⇄",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 6.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = if (isRadio) StreetAmber else RainCyan,
                        )
                    }
                }
            }

            // Now Playing Track / Channel Summary + Transport Buttons
            val isRadio = activeMediaSource == NowPlayingSource.LA_RADIO
            val isMediaPlaying = if (isRadio) boomboxPlaying && !isAudioMuted else state.isPowerOn && !isAudioMuted
            Text(
                text = if (isRadio) {
                    "♫ $boomboxStationTitle ($boomboxFrequency)"
                } else {
                    "CH ${ch.code} • ${ch.frequencyMhz} (${ch.area.shortTag})"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    fontFamily = SilkscreenFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (isMediaPlaying) ChalkWhite else DimSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF171D27))
                        .border(1.dp, Color(0xFF334155), RoundedCornerShape(6.dp))
                        .clickable(onClick = onPrevMediaTrack)
                        .testTag("scanner_media_prev_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous channel or station",
                        tint = ChalkWhite,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isMediaPlaying) BodegaGreen.copy(alpha = 0.24f) else tierAccentColor.copy(alpha = 0.16f),
                        )
                        .border(
                            1.2.dp,
                            if (isMediaPlaying) BodegaGreen else tierAccentColor,
                            RoundedCornerShape(6.dp),
                        )
                        .clickable(onClick = onToggleMediaPlayPause)
                        .testTag("scanner_media_play_pause_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = if (isMediaPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isMediaPlaying) "Pause media" else "Play media",
                            tint = if (isMediaPlaying) BodegaGreen else tierAccentColor,
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text = if (isMediaPlaying) "PAUSE" else "PLAY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = if (isMediaPlaying) BodegaGreen else tierAccentColor,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF171D27))
                        .border(1.dp, Color(0xFF334155), RoundedCornerShape(6.dp))
                        .clickable(onClick = onNextMediaTrack)
                        .testTag("scanner_media_next_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next channel or station",
                        tint = ChalkWhite,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isAudioMuted) NeonRed.copy(alpha = 0.2f) else Color(0xFF171D27))
                        .border(
                            1.dp,
                            if (isAudioMuted) NeonRed else Color(0xFF334155),
                            RoundedCornerShape(6.dp),
                        )
                        .clickable(onClick = onToggleMute)
                        .testTag("scanner_media_mute_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isAudioMuted) {
                            Icons.AutoMirrored.Filled.VolumeOff
                        } else {
                            Icons.AutoMirrored.Filled.VolumeUp
                        },
                        contentDescription = if (isAudioMuted) "Unmute audio" else "Mute audio",
                        tint = if (isAudioMuted) NeonRed else RainCyan,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        // Upgrade Progress Hint Footer
        Text(
            text = visualTier.nextUnlockHint,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.5.sp, fontWeight = FontWeight.Bold),
            color = tierAccentColor.copy(alpha = 0.72f),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        }

        if (showOptionsDialog) {
            Dialog(onDismissRequest = { setShowOptionsDialog(false) }) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF13171F),
                    border = BorderStroke(2.dp, tierAccentColor),
                    modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("scanner_options_dialog"),
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "APX-9500 OPTIONS & CONFIG",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ChalkWhite,
                            )
                            IconButton(
                                onClick = { setShowOptionsDialog(false) },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = ChalkWhite)
                            }
                        }

                        // Scanner Color & Neon Perimeter Theme Picker
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "SCANNER COLOR & NEON GLOW",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = tierAccentColor,
                            )
                            Text(
                                text = "Choose chassis trim & circling neon perimeter aura",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChalkWhite.copy(alpha = 0.7f),
                            )
                            val colorThemes = ScannerColorTheme.entries.chunked(3)
                            colorThemes.forEach { rowThemes ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    rowThemes.forEach { option ->
                                        val isSelected = option == colorTheme
                                        val swatchColors = option.glowHexStops.mapNotNull { hex ->
                                            runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
                                        }.ifEmpty { listOf(RainCyan, StreetAmber) }
                                        val chipBorderColor = swatchColors.first()
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isSelected) chipBorderColor.copy(alpha = 0.22f)
                                                    else Color(0xFF1A202C),
                                                )
                                                .border(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = if (isSelected) chipBorderColor else Color(0xFF334155),
                                                    shape = RoundedCornerShape(8.dp),
                                                )
                                                .clickable { onColorThemeSelected(option) }
                                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                                .testTag("scanner_color_${option.id.lowercase()}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.sweepGradient(swatchColors + swatchColors.first()),
                                                    )
                                                    .border(1.dp, ChalkWhite.copy(alpha = 0.7f), CircleShape),
                                            )
                                            Text(
                                                text = option.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 7.5.sp,
                                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                                ),
                                                color = if (isSelected) ChalkWhite else ChalkWhite.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Circling neon glow toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Circling Neon Window Glow", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ChalkWhite)
                                Text("Animate neon aura orbiting the scanner slide-out edge", style = MaterialTheme.typography.labelSmall, color = ChalkWhite.copy(alpha = 0.7f))
                            }
                            Switch(
                                checked = neonGlowEnabled,
                                onCheckedChange = onNeonGlowToggle,
                                modifier = Modifier.testTag("switch_scanner_neon_glow"),
                            )
                        }

                        // Background audio toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Background Audio Service", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ChalkWhite)
                                Text("Keep police scanner alive on lock screen & background", style = MaterialTheme.typography.labelSmall, color = ChalkWhite.copy(alpha = 0.7f))
                            }
                            Switch(
                                checked = backgroundAudioActive,
                                onCheckedChange = { checked ->
                                    backgroundAudioActive = checked
                                    onBackgroundAudioToggle(checked)
                                },
                                modifier = Modifier.testTag("switch_background_audio"),
                            )
                        }

                        // TTS voice toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("TTS Voice Dispatch Readout", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ChalkWhite)
                                Text("Synthesize speech audio for incoming police dispatches", style = MaterialTheme.typography.labelSmall, color = ChalkWhite.copy(alpha = 0.7f))
                            }
                            Switch(
                                checked = ttsEnabled,
                                onCheckedChange = onTtsEnabledToggle,
                                modifier = Modifier.testTag("switch_tts_voice"),
                            )
                        }

                        Button(
                            onClick = { setShowOptionsDialog(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = tierAccentColor, contentColor = AsphaltBlack),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text("APPLY & CLOSE", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TacticalLedBeacon(
    label: String,
    active: Boolean,
    color: Color,
    blink: Boolean,
) {
    val isLit = active && (!blink || System.currentTimeMillis() % 400 < 200)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (isLit) color else color.copy(alpha = 0.2f))
                .border(0.8.dp, if (isLit) color else Color.Black, CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.5.sp, fontWeight = FontWeight.Bold),
            color = if (isLit) color else DimSlate,
        )
    }
}

@Composable
private fun ScannerTechModuleChip(
    label: String,
    active: Boolean,
    accent: Color,
) {
    Text(
        text = if (active) "● $label" else "○ $label",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 5.5.sp, fontWeight = FontWeight.ExtraBold),
        color = if (active) accent else DimSlate.copy(alpha = 0.6f),
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) accent.copy(alpha = 0.14f) else Color(0xFF11161E))
            .border(0.75.dp, if (active) accent.copy(alpha = 0.55f) else Color(0xFF222B38), RoundedCornerShape(3.dp))
            .padding(horizontal = 4.dp, vertical = 1.5.dp),
    )
}

@Composable
private fun RfSpectrumWaterfall(
    isPowerOn: Boolean,
    isReceiving: Boolean,
    isLocked: Boolean,
    animStep: Int,
    sweepPhase: Float,
    carrierColor: Color,
    visualTier: ScannerVisualTier,
    tierAccentColor: Color,
    useCustomThemeColor: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Tier 2+: RF dBm reference grid lines
        if (visualTier.level >= 2) {
            val gridColor = tierAccentColor.copy(alpha = 0.14f)
            listOf(0.28f, 0.56f, 0.82f).forEach { yFrac ->
                drawLine(
                    color = gridColor,
                    start = Offset(0f, h * yFrac),
                    end = Offset(w, h * yFrac),
                    strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f),
                )
            }
        }

        val barCount = if (visualTier.level >= 3) 26 else if (visualTier.level == 2) 22 else 18
        val gap = 2.5f
        val barW = ((w - gap * (barCount - 1)) / barCount).coerceAtLeast(2.5f)

        for (i in 0 until barCount) {
            val centerPeak = 1f - (abs(i - barCount / 2f) / (barCount / 2f))
            val wave = if (isPowerOn) {
                if (isLocked) {
                    (0.35f + 0.65f * abs(sin(animStep * 0.9f + i * 0.6f)))
                } else if (isReceiving) {
                    (0.25f + 0.65f * centerPeak * abs(sin(animStep * 0.7f + i * 0.8f)))
                } else {
                    (0.12f + 0.22f * abs(sin(animStep * 0.4f + i * 1.2f)))
                }
            } else {
                0.08f
            }
            val barH = (h * wave.coerceIn(0.08f, 0.92f))
            val barX = i * (barW + gap)
            val barY = h - barH

            val barColor = if (isPowerOn) {
                when {
                    isLocked -> NeonRed
                    isReceiving && abs(i - barCount / 2) <= 2 -> carrierColor
                    useCustomThemeColor -> tierAccentColor.copy(alpha = 0.80f)
                    visualTier == ScannerVisualTier.TIER_4_APEX -> Color(0xFFFBBF24).copy(alpha = 0.78f)
                    visualTier == ScannerVisualTier.TIER_3_PRO -> Color(0xFF38BDF8).copy(alpha = 0.78f)
                    visualTier == ScannerVisualTier.TIER_2_ENHANCED -> Color(0xFF4ADE80).copy(alpha = 0.72f)
                    else -> RainCyan.copy(alpha = 0.75f)
                }
            } else {
                Color(0xFF1E2836)
            }

            drawRoundRect(
                color = barColor,
                topLeft = Offset(barX, barY),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(1.5f, 1.5f),
            )

            // Peak hold dot
            if (isPowerOn) {
                drawCircle(
                    color = ChalkWhite.copy(alpha = if (visualTier.level >= 3) 0.9f else 0.75f),
                    radius = if (visualTier.level >= 3) 1.4f else 1.2f,
                    center = Offset(barX + barW / 2, (barY - 3f).coerceAtLeast(1.5f)),
                )
            }
        }

        // Tier 3+: Overlaid Live IQ Carrier Oscilloscope Waveform Trace
        if (isPowerOn && visualTier.level >= 3) {
            val primaryPath = Path()
            val harmonicPath = Path()
            val samples = 48
            val phaseRad = sweepPhase * 2f * PI.toFloat()
            val ampFactor = if (isLocked) 0.38f else if (isReceiving) 0.30f else 0.14f

            for (s in 0..samples) {
                val frac = s / samples.toFloat()
                val x = frac * w
                val yNorm = 0.5f + ampFactor *
                    sin(frac * 6f * PI.toFloat() + phaseRad * 2f) *
                    cos(frac * 2f * PI.toFloat() - phaseRad)
                val y = (yNorm * h).coerceIn(3f, h - 3f)
                if (s == 0) primaryPath.moveTo(x, y) else primaryPath.lineTo(x, y)

                if (visualTier == ScannerVisualTier.TIER_4_APEX) {
                    val yHarmNorm = 0.5f + ampFactor * 0.72f *
                        cos(frac * 9f * PI.toFloat() - phaseRad * 3f)
                    val yHarm = (yHarmNorm * h).coerceIn(3f, h - 3f)
                    if (s == 0) harmonicPath.moveTo(x, yHarm) else harmonicPath.lineTo(x, yHarm)
                }
            }

            drawPath(
                path = primaryPath,
                color = if (isLocked) NeonRed else RainCyan,
                style = Stroke(width = 1.8f, cap = StrokeCap.Round),
            )

            if (visualTier == ScannerVisualTier.TIER_4_APEX) {
                drawPath(
                    path = harmonicPath,
                    color = Color(0xFFFBBF24).copy(alpha = 0.85f),
                    style = Stroke(width = 1.3f, cap = StrokeCap.Round),
                )
            }
        }

        // Tier 2+: CRT Horizontal Scan-lines + Sweeping Vertical Analyzer Beam (Tier 4)
        if (visualTier.level >= 2) {
            var y = 0f
            while (y < h) {
                drawLine(
                    color = Color.Black.copy(alpha = 0.22f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f,
                )
                y += 4f
            }
        }
        if (isPowerOn && visualTier.level >= 3) {
            val scanX = sweepPhase * w
            drawLine(
                color = tierAccentColor.copy(alpha = 0.65f),
                start = Offset(scanX, 0f),
                end = Offset(scanX, h),
                strokeWidth = 1.5f,
            )
        }
    }
}

@Composable
private fun TacticalRadarScope(
    isPowerOn: Boolean,
    animStep: Int,
    sweepPhase: Float,
    threatBlips: List<ScannerThreatBlip>,
    isAlert: Boolean,
    visualTier: ScannerVisualTier,
    tierAccentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = (size.minDimension / 2f) - 4f
        if (radius <= 2f) return@Canvas

        // Scope glass background
        val scopeBg = when (visualTier) {
            ScannerVisualTier.TIER_1_BASIC -> Color(0xFF06100B)
            ScannerVisualTier.TIER_2_ENHANCED -> Color(0xFF041410)
            ScannerVisualTier.TIER_3_PRO -> Color(0xFF04101C)
            ScannerVisualTier.TIER_4_APEX -> Color(0xFF090817)
        }
        drawCircle(color = scopeBg, radius = radius, center = center)

        val ringColor = if (isPowerOn) {
            when (visualTier) {
                ScannerVisualTier.TIER_1_BASIC -> BodegaGreen.copy(alpha = 0.35f)
                ScannerVisualTier.TIER_2_ENHANCED -> Color(0xFF4ADE80).copy(alpha = 0.42f)
                ScannerVisualTier.TIER_3_PRO -> Color(0xFF38BDF8).copy(alpha = 0.45f)
                ScannerVisualTier.TIER_4_APEX -> Color(0xFFFBBF24).copy(alpha = 0.45f)
            }
        } else {
            Color(0xFF16241C)
        }

        // Concentric range rings (4 rings on Tier 3+, 3 rings on Tier 1-2)
        if (visualTier.level >= 3) {
            listOf(0.25f, 0.50f, 0.75f).forEach { frac ->
                drawCircle(
                    color = ringColor.copy(alpha = 0.35f),
                    radius = radius * frac,
                    center = center,
                    style = Stroke(1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)),
                )
            }
        } else {
            drawCircle(color = ringColor, radius = radius * 0.33f, center = center, style = Stroke(1f))
            drawCircle(color = ringColor, radius = radius * 0.66f, center = center, style = Stroke(1f))
        }
        drawCircle(color = ringColor, radius = radius, center = center, style = Stroke(if (visualTier.level >= 3) 1.8f else 1.5f))

        // Primary Crosshairs
        drawLine(ringColor, Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), strokeWidth = 1f)
        drawLine(ringColor, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), strokeWidth = 1f)

        // Tier 2+: Diagonal 45° azimuth grid lines + outer 30° compass tick marks
        if (visualTier.level >= 2) {
            val diag = radius * 0.7071f
            drawLine(ringColor.copy(alpha = 0.25f), Offset(center.x - diag, center.y - diag), Offset(center.x + diag, center.y + diag), strokeWidth = 0.8f)
            drawLine(ringColor.copy(alpha = 0.25f), Offset(center.x + diag, center.y - diag), Offset(center.x - diag, center.y + diag), strokeWidth = 0.8f)

            val tickCount = if (visualTier.level >= 3) 24 else 12
            val collarRotation = if (visualTier == ScannerVisualTier.TIER_4_APEX && isPowerOn) -sweepPhase * 15f else 0f
            for (t in 0 until tickCount) {
                val deg = t * (360f / tickCount) + collarRotation
                val rad = deg * (PI.toFloat() / 180f)
                val innerR = if (t % 3 == 0) radius - 5f else radius - 2.8f
                drawLine(
                    color = tierAccentColor.copy(alpha = if (t % 3 == 0) 0.75f else 0.38f),
                    start = Offset(center.x + innerR * cos(rad), center.y + innerR * sin(rad)),
                    end = Offset(center.x + radius * cos(rad), center.y + radius * sin(rad)),
                    strokeWidth = if (t % 3 == 0) 1.5f else 1f,
                )
            }
        }

        if (isPowerOn) {
            val sweepDeg = if (visualTier.level >= 2) {
                (sweepPhase * 360f) % 360f
            } else {
                ((animStep * 0.12f) % (2f * PI.toFloat())) * (180f / PI.toFloat())
            }
            val angleRad = sweepDeg * (PI.toFloat() / 180f)
            val sweepColor = if (isAlert) NeonRed else tierAccentColor

            // Tier 3+: Swept Translucent Phosphor Radar Cone Wedge
            if (visualTier.level >= 3) {
                val coneSpan = if (visualTier == ScannerVisualTier.TIER_4_APEX) 68f else 48f
                val arcSize = Size(radius * 2f, radius * 2f)
                val arcTopLeft = Offset(center.x - radius, center.y - radius)
                // Multi-step alpha cone for crisp phosphor trail without heavy allocations
                drawArc(
                    color = sweepColor.copy(alpha = 0.14f),
                    startAngle = sweepDeg - coneSpan,
                    sweepAngle = coneSpan,
                    useCenter = true,
                    topLeft = arcTopLeft,
                    size = arcSize,
                )
                drawArc(
                    color = sweepColor.copy(alpha = 0.22f),
                    startAngle = sweepDeg - coneSpan * 0.4f,
                    sweepAngle = coneSpan * 0.4f,
                    useCenter = true,
                    topLeft = arcTopLeft,
                    size = arcSize,
                )
            }

            // Sweeping Radar Lead Line
            val beamEnd = Offset(
                center.x + radius * cos(angleRad),
                center.y + radius * sin(angleRad),
            )
            drawLine(
                color = sweepColor.copy(alpha = 0.92f),
                start = center,
                end = beamEnd,
                strokeWidth = if (visualTier.level >= 3) 1.8f else 1.5f,
                cap = StrokeCap.Round,
            )

            // Center emitter core dot
            drawCircle(
                color = sweepColor,
                radius = if (visualTier.level >= 4) 3f else 2f,
                center = center,
            )

            // Threat blips
            threatBlips.forEachIndexed { idx, blip ->
                val angle = when (blip.bearingSide) {
                    -1 -> PI.toFloat() * 0.95f
                    1 -> 0.05f
                    else -> -PI.toFloat() / 2f
                } + (idx * 0.25f)
                val dist = (radius * blip.distanceNorm).coerceIn(radius * 0.25f, radius * 0.88f)
                val bx = center.x + dist * cos(angle)
                val by = center.y + dist * sin(angle)
                val blipOffset = Offset(bx, by)
                val blipColor = if (blip.isHostile) NeonRed else RainCyan

                // Tier 4 Apex: Bearing vector tail + Target-Lock Diamond Bracket
                if (visualTier == ScannerVisualTier.TIER_4_APEX) {
                    drawLine(
                        color = blipColor.copy(alpha = 0.55f),
                        start = center,
                        end = blipOffset,
                        strokeWidth = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f), 0f),
                    )
                    val d = 7f
                    val lockDiamond = Path().apply {
                        moveTo(bx, by - d)
                        lineTo(bx + d, by)
                        lineTo(bx, by + d)
                        lineTo(bx - d, by)
                        close()
                    }
                    drawPath(lockDiamond, color = blipColor, style = Stroke(1.3f))
                }

                // Pulsing blip dot & ring
                drawCircle(color = blipColor, radius = 3.5f, center = blipOffset)
                drawCircle(
                    color = blipColor.copy(alpha = 0.45f),
                    radius = if (visualTier.level >= 3) 7.5f else 6.5f,
                    center = blipOffset,
                    style = Stroke(1f),
                )
            }
        }

        // Tier 2+: Subtle CRT horizontal scan-lines inside scope lens
        if (visualTier.level >= 2) {
            var y = center.y - radius
            while (y < center.y + radius) {
                drawLine(
                    color = Color.Black.copy(alpha = 0.16f),
                    start = Offset(center.x - radius, y),
                    end = Offset(center.x + radius, y),
                    strokeWidth = 1f,
                )
                y += 4.5f
            }
        }
    }
}

@Composable
private fun PresetMemoryButton(
    label: String,
    sub: String,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSelected) accent.copy(alpha = 0.25f) else Color(0xFF1B212A))
            .border(1.dp, if (isSelected) accent else Color(0xFF384352), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = if (isSelected) accent else ChalkWhite,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp),
                color = if (isSelected) accent.copy(alpha = 0.8f) else DimSlate,
            )
        }
    }
}

@Composable
private fun TacticalPillButton(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    enabled: Boolean,
    accent: Color? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (accent != null && enabled) accent.copy(alpha = 0.16f) else Color(0xFF1B212A))
            .border(1.dp, if (accent != null && enabled) accent else Color(0xFF384352), RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (enabled) accent ?: ChalkWhite else DimSlate,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.5.sp),
                color = if (enabled) ChalkWhite.copy(alpha = 0.7f) else DimSlate,
                maxLines = 1,
            )
        }
    }
}

data class PoliceDivisionChoice(
    val name: String,
    val badge: String,
    val channelIndex: Int,
    val frequency: String,
    val accentColor: Color,
)

@Composable
private fun PresetDivisionButton(
    item: PoliceDivisionChoice,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSelected) item.accentColor.copy(alpha = 0.28f) else Color(0xFF141922))
            .border(
                1.dp,
                if (isSelected) item.accentColor else Color(0xFF2C3542),
                RoundedCornerShape(6.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = item.badge,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = if (isSelected) item.accentColor else ChalkWhite,
                maxLines = 1,
            )
            Text(
                text = item.frequency,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp, fontFamily = SilkscreenFamily),
                color = if (isSelected) item.accentColor.copy(alpha = 0.85f) else DimSlate,
                maxLines = 1,
            )
        }
    }
}
