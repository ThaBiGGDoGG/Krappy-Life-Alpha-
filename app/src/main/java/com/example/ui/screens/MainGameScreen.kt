package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.GameplaySoundEnvironment
import com.example.audio.LaRadioStation
import com.example.audio.LocalSoundEffectManager
import com.example.audio.SoundEffect
import com.example.audio.SoundEffectManager
import com.example.audio.SoundManager
import com.example.audio.SprayCanHaptics
import com.example.data.CatalogLoader
import com.example.data.KrappyRepository
import com.example.data.LocalSaveBackupStore
import com.example.model.GameSettings
import com.example.model.KrappySave
import com.example.model.ShopItem
import com.example.scanner.NowPlayingSource
import com.example.scanner.PoliceScannerService
import com.example.scanner.ScannerAction
import com.example.scanner.ScannerNotificationSnapshot
import com.example.scanner.ScannerServiceBridge
import com.example.simulation.AchievementEngine
import com.example.simulation.InventoryContainer
import com.example.simulation.PoliceEvasionMode
import com.example.simulation.PoliceScannerEngine
import com.example.simulation.UrbanEncounterChoice
import com.example.simulation.ScannerAlertSeverity
import com.example.simulation.ScannerColorTheme
import com.example.simulation.ScannerVisualTier
import com.example.model.UiState
import com.example.model.WeatherType
import com.example.social.DiscordPresenceManager
import com.example.social.GameplayReplayRecorder
import com.example.social.LiveGameplayStreamer
import com.example.sports.LakersGameSyncManager
import com.example.ui.components.ApartmentInventoryBoxContent
import com.example.ui.components.CrateOpenRevealDialog
import com.example.ui.components.DiscordPresenceDialog
import com.example.ui.components.DoorwayEventAlertOverlay
import com.example.ui.components.MoralDilemmaCardOverlay
import com.example.ui.components.RetroScanlineOverlay
import com.example.ui.components.StealthPursuitHudBanner
import com.example.ui.components.activeDoorwayEventKey
import com.example.ui.components.EditAptModeBanner
import com.example.ui.components.GameplayClipShareDialog
import com.example.ui.components.GraffitiCustomizationDialog
import com.example.ui.components.JunkCrewOverlayDialog
import com.example.ui.components.MinecraftInventoryContent
import com.example.ui.components.NowPlayingMediaControlBar
import com.example.ui.components.OptionsMenuDialog
import com.example.ui.components.PawnShopOverlayDialog
import com.example.ui.components.PixelPanel
import com.example.ui.components.PoliceScannerOverlay
import com.example.ui.components.RaidTopProgressBar
import com.example.ui.components.VandalismRiskHudBanner
import com.example.ui.components.WantedAlertOverlay
import com.example.ui.components.WeatherPill
import com.example.ui.components.DayNightPill
import com.example.ui.ragdoll.KrappyRagdollCanvas
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ConcreteSurface
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.DimSlate
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SilkscreenFamily
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import com.example.viewmodel.CloudSyncStatus
import com.example.viewmodel.KrappySessionState
import com.example.viewmodel.KrappyViewModel
import com.example.viewmodel.SyncPhase
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class GameTab(val label: String, val icon: ImageVector) {
    APARTMENT("APT", Icons.Default.Home),
    MAP("MAP", Icons.Default.Map),
    MISSIONS("MISSIONS", Icons.Default.Assignment),
    SHOP("SHOP", Icons.Default.ShoppingBag),
    WARDROBE("WARDROBE", Icons.Default.Checkroom),
    MINIGAME("ARCADE", Icons.Default.SportsEsports),
    STOREFRONT("STORE", Icons.Default.Storefront),
    AUCTION("AUCTION", Icons.Default.Gavel),
    LA_POUBELLE("BISTRO", Icons.Default.Restaurant),
    HOLLYWOOD_STATION("STATION", Icons.Default.LocalPolice),
    SKYSCRAPER("HUB", Icons.Default.Apartment),
    ACHIEVEMENTS("BADGES", Icons.Default.EmojiEvents),
    CLOUD_SYNC("SYNC", Icons.Default.CloudSync),
    ADMIN("ADMIN", Icons.Default.Build),
}

private class KrappyViewModelFactory(
    private val repository: KrappyRepository,
    private val currentUserId: String,
    private val catalog: List<ShopItem>,
    private val backupStore: LocalSaveBackupStore,
    private val userEmail: String,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return KrappyViewModel(repository, currentUserId, catalog, backupStore, userEmail) as T
    }
}

@Composable
fun MainGameScreen(
    currentUserId: String,
    currentUserEmail: String,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val catalog = remember { CatalogLoader.loadCatalog(context) }
    val repository = remember { KrappyRepository(context) }
    val backupStore = remember { LocalSaveBackupStore(context) }

    val viewModel: KrappyViewModel = viewModel(
        factory = KrappyViewModelFactory(repository, currentUserId, catalog, backupStore, currentUserEmail),
    )

    val saveState by viewModel.saveStreamState.collectAsState()
    val session by viewModel.session.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()

    val (storedWebhook, storedAutoSync) = remember { DiscordPresenceManager.loadPrefs(context) }
    var gameSettings by remember {
        mutableStateOf(
            GameSettings(
                discordWebhookUrl = storedWebhook,
                discordAutoSync = storedAutoSync,
            )
        )
    }

    val soundManager = remember { SoundManager(context) }
    val soundEffectManager = remember(soundManager) { SoundEffectManager(soundManager) }
    val hostView = LocalView.current
    val sprayCanHaptics = remember(context, hostView) { SprayCanHaptics(context, hostView) }
    DisposableEffect(Unit) {
        soundManager.updateSettings(gameSettings)
        soundEffectManager.updateSettings(gameSettings)
        soundManager.startAmbienceIfNeeded()
        onDispose {
            sprayCanHaptics.stop()
            soundManager.release()
        }
    }

    when (val state = saveState) {
        is UiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(AsphaltBlack),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CircularProgressIndicator(color = StreetAmber)
                    Text(
                        text = "CONNECTING TO DTLA 6TH ST...",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ChalkWhite,
                    )
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(AsphaltBlack)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                PixelPanel(borderColor = NeonRed) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "CLOUD SAVE SYNC ERROR",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonRed,
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = AshGrey,
                        )
                        Button(
                            onClick = { viewModel.retryCloudInit() },
                            colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
                            shape = RoundedCornerShape(4.dp),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("RETRY CONNECTION", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        is UiState.Success -> {
            val save = state.data
            LaunchedEffect(save.weather, session.isSleeping) {
                soundManager.updateAmbience(WeatherType.fromRaw(save.weather), session.isSleeping)
            }
            CompositionLocalProvider(LocalSoundEffectManager provides soundEffectManager) {
                MainGameContent(
                    save = save,
                    session = session,
                    syncStatus = syncStatus,
                    catalog = catalog,
                    viewModel = viewModel,
                    soundManager = soundManager,
                    sfxManager = soundEffectManager,
                    sprayCanHaptics = sprayCanHaptics,
                    settings = gameSettings,
                    onSettingsChanged = { updated ->
                        gameSettings = updated
                        soundEffectManager.updateSettings(updated)
                    },
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail,
                    onSignedOut = onSignedOut,
                    modifier = modifier,
                )
            }
        }
    }
}

@Composable
private fun MainGameContent(
    save: KrappySave,
    session: KrappySessionState,
    syncStatus: CloudSyncStatus,
    catalog: List<ShopItem>,
    viewModel: KrappyViewModel,
    soundManager: SoundManager,
    sfxManager: SoundEffectManager,
    sprayCanHaptics: SprayCanHaptics,
    settings: GameSettings,
    onSettingsChanged: (GameSettings) -> Unit,
    currentUserId: String,
    currentUserEmail: String,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val gameRootView = LocalView.current
    val scope = rememberCoroutineScope()

    val shareRecorder = remember { GameplayReplayRecorder() }
    val liveStreamer = remember { LiveGameplayStreamer() }
    val liveState by liveStreamer.state.collectAsState()
    var capturedShareBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var currentTab by remember { mutableStateOf(GameTab.APARTMENT) }
    var currentArcadeMode by remember { mutableStateOf(ArcadeGameMode.HUSTLE) }
    var discordActivityPrefs by remember { mutableStateOf(DiscordPresenceManager.loadActivityPrefs(context)) }

    var showArcadeDrawer by remember { mutableStateOf(false) }
    var showScannerDrawer by remember { mutableStateOf(false) }
    var showBackpackDrawer by remember { mutableStateOf(false) }
    var showStorageDrawer by remember { mutableStateOf(false) }
    var utilitySideLeft by remember { mutableStateOf(true) }
    var utilityOrderTop by remember { mutableStateOf(0) }
    var storageOrderTop by remember { mutableStateOf(0) }
    var showClipShareDialog by remember { mutableStateOf(false) }
    var openShareLiveTab by remember { mutableStateOf(false) }
    var openShareVideoTab by remember { mutableStateOf(false) }
    var shareArcadeTitle by remember { mutableStateOf<String?>(null) }
    var shareArcadeSummary by remember { mutableStateOf<String?>(null) }
    var showDiscordDialog by remember { mutableStateOf(false) }
    var showOptionsDialog by remember { mutableStateOf(false) }
    var showPawnShopDialog by remember { mutableStateOf(false) }
    var showGraffitiDialog by remember { mutableStateOf(false) }
    var showJunkCrewDialog by remember { mutableStateOf(false) }
    var isEditAptMode by remember { mutableStateOf(false) }
    var selectedFurnitureId by remember { mutableStateOf<String?>(null) }
    var isEventMinimized by remember { mutableStateOf(false) }
    var scannerVoiceEnabled by remember { mutableStateOf(true) }
    var laPoubelleInitialMode by remember { mutableStateOf(BistroMode.OUTSIDE_PATIO) }

    val isAudioMuted by soundManager.isMuted.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    var activeMediaSource by remember { mutableStateOf(NowPlayingSource.SCANNER) }
    val boomboxOwned = save.ownedFurnitureIds.contains("furn_boombox")
    val activeBoomboxStation = LaRadioStation.byIndex(session.boomboxStationIndex)

    LaunchedEffect(session.boomboxPlaying, session.scannerState.isPowerOn, boomboxOwned) {
        if (!boomboxOwned) {
            activeMediaSource = NowPlayingSource.SCANNER
        } else if (session.boomboxPlaying && !session.scannerState.isPowerOn) {
            activeMediaSource = NowPlayingSource.LA_RADIO
        } else if (!session.boomboxPlaying && session.scannerState.isPowerOn) {
            activeMediaSource = NowPlayingSource.SCANNER
        }
    }

    val scannerSnapshot = remember(
        session.scannerState,
        session.boomboxPlaying,
        session.boomboxStationIndex,
        boomboxOwned,
        isAudioMuted,
        save.proScannerUnlocked,
        session.policeVisit,
        activeMediaSource,
    ) {
        val sc = session.scannerState
        val ch = sc.activeChannel
        val isRaidOrKnock = session.policeVisit != null && !session.policeVisit.resolved
        ScannerNotificationSnapshot(
            powerOn = sc.isPowerOn,
            isMuted = isAudioMuted,
            channelCode = ch.code,
            frequencyMhz = ch.frequencyMhz,
            areaTag = ch.area.shortTag,
            agencyBadge = ch.agency.badge,
            heatLevel = sc.heatLevel,
            batteryPct = if (save.proScannerUnlocked) 100 else sc.battery.toInt().coerceIn(0, 100),
            proScannerUnlocked = save.proScannerUnlocked,
            transmission = sc.currentTransmission,
            patrolEtaSec = sc.patrolEtaSec,
            isSwatRaid = session.policeVisit?.isSwatRaid == true,
            policeDoorStatus = if (isRaidOrKnock) "LAPD AT DOOR — RESPOND!" else null,
            isRaidOrKnockAlert = isRaidOrKnock,
            activeSource = activeMediaSource,
            boomboxOwned = boomboxOwned,
            boomboxPlaying = session.boomboxPlaying,
            boomboxStationTitle = activeBoomboxStation.callSign,
            boomboxFrequency = activeBoomboxStation.frequency,
            boomboxGenre = activeBoomboxStation.genre,
        )
    }

    val openOnlyDrawer: (String) -> Unit = { target ->
        showArcadeDrawer = target == "arcade"
        showScannerDrawer = target == "scanner"
        showBackpackDrawer = target == "backpack"
        showStorageDrawer = target == "storage"
    }
    val closeAllDrawers: () -> Unit = {
        showArcadeDrawer = false
        showScannerDrawer = false
        showBackpackDrawer = false
        showStorageDrawer = false
    }

    val handleSwitchMediaSource: () -> Unit = {
        if (boomboxOwned) {
            activeMediaSource = if (activeMediaSource == NowPlayingSource.SCANNER) {
                NowPlayingSource.LA_RADIO
            } else {
                NowPlayingSource.SCANNER
            }
            sfxManager.playButtonClick()
        } else {
            activeMediaSource = NowPlayingSource.SCANNER
        }
    }

    val handleMediaPrev: () -> Unit = {
        if (activeMediaSource == NowPlayingSource.LA_RADIO && boomboxOwned) {
            viewModel.prevBoomboxStation()
            sfxManager.play(SoundEffect.SCANNER_TICK)
        } else {
            viewModel.cycleScannerChannel(-1)
            sfxManager.play(SoundEffect.SCANNER_TICK)
        }
    }

    val handleMediaPlayPause: () -> Unit = {
        if (activeMediaSource == NowPlayingSource.LA_RADIO && boomboxOwned) {
            viewModel.toggleBoombox()
            sfxManager.playButtonClick()
        } else {
            val next = viewModel.acquireOrToggleScanner()
            if (next == true) sfxManager.play(SoundEffect.SCANNER_POWER_ON)
            else if (next == false) sfxManager.play(SoundEffect.SCANNER_POWER_OFF)
        }
    }

    val handleMediaNext: () -> Unit = {
        if (activeMediaSource == NowPlayingSource.LA_RADIO && boomboxOwned) {
            viewModel.nextBoomboxStation()
            sfxManager.play(SoundEffect.SCANNER_TICK)
        } else {
            viewModel.cycleScannerChannel(1)
            sfxManager.play(SoundEffect.SCANNER_TICK)
        }
    }

    val lakersGameState by LakersGameSyncManager.gameState.collectAsState()
    MediaAndScannerEffects(
        context = context,
        lifecycleOwner = lifecycleOwner,
        soundManager = soundManager,
        sfxManager = sfxManager,
        viewModel = viewModel,
        session = session,
        settings = settings,
        scannerSnapshot = scannerSnapshot,
        currentTab = currentTab,
        currentArcadeMode = currentArcadeMode,
        scannerVoiceEnabled = scannerVoiceEnabled,
        showScannerDrawer = showScannerDrawer,
        boomboxOwned = boomboxOwned,
        activeMediaSource = activeMediaSource,
        onSwitchMediaSource = handleSwitchMediaSource,
        onMediaPlayPause = handleMediaPlayPause,
        onOpenScannerDrawer = { openOnlyDrawer("scanner") },
        onMinimizeDoorwayEvent = { isEventMinimized = true },
    )

    // Continuous rolling 30-second frame buffer for instant gameplay video sharing
    LaunchedEffect(gameRootView) {
        while (isActive) {
            if (!showClipShareDialog) {
                shareRecorder.sampleLiveFrame(gameRootView)
            }
            delay(66L)
        }
    }

    // Notification permission check for background police scanner execution
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    val activePlayingMode = remember(currentTab, currentArcadeMode) {
        when (currentTab) {
            GameTab.APARTMENT -> "DTLA Apartment"
            GameTab.MAP -> "Exploring DTLA Map"
            GameTab.MISSIONS -> "Daily Block Missions"
            GameTab.SHOP -> "Shopping on 6th St"
            GameTab.WARDROBE -> "Customizing Gear"
            GameTab.MINIGAME -> "Arcade: ${currentArcadeMode.title}"
            GameTab.STOREFRONT -> "Storefront Upgrades"
            GameTab.AUCTION -> "Street Auction House"
            GameTab.LA_POUBELLE -> "La Poubelle Bistro"
            GameTab.HOLLYWOOD_STATION -> "Hollywood Police Station"
            GameTab.SKYSCRAPER -> "Skyscraper TV Hub"
            GameTab.ACHIEVEMENTS -> "Viewing Achievements & Badges"
            GameTab.CLOUD_SYNC -> "Checking Cloud Save Status"
            GameTab.ADMIN -> "Admin Control Panel"
        }
    }

    // Auto-sync Discord presence webhook when enabled
    val discordPayload = remember(save, session, catalog, activePlayingMode, discordActivityPrefs) {
        DiscordPresenceManager.buildPayload(
            save = save,
            session = session,
            catalog = catalog,
            lastItemUsedName = session.lastConsumedItemName,
            activeGameMode = activePlayingMode,
            activityPrefs = discordActivityPrefs,
        )
    }

    // Attach live stream providers & release streamer cleanly on dispose
    SideEffect {
        liveStreamer.attachLiveProviders(
            viewProvider = { gameRootView },
            saveProvider = { save },
            payloadProvider = { discordPayload },
        )
    }
    DisposableEffect(Unit) {
        onDispose {
            liveStreamer.stopStream()
        }
    }

    LaunchedEffect(currentTab) {
        if (currentTab != GameTab.MINIGAME) {
            shareRecorder.stopArcadeRecording()
        }
    }

    LaunchedEffect(
        save.energy,
        save.hunger,
        save.coins,
        save.dayCount,
        activePlayingMode,
        discordActivityPrefs.autoSync,
        discordActivityPrefs.webhookUrl,
        discordActivityPrefs.customStatusNote,
        discordActivityPrefs.onlineStatus,
        discordActivityPrefs.showPlayingGame,
    ) {
        val activeWebhook = discordActivityPrefs.webhookUrl.ifBlank { settings.discordWebhookUrl }
        val autoSyncOn = discordActivityPrefs.autoSync || settings.discordAutoSync
        if (autoSyncOn && DiscordPresenceManager.isValidDiscordWebhook(activeWebhook)) {
            DiscordPresenceManager.pushWebhook(
                webhookUrl = activeWebhook,
                payload = discordPayload,
                context = context,
            )
        }
    }



    // Secondary screen back handler: returns to APARTMENT tab
    if (currentTab != GameTab.APARTMENT) {
        BackHandler {
            sfxManager.playTabSwitch()
            currentTab = GameTab.APARTMENT
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            // TOP HUD & STATUS BAR
            MainGameTopHud(
                save = save,
                session = session,
                syncStatus = syncStatus,
                onOpenArcadeDrawer = {
                    sfxManager.playMenuTransition(opening = true)
                    showArcadeDrawer = true
                },
                onToggleEditApt = {
                    sfxManager.playButtonClick()
                    isEditAptMode = !isEditAptMode
                },
                isEditAptMode = isEditAptMode,
                onOpenShare = {
                    sfxManager.playMenuTransition(opening = true)
                    scope.launch {
                        capturedShareBitmap = shareRecorder.captureCrispGameBitmap(gameRootView)
                        shareArcadeTitle = null
                        shareArcadeSummary = null
                        openShareVideoTab = false
                        openShareLiveTab = false
                        showClipShareDialog = true
                    }
                },
                onOpenDiscord = {
                    sfxManager.playMenuTransition(opening = true)
                    showDiscordDialog = true
                },
                discordConnected = discordActivityPrefs.isConnected,
                onOpenOptions = {
                    sfxManager.playMenuTransition(opening = true)
                    showOptionsDialog = true
                },
                onOpenAchievements = {
                    sfxManager.playTabSwitch()
                    currentTab = GameTab.ACHIEVEMENTS
                },
                onOpenSyncStatus = {
                    sfxManager.playTabSwitch()
                    currentTab = GameTab.CLOUD_SYNC
                },
                onCycleWeather = {
                    sfxManager.playButtonClick()
                    viewModel.cycleWeatherManually()
                },
                onCycleTimeOfDay = {
                    sfxManager.playButtonClick()
                    viewModel.cycleDayNightPhaseManually()
                },
                onOpenJunkCrew = {
                    sfxManager.playMenuTransition(opening = true)
                    showJunkCrewDialog = true
                },
            )

            // MAIN VIEWPORT FOR CURRENT TAB
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when (currentTab) {
                    GameTab.APARTMENT -> {
                        // Interactive 3D Krappy Ragdoll Apartment Canvas
                        KrappyRagdollCanvas(
                            save = save,
                            catalog = catalog,
                            isSleeping = session.isSleeping,
                            isSittingOnChair = session.isSittingOnChair,
                            dayCycleProgress = session.dayCycleProgress,
                            speechText = session.speechText,
                            speechVisible = System.currentTimeMillis() < session.speechExpiresAtMs,
                            speechExpiresAtMs = session.speechExpiresAtMs,
                            washBurstActive = System.currentTimeMillis() < session.washBurstUntilMs,
                            feedBurstActive = System.currentTimeMillis() < session.feedBurstUntilMs,
                            onPokeKrappy = {
                                viewModel.onRagdollPoked()
                                soundManager.playPoke()
                            },
                            onThrowKrappy = { highSpeed ->
                                viewModel.onRagdollThrown(highSpeed)
                                soundManager.playThrow()
                            },
                            onToggleChairSit = { sit ->
                                viewModel.setSittingOnChair(sit)
                            },
                            policeVisit = session.policeVisit,
                            doorDashVisit = session.doorDashVisit,
                            neighborVisit = session.neighborVisit,
                            doorKnockingActive = System.currentTimeMillis() < session.doorKnockUntilMs,
                            manualDoorOpen = session.manualDoorOpen,
                            onDoorTapped = {
                                viewModel.toggleDoorManual()
                                soundManager.playDoorOpen()
                            },
                            scannerState = session.scannerState,
                            onChairPickedUp = {},
                            onChairDropped = { soundManager.playThump() },
                            windowHitAtMs = session.windowHitAtMs,
                            doorBreachAtMs = session.doorBreachAtMs,
                            windowCrackSpots = session.windowCrackSpots,
                            boomboxPlaying = session.boomboxPlaying,
                            boomboxStation = LaRadioStation.entries.getOrElse(session.boomboxStationIndex) { LaRadioStation.POWER_106 },
                            onWindowTapped = {
                                viewModel.onWindowTapped()
                                soundManager.playWindowShatter()
                            },
                            onItemInteracted = { id, actor ->
                                viewModel.onLiveObjectInteraction(id, actor)
                            },
                            onBoomboxTapped = {
                                viewModel.toggleBoombox()
                            },
                            onBrickClatter = { soundManager.playBrickClatter() },
                            onBrickThrownOut = { inTrash, byKrappy ->
                                viewModel.onBrickDisposed(inTrash, byKrappy)
                                soundManager.playTrashClank()
                            },
                            onLooseBricksChanged = { viewModel.updateLooseBricksCount(it) },
                            onRagdollPoseRelax = { viewModel.onRagdollPoseRelax() },
                            furnitureDropSeq = session.furnitureDropSeq,
                            lastDroppedFurnitureId = session.lastDroppedFurnitureId,
                            selectedFurnitureId = selectedFurnitureId,
                            onSelectFurniture = { selectedFurnitureId = it },
                            onFurnitureMoved = { id, x, y ->
                                viewModel.updateFurniturePosition(id, x, y)
                            },
                            isEditAptMode = isEditAptMode,
                            onToggleLockFurniture = { id ->
                                viewModel.toggleFurnitureLock(id)
                            },
                            fridgeStockCount = save.fridgeSlots.count { it.itemId != null },
                            fridgeWalkRequestSeq = session.fridgeWalkRequestSeq,
                            droppedFoodSeq = session.droppedFoodSeq,
                            droppedFoodItemId = session.droppedFoodItemId,
                            eatingItemSeq = session.eatingItemSeq,
                            eatingItemId = session.eatingItemId,
                            onEatDroppedFood = { id ->
                                viewModel.consumeWorldFoodObject(id)
                                soundManager.playFeed()
                            },
                            onKrappyReachedFridge = {
                                viewModel.onKrappyArrivedAtFridge()
                                soundManager.playDoorOpen()
                            },
                            onFridgeTapped = {
                                sfxManager.playMenuTransition(opening = true)
                                openOnlyDrawer("backpack")
                            },
                            onStoreFoodObjectToFridgeOrBag = { id ->
                                viewModel.storeWorldFoodObject(id)
                            },
                            policeEvasion = session.policeEvasion,
                            onFireEscapeTapped = {
                                viewModel.triggerFireEscapeTapped()
                                sfxManager.playButtonConfirm()
                            },
                            onStealthStatusUpdate = { objName, behindCover, dist, spottedBy ->
                                viewModel.updateStealthStatus(objName, behindCover, dist, spottedBy)
                            },
                            onFireEscapePursuitSync = { nextState ->
                                viewModel.syncFireEscapePursuit(nextState)
                            },
                            onSprintBoostTapped = {
                                viewModel.triggerOutsideSprintBoost()
                                sfxManager.playButtonClick()
                            },
                            wallArtSpots = session.wallArtSpots,
                            isTagModeActive = session.isTagModeActive,
                            activeTaggingSpotId = session.activeTaggingSpotId,
                            onWallTagStroke = { spotId, delta ->
                                viewModel.applyWallTagStroke(spotId, delta)
                            },
                            onSpraySound = {
                                sfxManager.playSprayHiss()
                                sprayCanHaptics.triggerNozzlePulse()
                            },
                            onSprayCanClack = {
                                sfxManager.playSprayCanClack()
                                sprayCanHaptics.triggerCanClackPulse()
                            },
                            onSprayPressHaptic = {
                                sprayCanHaptics.triggerCanClackPulse()
                                sprayCanHaptics.triggerNozzlePulse()
                            },
                            onSprayHoldHaptic = {
                                sprayCanHaptics.triggerNozzlePulse()
                            },
                            onSprayReleaseHaptic = {
                                sprayCanHaptics.stop()
                            },
                            lakersWinActive = lakersGameState.isCelebrationActive,
                            onTrashCanDragged = {
                                sfxManager.playBinSlide()
                            },
                            onStreetEventSfx = { cue ->
                                when (cue) {
                                    "FIRE_HORN" -> sfxManager.playFireHorn()
                                    "CAR_CRASH" -> sfxManager.playCarCrash()
                                    "CAR_HORN" -> sfxManager.playCarHorn()
                                    "GUNSHOTS" -> sfxManager.playGunshots()
                                    "HANDCUFF_CLICK" -> sfxManager.playHandcuffClick()
                                    "LAKERS_CELEBRATION" -> sfxManager.playLakersCelebration()
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )

                        val claimedWallCount = session.wallArtSpots.count { it.isTagged }
                        val fadingWallCount = session.wallArtSpots.count { it.isFading }
                        val rivalWallCount = session.wallArtSpots.count { it.rivalGang != null }

                        // Centered Bottom Apartment Gameplay Action Dock: SLEEP, WASH, SIT, EAT, TAG
                        ApartmentGameplayActionDock(
                            isSleeping = session.isSleeping,
                            isSitting = session.isSittingOnChair,
                            isTagging = session.isTagModeActive,
                            energy = save.energy,
                            hygiene = save.hygiene,
                            hunger = save.hunger,
                            streetCred = save.streetCred,
                            vandalismRisk = session.vandalismRisk,
                            claimedWalls = claimedWallCount,
                            totalWalls = session.wallArtSpots.size,
                            fadingWalls = fadingWallCount,
                            rivalWalls = rivalWallCount,
                            onSleepToggle = {
                                viewModel.toggleSleep()
                                sfxManager.play(SoundEffect.SLEEP)
                            },
                            onWash = {
                                viewModel.washKrappy()
                                sfxManager.play(SoundEffect.WASH)
                            },
                            onSitToggle = {
                                viewModel.setSittingOnChair(!session.isSittingOnChair)
                                sfxManager.play(SoundEffect.CHAIR_CREAK)
                            },
                            onEat = {
                                viewModel.feedQuickSnack()
                                sfxManager.play(SoundEffect.FEED)
                            },
                            onTagToggle = {
                                sfxManager.playSprayCanClack()
                                sprayCanHaptics.triggerCanClackPulse()
                                viewModel.toggleTagMode()
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp),
                        )

                        val hasRaidTopBar = session.policeVisit != null &&
                            !session.policeVisit.resolved &&
                            session.policeVisit.secondsRemaining > 0
                        val doorwayTopClearance = if (hasRaidTopBar) 38.dp else 4.dp
                        val hasMinimizedDoorwayNotification = activeDoorwayEventKey(session) != null &&
                            isEventMinimized &&
                            save.energy > 0.0
                        val hasExpandedDoorwayPopup = activeDoorwayEventKey(session) != null &&
                            !isEventMinimized &&
                            save.energy > 0.0
                        val secondaryAlertTopPadding by animateDpAsState(
                            targetValue = when {
                                hasMinimizedDoorwayNotification -> doorwayTopClearance + 74.dp
                                else -> doorwayTopClearance
                            },
                            label = "top_notification_stack_offset",
                        )

                        // Raid top progress bar pinned right under the status bar strip
                        RaidTopProgressBar(
                            visit = session.policeVisit,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 2.dp),
                        )

                        // Top white-area notification stack: moves all alerts up & prevents overlap
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = secondaryAlertTopPadding),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (isEditAptMode && !hasExpandedDoorwayPopup) {
                                EditAptModeBanner(
                                    lockedCount = save.lockedFurnitureIds.size,
                                    totalCount = save.ownedFurnitureIds.size,
                                    onLockAll = {
                                        sfxManager.playButtonConfirm()
                                        viewModel.setAllFurnitureLocked(true)
                                    },
                                    onUnlockAll = {
                                        sfxManager.playButtonClick()
                                        viewModel.setAllFurnitureLocked(false)
                                    },
                                    onDone = {
                                        sfxManager.playMenuTransition(opening = false)
                                        isEditAptMode = false
                                    },
                                )
                            }

                            VandalismRiskHudBanner(
                                visible = !hasExpandedDoorwayPopup &&
                                    (session.isTagModeActive || session.vandalismRisk >= 1f || rivalWallCount > 0 || fadingWallCount > 0) &&
                                    session.policeEvasion.mode == PoliceEvasionMode.NONE,
                                isTagModeActive = session.isTagModeActive,
                                vandalismRisk = session.vandalismRisk,
                                streetCred = save.streetCred,
                                activePiece = session.wallArtSpots.firstOrNull { it.id == session.activeTaggingSpotId },
                                untaggedCount = session.wallArtSpots.count { !it.isTagged },
                                claimedCount = claimedWallCount,
                                fadingCount = fadingWallCount,
                                rivalCount = rivalWallCount,
                                onRegenerateArt = {
                                    sfxManager.playSprayCanClack()
                                    sprayCanHaptics.triggerCanClackPulse()
                                    viewModel.regenerateWallArt()
                                },
                                onToggleTagMode = {
                                    sfxManager.playButtonClick()
                                    viewModel.setTagMode(false)
                                },
                            )

                            if (session.policeEvasion.mode != PoliceEvasionMode.NONE &&
                                session.policeVisit?.resolved == false
                            ) {
                                StealthPursuitHudBanner(
                                    isStealthHiding = session.policeEvasion.mode == PoliceEvasionMode.HIDING_IN_APT,
                                    hidingObjectLabel = session.policeEvasion.hidingObjectLabel,
                                    isBehindCover = session.policeEvasion.isBehindCover,
                                    nearestOfficerDistPx = session.policeEvasion.nearestOfficerDistPx,
                                    isFireEscapeChase = session.policeEvasion.mode == PoliceEvasionMode.FLEEING_FIRE_ESCAPE,
                                    onFleeFireEscape = {
                                        viewModel.triggerFireEscapeTapped()
                                        sfxManager.playButtonConfirm()
                                    },
                                    onSprintBoost = {
                                        viewModel.triggerOutsideSprintBoost()
                                        sfxManager.playButtonClick()
                                    },
                                )
                            }

                            WantedAlertOverlay(
                                visible = !hasExpandedDoorwayPopup &&
                                    session.policeEvasion.mode == PoliceEvasionMode.NONE &&
                                    session.policeVisit != null &&
                                    !session.policeVisit.resolved &&
                                    session.policeVisit.secondsRemaining > 0,
                                isSwatRaid = session.policeVisit?.isSwatRaid == true,
                                secondsRemaining = session.policeVisit?.secondsRemaining ?: 0,
                                modifier = Modifier
                                    .align(Alignment.Start)
                                    .padding(start = 10.dp),
                            )

                            if (lakersGameState.isCelebrationActive && !hasExpandedDoorwayPopup) {
                                Surface(
                                    color = Color(0xFF552583).copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.5.dp, Color(0xFFFDB927)),
                                    modifier = Modifier
                                        .clickable {
                                            LakersGameSyncManager.refresh(scope)
                                            sfxManager.playLakersCelebration()
                                        }
                                        .padding(horizontal = 10.dp)
                                        .testTag("lakers_celebration_banner"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.EmojiEvents,
                                            contentDescription = "Lakers Win Celebration",
                                            tint = Color(0xFFFDB927),
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "LA SYNC: ${lakersGameState.summaryText}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.sp,
                                            ),
                                            color = Color(0xFFFDB927),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        // Doorway Event Alert Notification & Popup (Police, DoorDash, Neighbor)
                        DoorwayEventAlertOverlay(
                            session = session,
                            coins = save.coins,
                            knockedOut = save.energy <= 0.0,
                            isMinimized = isEventMinimized,
                            screenShakeAndFlashEnabled = settings.screenShakeAndFlashEnabled,
                            onAnswerDoor = {
                                viewModel.answerDoor()
                                soundManager.playDoorOpen()
                            },
                            onPoliceChoice = { choice ->
                                viewModel.resolvePoliceVisit(choice)
                            },
                            onDoorDashPurchase = {
                                viewModel.resolveDoorDashPurchase()
                                soundManager.playFeed()
                            },
                            onDoorDashDeny = {
                                viewModel.resolveDoorDashDeny()
                            },
                            onNeighborChoice = { choice ->
                                viewModel.resolveNeighborVisit(choice)
                            },
                            onUrbanEncounterChoice = { choice ->
                                viewModel.resolveUrbanEncounter(choice)
                            },
                            onMinimize = { isEventMinimized = true },
                            onReopen = { isEventMinimized = false },
                            topClearance = doorwayTopClearance,
                        )
                    }

                    GameTab.MAP -> {
                        WorldMapScreen(
                            save = save,
                            onSelectLocation = { locationId ->
                                sfxManager.playTabSwitch()
                                when (locationId) {
                                    "loc_apartment_6th" -> currentTab = GameTab.APARTMENT
                                    "loc_pawn_shop" -> {
                                        sfxManager.playMenuTransition(opening = true)
                                        showPawnShopDialog = true
                                    }
                                    "loc_skid_row_metro" -> {
                                        currentArcadeMode = ArcadeGameMode.HOT_DOG
                                        currentTab = GameTab.MINIGAME
                                    }
                                    "loc_sorting_yard" -> {
                                        currentArcadeMode = ArcadeGameMode.SCRAP
                                        currentTab = GameTab.MINIGAME
                                    }
                                    "loc_freestyle_corner" -> {
                                        currentArcadeMode = ArcadeGameMode.FREESTYLE
                                        currentTab = GameTab.MINIGAME
                                    }
                                    "loc_back_alley_dice" -> {
                                        currentArcadeMode = ArcadeGameMode.DICE
                                        currentTab = GameTab.MINIGAME
                                    }
                                    "loc_hollywood_station" -> currentTab = GameTab.HOLLYWOOD_STATION
                                    "loc_la_poubelle" -> {
                                        laPoubelleInitialMode = BistroMode.FRONT
                                        currentTab = GameTab.LA_POUBELLE
                                    }
                                    "loc_outside_la_poubelle" -> {
                                        laPoubelleInitialMode = BistroMode.OUTSIDE_PATIO
                                        currentTab = GameTab.LA_POUBELLE
                                    }
                                    "loc_skyscraper_hub" -> currentTab = GameTab.SKYSCRAPER
                                    "loc_storefront" -> currentTab = GameTab.STOREFRONT
                                    "loc_auction_house" -> currentTab = GameTab.AUCTION
                                    else -> currentTab = GameTab.MINIGAME
                                }
                            },
                            billboards = session.billboards,
                        )
                    }

                    GameTab.MISSIONS -> {
                        MissionsScreen(
                            save = save,
                            onClaimMission = { id ->
                                val reward = viewModel.claimDailyMission(id)
                                if (reward > 0) sfxManager.play(SoundEffect.COIN_CATCH) else sfxManager.playButtonClick()
                            },
                            onNavigateToTab = { tab ->
                                sfxManager.playTabSwitch()
                                currentTab = tab
                            },
                            onOpenAchievements = {
                                sfxManager.playTabSwitch()
                                currentTab = GameTab.ACHIEVEMENTS
                            },
                        )
                    }

                    GameTab.SHOP -> {
                        ShopScreen(
                            save = save,
                            catalog = catalog,
                            onPurchaseOrUse = { item ->
                                viewModel.purchaseOrUseItem(item)
                                sfxManager.play(SoundEffect.SHOP_BUY)
                            },
                            onEquip = { item ->
                                viewModel.equipItem(item)
                                sfxManager.play(SoundEffect.EQUIP_ITEM)
                            },
                            onPurchaseDeal = { offer ->
                                viewModel.purchaseDiscountDeal(offer)
                                sfxManager.play(SoundEffect.SHOP_BUY)
                            },
                            onPurchaseUpgrade = { prodId ->
                                viewModel.purchaseStoreUpgrade(prodId)
                                sfxManager.play(SoundEffect.SHOP_BUY)
                            },
                            onPurchaseTheme = { themeId ->
                                viewModel.purchaseApartmentTheme(themeId)
                                sfxManager.play(SoundEffect.SHOP_BUY)
                            },
                            onPurchaseSticker = { stickerId ->
                                if (viewModel.buyGraffitiSticker(stickerId)) {
                                    sfxManager.play(SoundEffect.SHOP_BUY)
                                } else {
                                    sfxManager.playButtonError()
                                }
                            },
                            onApplySticker = { stickerId ->
                                if (viewModel.applyGraffitiSticker(stickerId)) {
                                    sfxManager.playSprayCanClack()
                                    sfxManager.playSprayHiss()
                                    sprayCanHaptics.triggerCanClackPulse()
                                }
                            },
                            onPurchaseCrateIap = { tier ->
                                if (viewModel.openSupplyCrate(tier, viaIap = true)) {
                                    sfxManager.play(SoundEffect.SCAVENGE_JACKPOT)
                                }
                            },
                            onPurchaseCrateCoins = { tier ->
                                if (viewModel.openSupplyCrate(tier, viaIap = false)) {
                                    sfxManager.play(SoundEffect.SCAVENGE_JACKPOT)
                                } else {
                                    sfxManager.playButtonError()
                                }
                            },
                        )
                    }

                    GameTab.WARDROBE -> {
                        WardrobeScreen(
                            save = save,
                            catalog = catalog,
                            onEquip = { item ->
                                viewModel.equipItem(item)
                                sfxManager.play(SoundEffect.EQUIP_ITEM)
                            },
                            onRepair = { id ->
                                viewModel.repairFurniture(id)
                                sfxManager.play(SoundEffect.REPAIR_FIX)
                            },
                            onRepairDoor = {
                                viewModel.repairDoor()
                                sfxManager.play(SoundEffect.REPAIR_FIX)
                            },
                            onRepairWindow = {
                                viewModel.repairWindow()
                                sfxManager.play(SoundEffect.REPAIR_FIX)
                            },
                            onSprayTag = { tagId ->
                                sfxManager.playSprayCanClack()
                                sfxManager.playSprayHiss()
                                sprayCanHaptics.triggerCanClackPulse()
                                sprayCanHaptics.triggerNozzlePulse()
                                viewModel.sprayGraffitiTag(tagId)
                            },
                            onBuySticker = { stickerId ->
                                if (viewModel.buyGraffitiSticker(stickerId)) {
                                    sfxManager.play(SoundEffect.SHOP_BUY)
                                } else {
                                    sfxManager.playButtonError()
                                }
                            },
                            onApplySticker = { stickerId ->
                                if (viewModel.applyGraffitiSticker(stickerId)) {
                                    sfxManager.playSprayCanClack()
                                    sfxManager.playSprayHiss()
                                    sprayCanHaptics.triggerCanClackPulse()
                                }
                            },
                        )
                    }

                    GameTab.MINIGAME -> {
                        MinigameScreen(
                            save = save,
                            catalog = catalog,
                            initialArcadeMode = currentArcadeMode,
                            onArcadeModeChanged = { currentArcadeMode = it },
                            onRoundComplete = { coins, score ->
                                viewModel.recordMinigameResult(coins, score)
                                sfxManager.play(SoundEffect.COIN_CATCH)
                            },
                            onCoinCatch = {
                                viewModel.recordMinigameItemCollected()
                                sfxManager.playScrapCollect(null)
                            },
                            onBrickHit = { sfxManager.play(SoundEffect.BRICK_HIT) },
                            onUseScavengedItem = { item ->
                                viewModel.useScavengedItem(item)
                                sfxManager.play(SoundEffect.FEED)
                            },
                            onRecordScavengeHaul = { items, coins, loc ->
                                viewModel.recordScavengeHaul(items, coins, loc)
                                if (items.isNotEmpty()) {
                                    sfxManager.playScrapCollect(null)
                                } else {
                                    sfxManager.play(SoundEffect.COIN_CATCH)
                                }
                            },
                            onPlayRummageSfx = { sfxManager.play(SoundEffect.SCAVENGE_RUMMAGE) },
                            onPlayJackpotSfx = { sfxManager.play(SoundEffect.SCAVENGE_JACKPOT) },
                            onPlayAlertSfx = { sfxManager.play(SoundEffect.POLICE_SIREN) },
                            onRecycleSortSfx = { sfxManager.playScrapCollect(isRecycle = true) },
                            onTrashSortSfx = { sfxManager.playScrapCollect(isRecycle = false) },
                            onWrongBinSfx = { sfxManager.play(SoundEffect.SCRAP_WRONG_BIN) },
                            onBinSlideSfx = { sfxManager.play(SoundEffect.BIN_SLIDE) },
                            onCrowdCheerSfx = { sfxManager.playCrowdCheer() },
                            onCrowdBooSfx = { sfxManager.playCrowdBoo() },
                            onDiceRollSfx = { sfxManager.playDiceRoll() },
                            scannerState = session.scannerState,
                            onToggleOrAcquireScanner = { viewModel.acquireOrToggleScanner() },
                            onCycleScannerChannel = { viewModel.cycleScannerChannel() },
                            onToggleScannerCollapse = { viewModel.toggleScannerCollapsed() },
                            onToggleScannerHold = { viewModel.toggleScannerHold() },
                            onCycleScannerBank = { viewModel.cycleScannerBank() },
                            onCycleScannerArea = { viewModel.cycleScannerArea() },
                            onConsumeLocationPlay = { viewModel.consumeLocationMinigamePlay() },
                            onGrantBonusLocationPlay = { viewModel.grantBonusLocationMinigamePlay() },
                            onRecordLocationGameResult = { title, coins, score, karma, perf ->
                                viewModel.recordLocationMinigameResult(title, coins, score, karma, perf)
                                if (coins > 0) sfxManager.play(SoundEffect.COIN_CATCH)
                            },
                            onOpenStorefront = {
                                sfxManager.playTabSwitch()
                                currentTab = GameTab.STOREFRONT
                            },
                            onArcadeRoundStart = { title ->
                                shareRecorder.restartArcadeHighlight(title)
                            },
                            onShareArcadeNow = { title, summary, preferVideo ->
                                sfxManager.playMenuTransition(opening = true)
                                scope.launch {
                                    capturedShareBitmap = shareRecorder.captureCrispGameBitmap(gameRootView)
                                    shareArcadeTitle = title
                                    shareArcadeSummary = summary
                                    openShareVideoTab = preferVideo
                                    openShareLiveTab = false
                                    showClipShareDialog = true
                                }
                            },
                            onTerrletWarzSpin = { wagerCoins, payoutCoins, isJackpot ->
                                viewModel.recordTerrletWarzSpin(wagerCoins, payoutCoins, isJackpot)
                            },
                            onSandboxCashEarned = { coins, score, impacts ->
                                viewModel.recordRagdollSandboxCash(coins, score, impacts)
                                if (coins > 0L) sfxManager.play(SoundEffect.COIN_CATCH)
                            },
                            onOpenJunkCrew = {
                                sfxManager.playMenuTransition(opening = true)
                                showJunkCrewDialog = true
                            },
                        )
                    }

                    GameTab.STOREFRONT -> {
                        StorefrontScreen(
                            save = save,
                            catalog = catalog,
                            onPurchaseUpgrade = { id ->
                                viewModel.purchaseStoreUpgrade(id)
                                soundManager.playCoinCatch()
                            },
                            onPurchaseTheme = { themeId ->
                                viewModel.purchaseApartmentTheme(themeId)
                                soundManager.playCoinCatch()
                            },
                            onPurchaseConsumable = { item ->
                                viewModel.purchaseOrUseItem(item)
                                soundManager.playCoinCatch()
                            },
                            onUseConsumableFromInventory = { item ->
                                viewModel.useStoreItemFromInventory(item)
                            },
                            onPurchaseSticker = { stickerId ->
                                if (viewModel.buyGraffitiSticker(stickerId)) {
                                    sfxManager.play(SoundEffect.SHOP_BUY)
                                } else {
                                    sfxManager.playButtonError()
                                }
                            },
                            onApplySticker = { stickerId ->
                                if (viewModel.applyGraffitiSticker(stickerId)) {
                                    sfxManager.playSprayCanClack()
                                    sfxManager.playSprayHiss()
                                    sprayCanHaptics.triggerCanClackPulse()
                                }
                            },
                            onPurchaseCrateIap = { tier ->
                                if (viewModel.openSupplyCrate(tier, viaIap = true)) {
                                    sfxManager.play(SoundEffect.SCAVENGE_JACKPOT)
                                }
                            },
                            onPurchaseCrateCoins = { tier ->
                                if (viewModel.openSupplyCrate(tier, viaIap = false)) {
                                    sfxManager.play(SoundEffect.SCAVENGE_JACKPOT)
                                } else {
                                    sfxManager.playButtonError()
                                }
                            },
                        )
                    }

                    GameTab.AUCTION -> {
                        AuctionHouseScreen(
                            save = save,
                            onBidAuction = { item, bid ->
                                soundManager.playCoinCatch()
                            },
                            onBuyoutAuction = { item ->
                                soundManager.playCoinCatch()
                            },
                        )
                    }

                    GameTab.LA_POUBELLE -> {
                        LaPoubelleScreen(
                            save = save,
                            catalog = catalog,
                            dayCycleProgress = session.dayCycleProgress,
                            weather = WeatherType.fromRaw(save.weather),
                            lakersWinActive = lakersGameState.isCelebrationActive,
                            initialMode = laPoubelleInitialMode,
                            onOrderBistroMeal = { name, cost, hunger ->
                                val ok = viewModel.orderLaPoubelleMeal(name, cost, hunger)
                                if (ok) soundManager.playFeed()
                            },
                            onDumpsterDive = {
                                viewModel.diveLaPoubelleDumpster()
                                soundManager.playTrashClank()
                            },
                            onWillyGIntel = { viewModel.interactWillyGIntel() },
                            onWillyGShoutout = { viewModel.interactWillyGShoutout() },
                            onSpeakNpcLine = { line, profile ->
                                soundManager.speakCharacterLine(line, profile)
                            },
                            onOutsideBusk = {
                                val tips = viewModel.outsideLaPoubelleBusk()
                                if (tips > 0L) sfxManager.play(SoundEffect.COIN_CATCH)
                            },
                            onSwipePatioScraps = {
                                if (viewModel.swipeLaPoubellePatioLeftovers()) {
                                    soundManager.playFeed()
                                }
                            },
                            onPatioChill = {
                                viewModel.chillLaPoubellePatio()
                                sfxManager.playButtonConfirm()
                            },
                        )
                    }

                    GameTab.HOLLYWOOD_STATION -> {
                        HollywoodStationScreen(
                            save = save,
                            onBuyIntel = { viewModel.buyHollywoodIntel() },
                            onPayFines = { viewModel.payHollywoodFines() },
                            onTurnIn = { viewModel.turnInHollywood() },
                            onWillyGIntel = { viewModel.interactWillyGIntel() },
                        )
                    }

                    GameTab.SKYSCRAPER -> {
                        SkyscraperHubScreen(
                            save = save,
                            syncedPlatform = session.globalTvPlatform,
                            syncedUrl = session.globalTvUrl,
                            tickerMessage = session.serverAnnouncementTicker,
                        )
                    }

                    GameTab.ACHIEVEMENTS -> {
                        AchievementsScreen(
                            save = save,
                            onClaimBadge = { badgeId ->
                                val coins = viewModel.claimAchievement(badgeId)
                                if (coins > 0) soundManager.playCoinCatch()
                            },
                            onBack = { currentTab = GameTab.APARTMENT },
                        )
                    }

                    GameTab.CLOUD_SYNC -> {
                        SyncStatusScreen(
                            save = save,
                            syncStatus = syncStatus,
                            onForceSync = {
                                sfxManager.playButtonConfirm()
                                viewModel.forceSyncNow()
                            },
                            onBack = { currentTab = GameTab.APARTMENT },
                        )
                    }

                    GameTab.ADMIN -> {
                        AdminPanelScreen(
                            currentUserId = currentUserId,
                            save = save,
                            session = session,
                            onGrantCash = { viewModel.grantAdminCash(it) },
                            onAdjustKarma = { viewModel.adminAdjustKarma(it) },
                            onRefillNeeds = { viewModel.adminRefillAllNeeds() },
                            onUnlockAll = { viewModel.unlockAllAdmin() },
                            onApplyTheme = { viewModel.purchaseApartmentTheme(it) },
                            onSetWeather = { viewModel.adminSetWeather(it) },
                            onTriggerPatrolCheck = { viewModel.adminTriggerPatrolCheck() },
                            onTriggerPoliceRaid = { viewModel.adminTriggerPoliceRaid() },
                            onSyncTvChannel = { p: String, u: String -> viewModel.adminSyncTvChannel(p, u) },
                            onUpdateBillboard = { id: String, sp: String, msg: String -> viewModel.adminUpdateBillboard(id, sp, msg) },
                            onResetBillboards = { viewModel.adminResetBillboards() },
                            onBroadcastTicker = { viewModel.adminBroadcastTicker(it) },
                            onClose = { currentTab = GameTab.APARTMENT },
                        )
                    }
                }



                // Live Streaming Indicator Pill (visible across all tabs & arcade games when live)
                if (liveState.isLive || liveState.isConnecting) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 10.dp, top = 8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(NeonRed.copy(alpha = 0.94f))
                            .border(1.dp, ChalkWhite, RoundedCornerShape(6.dp))
                            .clickable {
                                openShareLiveTab = true
                                showClipShareDialog = true
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("live_stream_hud_badge"),
                    ) {
                        Text(
                            text = if (liveState.isLive) {
                                "● LIVE ${liveState.elapsedSeconds}s • ${liveState.platform.shortTag} (${liveState.fps}fps)"
                            } else {
                                "● CONNECTING ${liveState.platform.shortTag}..."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ChalkWhite,
                        )
                    }
                }

                // Icon-only edge slide tabs (Utility side: Arcade & Scanner; Opposite side: Backpack & Storage)
                val hasExpandedDoorwayPopup = currentTab == GameTab.APARTMENT &&
                    activeDoorwayEventKey(session) != null &&
                    !isEventMinimized &&
                    save.energy > 0.0
                val anyDrawerOpen = showArcadeDrawer || showScannerDrawer || showBackpackDrawer || showStorageDrawer

                if (!hasExpandedDoorwayPopup && !anyDrawerOpen) {
                    // Side 1: Arcade & Scanner Edge Tabs
                    Box(
                        modifier = Modifier
                            .align(if (utilitySideLeft) Alignment.CenterStart else Alignment.CenterEnd)
                            .padding(horizontal = 2.dp)
                            .padding(bottom = 52.dp),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = if (utilitySideLeft) Alignment.Start else Alignment.End,
                        ) {
                            val firstIsArcade = utilityOrderTop == 0
                            UtilityEdgeTabButton(
                                title = if (firstIsArcade) "ARCADE" else "SCANNER",
                                icon = if (firstIsArcade) Icons.Default.SportsEsports else Icons.Default.Radio,
                                accentColor = if (firstIsArcade) StreetAmber else RainCyan,
                                isLeft = utilitySideLeft,
                                isBuildMode = isEditAptMode,
                                testTag = if (firstIsArcade) "arcade_drawer_edge_tab" else "scanner_drawer_edge_tab",
                                onClick = {
                                    sfxManager.playMenuTransition(opening = true)
                                    openOnlyDrawer(if (firstIsArcade) "arcade" else "scanner")
                                },
                                onDragOrMove = {
                                    if (isEditAptMode) {
                                        utilityOrderTop = 1 - utilityOrderTop
                                        sfxManager.playButtonClick()
                                    }
                                },
                                onSlideOpen = {
                                    sfxManager.playMenuTransition(opening = true)
                                    openOnlyDrawer(if (firstIsArcade) "arcade" else "scanner")
                                },
                            )
                            UtilityEdgeTabButton(
                                title = if (firstIsArcade) "SCANNER" else "ARCADE",
                                icon = if (firstIsArcade) Icons.Default.Radio else Icons.Default.SportsEsports,
                                accentColor = if (firstIsArcade) RainCyan else StreetAmber,
                                isLeft = utilitySideLeft,
                                isBuildMode = isEditAptMode,
                                testTag = if (firstIsArcade) "scanner_drawer_edge_tab" else "arcade_drawer_edge_tab",
                                onClick = {
                                    sfxManager.playMenuTransition(opening = true)
                                    openOnlyDrawer(if (firstIsArcade) "scanner" else "arcade")
                                },
                                onDragOrMove = {
                                    if (isEditAptMode) {
                                        utilityOrderTop = 1 - utilityOrderTop
                                        sfxManager.playButtonClick()
                                    }
                                },
                                onSlideOpen = {
                                    sfxManager.playMenuTransition(opening = true)
                                    openOnlyDrawer(if (firstIsArcade) "scanner" else "arcade")
                                },
                            )
                        }
                    }

                    // Side 2 (Opposite Side): Backpack & Storage Crate Edge Tabs
                    val storageSideLeft = !utilitySideLeft
                    Box(
                        modifier = Modifier
                            .align(if (storageSideLeft) Alignment.CenterStart else Alignment.CenterEnd)
                            .padding(horizontal = 2.dp)
                            .padding(bottom = 52.dp),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = if (storageSideLeft) Alignment.Start else Alignment.End,
                        ) {
                            val firstIsBackpack = storageOrderTop == 0
                            UtilityEdgeTabButton(
                                title = if (firstIsBackpack) "BACKPACK" else "STORAGE",
                                icon = if (firstIsBackpack) Icons.Default.Backpack else Icons.Default.Inventory2,
                                accentColor = if (firstIsBackpack) StreetAmber else RainCyan,
                                isLeft = storageSideLeft,
                                isBuildMode = isEditAptMode,
                                testTag = if (firstIsBackpack) "backpack_drawer_edge_tab" else "storage_drawer_edge_tab",
                                onClick = {
                                    sfxManager.playMenuTransition(opening = true)
                                    openOnlyDrawer(if (firstIsBackpack) "backpack" else "storage")
                                },
                                onDragOrMove = {
                                    if (isEditAptMode) {
                                        storageOrderTop = 1 - storageOrderTop
                                        sfxManager.playButtonClick()
                                    }
                                },
                                onSlideOpen = {
                                    sfxManager.playMenuTransition(opening = true)
                                    openOnlyDrawer(if (firstIsBackpack) "backpack" else "storage")
                                },
                            )
                            UtilityEdgeTabButton(
                                title = if (firstIsBackpack) "STORAGE" else "BACKPACK",
                                icon = if (firstIsBackpack) Icons.Default.Inventory2 else Icons.Default.Backpack,
                                accentColor = if (firstIsBackpack) RainCyan else StreetAmber,
                                isLeft = storageSideLeft,
                                isBuildMode = isEditAptMode,
                                testTag = if (firstIsBackpack) "storage_drawer_edge_tab" else "backpack_drawer_edge_tab",
                                onClick = {
                                    sfxManager.playMenuTransition(opening = true)
                                    openOnlyDrawer(if (firstIsBackpack) "storage" else "backpack")
                                },
                                onDragOrMove = {
                                    if (isEditAptMode) {
                                        storageOrderTop = 1 - storageOrderTop
                                        sfxManager.playButtonClick()
                                    }
                                },
                                onSlideOpen = {
                                    sfxManager.playMenuTransition(opening = true)
                                    openOnlyDrawer(if (firstIsBackpack) "storage" else "backpack")
                                },
                            )
                        }
                    }
                }

                // UNIFIED SPRING-PHYSICS SLIDE-OUT DRAWERS (Strictly constrained above bottom items)
                val drawerBottomClearance = if (currentTab == GameTab.APARTMENT) 84.dp else 10.dp

                // 1. Arcade Games Slide-Out Drawer
                FlickableSideDrawer(
                    visible = showArcadeDrawer,
                    isLeft = utilitySideLeft,
                    title = "ARCADE ALLEY",
                    subtitle = "6TH ST MINIGAMES",
                    icon = Icons.Default.SportsEsports,
                    accentColor = StreetAmber,
                    bottomClearance = drawerBottomClearance,
                    drawerTag = "arcade_games_drawer",
                    flickHandleTag = "arcade_flick_shut_handle",
                    closeTag = "close_arcade_drawer",
                    onDismiss = {
                        showArcadeDrawer = false
                        sfxManager.playMenuTransition(opening = false)
                    },
                    footerContent = if (isEditAptMode) {
                        {
                            DrawerSideSwapButton(
                                currentLeft = utilitySideLeft,
                                onSwap = {
                                    utilitySideLeft = !utilitySideLeft
                                    sfxManager.playButtonClick()
                                },
                            )
                        }
                    } else null,
                ) {
                    var drawerAreaCasino by remember { mutableStateOf(currentArcadeMode.isCasino) }
                    val drawerModes = remember(drawerAreaCasino) {
                        ArcadeGameMode.entries.filter { it.isCasino == drawerAreaCasino }
                    }
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Tabs for Arcade Games & Casino Games inside the pullout drawer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                color = if (!drawerAreaCasino) StreetAmber else SteelPanel,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (!drawerAreaCasino) ChalkWhite else BorderPixel),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        sfxManager.playTabSwitch()
                                        drawerAreaCasino = false
                                    }
                                    .testTag("drawer_tab_arcade_games"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SportsEsports,
                                        contentDescription = "Arcade Games",
                                        tint = if (!drawerAreaCasino) AsphaltBlack else StreetAmber,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "ARCADE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (!drawerAreaCasino) AsphaltBlack else ChalkWhite,
                                    )
                                }
                            }
                            Surface(
                                color = if (drawerAreaCasino) NeonRed else SteelPanel,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (drawerAreaCasino) ChalkWhite else BorderPixel),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        sfxManager.playTabSwitch()
                                        drawerAreaCasino = true
                                    }
                                    .testTag("drawer_tab_casino_games"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Casino,
                                        contentDescription = "Casino Games",
                                        tint = if (drawerAreaCasino) ChalkWhite else NeonRed,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "CASINO",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ChalkWhite,
                                    )
                                }
                            }
                        }

                        if (drawerAreaCasino) {
                            Text(
                                text = "6TH ST CASINO AREA • VIRTUAL STREET BUCKS",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = StreetAmber,
                            )
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(drawerModes) { mode ->
                                ArcadeDrawerCard(
                                    mode = mode,
                                    onClick = {
                                        sfxManager.playButtonConfirm()
                                        sfxManager.playTabSwitch()
                                        currentArcadeMode = mode
                                        currentTab = GameTab.MINIGAME
                                        showArcadeDrawer = false
                                    },
                                )
                            }
                        }
                    }
                }

                // 2. Police Scanner Slide-Out Drawer
                ScannerDrawerOverlayHost(
                    visible = showScannerDrawer,
                    utilitySideLeft = utilitySideLeft,
                    drawerBottomClearance = drawerBottomClearance,
                    save = save,
                    session = session,
                    settings = settings,
                    soundManager = soundManager,
                    sfxManager = sfxManager,
                    viewModel = viewModel,
                    isEditAptMode = isEditAptMode,
                    scannerVoiceEnabled = scannerVoiceEnabled,
                    hasNotificationPermission = hasNotificationPermission,
                    boomboxOwned = boomboxOwned,
                    activeBoomboxStation = activeBoomboxStation,
                    isAudioMuted = isAudioMuted,
                    activeMediaSource = activeMediaSource,
                    onSettingsChanged = onSettingsChanged,
                    onTtsEnabledChanged = { enabled ->
                        scannerVoiceEnabled = enabled
                        if (!enabled) soundManager.stopScannerVoice()
                    },
                    onDismiss = {
                        showScannerDrawer = false
                        sfxManager.playMenuTransition(opening = false)
                    },
                    onSwapUtilitySide = {
                        utilitySideLeft = !utilitySideLeft
                        sfxManager.playButtonClick()
                    },
                    onSwitchMediaSource = { chosen ->
                        activeMediaSource = chosen
                        sfxManager.playButtonClick()
                    },
                    onMediaPlayPause = handleMediaPlayPause,
                    onMediaNext = handleMediaNext,
                    onMediaPrev = handleMediaPrev,
                )

                // 3. Backpack & Mini Fridge Slide-Out Drawer (Opposite Side)
                FlickableSideDrawer(
                    visible = showBackpackDrawer,
                    isLeft = !utilitySideLeft,
                    title = "BACKPACK & FRIDGE",
                    subtitle = "SUPPLIES & RATIONS",
                    icon = Icons.Default.Backpack,
                    accentColor = StreetAmber,
                    bottomClearance = drawerBottomClearance,
                    drawerTag = "backpack_slide_drawer",
                    flickHandleTag = "flick_shut_backpack",
                    closeTag = "mc_inv_close_btn",
                    onDismiss = {
                        showBackpackDrawer = false
                        sfxManager.playMenuTransition(opening = false)
                    },
                ) {
                    MinecraftInventoryContent(
                        initialMode = InventoryContainer.BACKPACK,
                        fridgeSlots = save.fridgeSlots,
                        backpackSlots = save.backpackSlots,
                        catalog = catalog,
                        hasMiniFridge = save.ownedFurnitureIds.contains("furn_mini_fridge"),
                        onUpdateSlots = { newFridge, newBackpack ->
                            viewModel.updateInventories(newFridge, newBackpack)
                            sfxManager.playButtonClick()
                        },
                        onConsumeItem = { container, slot ->
                            viewModel.consumeInventorySlot(container, slot)
                            sfxManager.play(SoundEffect.FEED)
                        },
                        onDropItemInRoom = { container, slot ->
                            viewModel.dropFoodToApartment(container, slot)
                            sfxManager.play(SoundEffect.THUMP)
                        },
                        onSendKrappyToFridge = {
                            sfxManager.playButtonClick()
                            viewModel.requestKrappyWalkToFridge()
                        },
                        onOpenStore = {
                            closeAllDrawers()
                            sfxManager.playTabSwitch()
                            currentTab = GameTab.SHOP
                        },
                        onClose = {
                            showBackpackDrawer = false
                            sfxManager.playMenuTransition(opening = false)
                        },
                        showHeaderClose = false,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // 4. Apartment Storage Crate Slide-Out Drawer (Opposite Side)
                FlickableSideDrawer(
                    visible = showStorageDrawer,
                    isLeft = !utilitySideLeft,
                    title = "APARTMENT STORAGE",
                    subtitle = "UNPACK & PACK GEAR",
                    icon = Icons.Default.Inventory2,
                    accentColor = RainCyan,
                    bottomClearance = drawerBottomClearance,
                    drawerTag = "storage_slide_drawer",
                    flickHandleTag = "flick_shut_storage",
                    closeTag = "apt_box_close_btn",
                    onDismiss = {
                        showStorageDrawer = false
                        sfxManager.playMenuTransition(opening = false)
                    },
                ) {
                    ApartmentInventoryBoxContent(
                        save = save,
                        catalog = catalog,
                        onRetrieveItem = { id ->
                            viewModel.retrieveFurnitureItem(id)
                            sfxManager.play(SoundEffect.THUMP)
                        },
                        onStoreItem = { id ->
                            viewModel.storeFurnitureItem(id)
                            sfxManager.play(SoundEffect.THUMP)
                        },
                        onClose = {
                            showStorageDrawer = false
                            sfxManager.playMenuTransition(opening = false)
                        },
                        showHeader = false,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            session.lastCrateOutcome?.let { crateOutcome ->
                CrateOpenRevealDialog(
                    outcome = crateOutcome,
                    onDismiss = { viewModel.dismissCrateOutcome() },
                )
            }

            // NOW PLAYING MEDIA PLAYBACK BAR (Visible when Scanner or LA Radio is active)
            AnimatedVisibility(
                visible = session.scannerState.isPowerOn || session.boomboxPlaying,
            ) {
                NowPlayingMediaControlBar(
                    snapshot = scannerSnapshot,
                    scannerOwned = session.scannerState.isOwned,
                    boomboxOwned = boomboxOwned,
                    onSwitchSource = handleSwitchMediaSource,
                    onPrev = handleMediaPrev,
                    onPlayPause = handleMediaPlayPause,
                    onNext = handleMediaNext,
                    onToggleMute = { soundManager.toggleMute() },
                )
            }

            // BOTTOM NAVIGATION BAR (APT centered)
            MainGameBottomNav(
                currentTab = currentTab,
                onSelectTab = { tab ->
                    if (tab != currentTab) {
                        sfxManager.playTabSwitch()
                    } else {
                        sfxManager.playButtonClick()
                    }
                    closeAllDrawers()
                    currentTab = tab
                },
            )
        }

        // OVERLAY DIALOGS (Share, Discord, Options, Pawn Shop, Graffiti)
        MainGameDialogsOverlay(
            context = context,
            gameRootView = gameRootView,
            scope = scope,
            currentUserId = currentUserId,
            currentUserEmail = currentUserEmail,
            save = save,
            session = session,
            syncStatus = syncStatus,
            catalog = catalog,
            settings = settings,
            discordPayload = discordPayload,
            discordActivityPrefs = discordActivityPrefs,
            shareRecorder = shareRecorder,
            liveStreamer = liveStreamer,
            capturedShareBitmap = capturedShareBitmap,
            showClipShareDialog = showClipShareDialog,
            openShareLiveTab = openShareLiveTab,
            openShareVideoTab = openShareVideoTab,
            shareArcadeTitle = shareArcadeTitle,
            shareArcadeSummary = shareArcadeSummary,
            showDiscordDialog = showDiscordDialog,
            showOptionsDialog = showOptionsDialog,
            showPawnShopDialog = showPawnShopDialog,
            showGraffitiDialog = showGraffitiDialog,
            showJunkCrewDialog = showJunkCrewDialog,
            hasNotificationPermission = hasNotificationPermission,
            viewModel = viewModel,
            sfxManager = sfxManager,
            sprayCanHaptics = sprayCanHaptics,
            onSettingsChanged = onSettingsChanged,
            onDiscordActivityPrefsChanged = { updated -> discordActivityPrefs = updated },
            onCapturedShareBitmapUpdated = { bmp -> capturedShareBitmap = bmp },
            onDismissClipShare = {
                sfxManager.playMenuTransition(opening = false)
                showClipShareDialog = false
                openShareLiveTab = false
                openShareVideoTab = false
            },
            onOpenShareFromDiscord = {
                sfxManager.playMenuTransition(opening = true)
                scope.launch {
                    capturedShareBitmap = shareRecorder.captureCrispGameBitmap(gameRootView)
                    shareArcadeTitle = null
                    shareArcadeSummary = null
                    openShareVideoTab = false
                    openShareLiveTab = false
                    showClipShareDialog = true
                }
            },
            onDismissDiscord = {
                sfxManager.playMenuTransition(opening = false)
                showDiscordDialog = false
            },
            onDismissOptions = {
                sfxManager.playMenuTransition(opening = false)
                showOptionsDialog = false
            },
            onRequestNotificationPermission = {
                sfxManager.playButtonClick()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onNavigateFromOptions = { tab ->
                sfxManager.playTabSwitch()
                showOptionsDialog = false
                currentTab = tab
            },
            onOpenDiscordFromOptions = {
                sfxManager.playMenuTransition(opening = true)
                showOptionsDialog = false
                showDiscordDialog = true
            },
            onDismissPawnShop = {
                sfxManager.playMenuTransition(opening = false)
                showPawnShopDialog = false
            },
            onDismissGraffiti = {
                sfxManager.playMenuTransition(opening = false)
                showGraffitiDialog = false
            },
            onDismissJunkCrew = {
                sfxManager.playMenuTransition(opening = false)
                showJunkCrewDialog = false
            },
            onOpenRagdollArenaFromCrew = {
                sfxManager.playTabSwitch()
                showJunkCrewDialog = false
                currentArcadeMode = ArcadeGameMode.RAGDOLL_SANDBOX
                currentTab = GameTab.MINIGAME
            },
        )

        // Interactive Moral Survival Dilemma Notification Card (Freezes idle progress while active)
        MoralDilemmaCardOverlay(
            state = session.activeMoralDilemma,
            onSelectChoice = { choiceId ->
                val outcome = viewModel.resolveMoralDilemma(choiceId)
                if (outcome != null) {
                    when (outcome.soundCue) {
                        "COIN_CATCH" -> sfxManager.play(SoundEffect.COIN_CATCH)
                        "TRASH_CHIME" -> sfxManager.play(SoundEffect.TRASH_CHIME)
                        else -> sfxManager.play(SoundEffect.BUTTON_CONFIRM)
                    }
                }
            },
            onDismissOrResume = {
                sfxManager.play(SoundEffect.BUTTON_CONFIRM)
                viewModel.dismissMoralDilemma()
            },
        )

        // Gritty CRT Retro Scanline & Phosphor Visual Overlay (Draped over the entire screen)
        RetroScanlineOverlay(
            enabled = settings.crtScanlinesEnabled,
        )
    }
}

@Composable
private fun MediaAndScannerEffects(
    context: Context,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    soundManager: SoundManager,
    sfxManager: SoundEffectManager,
    viewModel: KrappyViewModel,
    session: KrappySessionState,
    settings: GameSettings,
    scannerSnapshot: ScannerNotificationSnapshot,
    currentTab: GameTab,
    currentArcadeMode: ArcadeGameMode,
    scannerVoiceEnabled: Boolean,
    showScannerDrawer: Boolean,
    boomboxOwned: Boolean,
    activeMediaSource: NowPlayingSource,
    onSwitchMediaSource: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onOpenScannerDrawer: () -> Unit,
    onMinimizeDoorwayEvent: () -> Unit,
) {
    val scope = rememberCoroutineScope()

    // Lifecycle, Background Audio & Guaranteed Save Flush Sync
    DisposableEffect(lifecycleOwner, soundManager, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    soundManager.setAppPaused(false)
                }
                Lifecycle.Event.ON_RESUME -> {
                    soundManager.setAppPaused(false)
                    viewModel.requestSyncIfDirty()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.flushToCloud()
                }
                Lifecycle.Event.ON_STOP -> {
                    soundManager.setAppPaused(true)
                    viewModel.flushToCloud()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(
        settings.backgroundScannerEnabled,
        session.scannerState.isPowerOn,
        session.boomboxPlaying,
    ) {
        soundManager.setBackgroundScannerActive(
            settings.backgroundScannerEnabled && (session.scannerState.isPowerOn || session.boomboxPlaying),
        )
    }

    LaunchedEffect(session.boomboxPlaying, session.boomboxStationIndex) {
        soundManager.setBoomboxState(session.boomboxPlaying, session.boomboxStationIndex)
    }

    LaunchedEffect(
        scannerSnapshot,
        settings.backgroundScannerEnabled,
    ) {
        ScannerServiceBridge.updateSnapshot(scannerSnapshot)
        if (settings.backgroundScannerEnabled && (scannerSnapshot.powerOn || scannerSnapshot.boomboxPlaying)) {
            PoliceScannerService.startOrUpdate(context)
        } else {
            PoliceScannerService.stop(context)
        }
    }

    LaunchedEffect(Unit) {
        LakersGameSyncManager.init(scope)
    }

    LaunchedEffect(session.dayCycleProgress) {
        soundManager.updateDayProgress(session.dayCycleProgress)
    }

    LaunchedEffect(session.policeVisit?.visitId, session.policeVisit?.resolved) {
        soundManager.setRaidActive(session.policeVisit != null && !session.policeVisit.resolved)
    }

    LaunchedEffect(currentTab, currentArcadeMode) {
        val env = when (currentTab) {
            GameTab.MINIGAME -> when (currentArcadeMode) {
                ArcadeGameMode.HOT_DOG -> GameplaySoundEnvironment.METRO_PLATFORM
                ArcadeGameMode.SCRAP -> GameplaySoundEnvironment.TRASH_SORT_DEPOT
                ArcadeGameMode.FREESTYLE -> GameplaySoundEnvironment.FREESTYLE_STAGE
                ArcadeGameMode.DICE,
                ArcadeGameMode.TERRLET_WARZ,
                ArcadeGameMode.RAGDOLL_SANDBOX -> GameplaySoundEnvironment.BACK_ALLEY_DICE
                ArcadeGameMode.SCAVENGER -> GameplaySoundEnvironment.SCAVENGER_YARD
                ArcadeGameMode.HUSTLE -> GameplaySoundEnvironment.STREET_HUSTLE
            }
            GameTab.LA_POUBELLE -> GameplaySoundEnvironment.LA_POUBELLE_PATIO
            else -> GameplaySoundEnvironment.APARTMENT
        }
        soundManager.setGameplayEnvironment(env)
    }

    DisposableEffect(soundManager) {
        soundManager.onScannerSpeakingChanged = { speaking ->
            viewModel.setScannerTtsSpeaking(speaking)
        }
        onDispose {
            soundManager.onScannerSpeakingChanged = null
        }
    }

    LaunchedEffect(session.scannerState.isPowerOn) {
        if (!session.scannerState.isPowerOn) {
            soundManager.stopScannerVoice()
        }
    }

    LaunchedEffect(
        session.scannerState.currentTransmission,
        session.scannerState.replaySeq,
        session.scannerState.isPowerOn,
        scannerVoiceEnabled,
    ) {
        val st = session.scannerState
        if (!st.isPowerOn || !scannerVoiceEnabled) return@LaunchedEffect
        if (st.currentTransmission.isBlank() || st.currentTransmission.contains("SCANNING 240 E 6TH ST")) {
            return@LaunchedEffect
        }
        val ch = st.activeChannel
        val isPriority = st.isLockedOnThreat ||
            st.severity == ScannerAlertSeverity.WARNING ||
            st.severity == ScannerAlertSeverity.LOCKED
        soundManager.speakScannerDispatch(
            rawText = st.currentTransmission,
            isPriority = isPriority,
            agency = ch.agency,
            voicePitch = ch.voicePitch,
            voiceRate = ch.voiceRate,
            voiceType = ch.voiceType,
        )
    }

    LaunchedEffect(session.scannerState.squelchOpenSeq) {
        if (session.scannerState.squelchOpenSeq > 0L && session.scannerState.isPowerOn) {
            soundManager.playScannerSquelchOpen()
        }
    }

    LaunchedEffect(session.scannerState.scanTickSeq) {
        if (session.scannerState.scanTickSeq > 0L && session.scannerState.isPowerOn) {
            soundManager.playScannerScanTick()
        }
    }

    LaunchedEffect(session.policeVisit?.visitId) {
        val visit = session.policeVisit
        if (visit != null && !visit.doorOpened && !visit.resolved) {
            soundManager.playDoorKnock(isPolice = true)
        }
    }
    LaunchedEffect(session.doorDashVisit?.deliveryId) {
        val visit = session.doorDashVisit
        if (visit != null && !visit.doorOpened && !visit.resolved) {
            soundManager.playDoorKnock(isPolice = false)
        }
    }
    LaunchedEffect(session.neighborVisit?.visitId) {
        val visit = session.neighborVisit
        if (visit != null && !visit.doorOpened && !visit.resolved) {
            soundManager.playDoorKnock(isPolice = false)
        }
    }

    LaunchedEffect(session.policeEvasion.mode) {
        if (session.policeEvasion.mode != PoliceEvasionMode.NONE) {
            onMinimizeDoorwayEvent()
        }
    }

    LaunchedEffect(session.fireEscapeExitSeq) {
        if (session.fireEscapeExitSeq > 0L) {
            soundManager.playDoorOpen()
            sfxManager.play(SoundEffect.POLICE_SIREN)
        }
    }

    LaunchedEffect(session.policeSpottedSeq) {
        if (session.policeSpottedSeq > 0L) {
            sfxManager.play(SoundEffect.POLICE_SIREN)
        }
    }

    LaunchedEffect(session.vandalismAlertSeq) {
        if (session.vandalismAlertSeq > 0L) {
            sfxManager.play(SoundEffect.POLICE_SIREN)
            soundManager.playDoorKnock(isPolice = true)
        }
    }

    LaunchedEffect(session.territoryLossAlertSeq) {
        if (session.territoryLossAlertSeq > 0L) {
            sfxManager.playSprayCanClack()
        }
    }

    LaunchedEffect(activeMediaSource, boomboxOwned) {
        ScannerServiceBridge.actions.collect { action ->
            when (action) {
                ScannerAction.PLAY -> {
                    if (activeMediaSource == NowPlayingSource.LA_RADIO && boomboxOwned) {
                        viewModel.setBoomboxPlaying(true)
                    } else {
                        viewModel.setScannerPower(true)
                    }
                }
                ScannerAction.PAUSE -> {
                    if (activeMediaSource == NowPlayingSource.LA_RADIO && boomboxOwned) {
                        viewModel.setBoomboxPlaying(false)
                    } else {
                        viewModel.setScannerPower(false)
                    }
                }
                ScannerAction.TOGGLE_PLAY_PAUSE -> onMediaPlayPause()
                ScannerAction.TOGGLE_MUTE -> soundManager.toggleMute()
                ScannerAction.CYCLE_CHANNEL -> viewModel.cycleScannerChannel(1)
                ScannerAction.PREV_CHANNEL -> viewModel.cycleScannerChannel(-1)
                ScannerAction.TOGGLE_POWER -> viewModel.acquireOrToggleScanner()
                ScannerAction.REPLAY_DISPATCH -> viewModel.replayScannerDispatch()
                ScannerAction.TOGGLE_BOOMBOX -> viewModel.toggleBoombox()
                ScannerAction.NEXT_RADIO_STATION -> viewModel.nextBoomboxStation()
                ScannerAction.PREV_RADIO_STATION -> viewModel.prevBoomboxStation()
                ScannerAction.SWITCH_MEDIA_SOURCE -> onSwitchMediaSource()
                ScannerAction.OPEN_SCANNER -> onOpenScannerDrawer()
            }
        }
    }
}

@Composable
private fun ScannerDrawerOverlayHost(
    visible: Boolean,
    utilitySideLeft: Boolean,
    drawerBottomClearance: androidx.compose.ui.unit.Dp,
    save: KrappySave,
    session: KrappySessionState,
    settings: GameSettings,
    soundManager: SoundManager,
    sfxManager: SoundEffectManager,
    viewModel: KrappyViewModel,
    isEditAptMode: Boolean,
    scannerVoiceEnabled: Boolean,
    hasNotificationPermission: Boolean,
    boomboxOwned: Boolean,
    activeBoomboxStation: LaRadioStation,
    isAudioMuted: Boolean,
    activeMediaSource: NowPlayingSource,
    onSettingsChanged: (GameSettings) -> Unit,
    onTtsEnabledChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSwapUtilitySide: () -> Unit,
    onSwitchMediaSource: (NowPlayingSource) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
) {
    val scannerVisualTier = remember(
        save.proScannerUnlocked,
        save.dayCount,
        save.karma,
        save.totalEarned,
    ) {
        PoliceScannerEngine.resolveVisualTier(save)
    }
    val scannerColorTheme = remember(settings.scannerColorThemeId) {
        ScannerColorTheme.fromId(settings.scannerColorThemeId)
    }
    val scannerGlowStops = remember(scannerColorTheme) {
        scannerColorTheme.glowHexStops.mapNotNull { hex ->
            runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
        }.ifEmpty {
            listOf(Color(0xFF00E5FF), Color(0xFF76FF03), Color(0xFFFF5252), Color(0xFFFFEA00))
        }
    }
    val defaultScannerAccent = when (scannerVisualTier) {
        ScannerVisualTier.TIER_1_BASIC -> RainCyan
        ScannerVisualTier.TIER_2_ENHANCED -> Color(0xFF4ADE80)
        ScannerVisualTier.TIER_3_PRO -> Color(0xFF38BDF8)
        ScannerVisualTier.TIER_4_APEX -> Color(0xFFFBBF24)
    }
    val scannerDrawerAccent = remember(scannerColorTheme, scannerVisualTier) {
        if (scannerColorTheme == ScannerColorTheme.SPECTRUM) {
            defaultScannerAccent
        } else {
            runCatching { Color(android.graphics.Color.parseColor(scannerColorTheme.primaryHex)) }
                .getOrDefault(defaultScannerAccent)
        }
    }
    var showScannerOptionsDialog by remember { mutableStateOf(false) }

    FlickableSideDrawer(
        visible = visible,
        isLeft = utilitySideLeft,
        title = "APX-9500 ${scannerVisualTier.codeName}",
        subtitle = scannerVisualTier.hardwareSpec,
        icon = Icons.Default.Radio,
        accentColor = scannerDrawerAccent,
        bottomClearance = drawerBottomClearance,
        drawerTag = "scanner_games_drawer",
        flickHandleTag = if (utilitySideLeft) "flick_shut_scanner_right" else "flick_shut_scanner_left",
        closeTag = "close_scanner_drawer",
        onDismiss = onDismiss,
        neonGlowColors = if (settings.scannerNeonGlowEnabled) scannerGlowStops else null,
        headerBarBottomContent = if (session.scannerState.isOwned) {
            {
                val scannerState = session.scannerState
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0B0F17))
                        .border(1.dp, scannerDrawerAccent.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (scannerState.isPowerOn) Color(0xFF0D2818) else Color(0xFF181C22))
                                .border(
                                    1.dp,
                                    if (scannerState.isPowerOn) scannerDrawerAccent.copy(alpha = 0.85f) else DimSlate,
                                    RoundedCornerShape(4.dp),
                                )
                                .padding(horizontal = 5.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Decryption Hardware Active",
                                tint = if (scannerState.isPowerOn) scannerDrawerAccent else DimSlate,
                                modifier = Modifier.size(10.dp),
                            )
                            Text(
                                text = if (scannerState.isPowerOn) scannerVisualTier.decryptLabel else "ENC",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = if (scannerState.isPowerOn) scannerDrawerAccent else DimSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(scannerDrawerAccent.copy(alpha = 0.14f))
                                .border(1.dp, scannerDrawerAccent.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 3.dp)
                                .testTag("scanner_upgrade_tier_badge"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            repeat(4) { idx ->
                                val lit = idx < scannerVisualTier.level
                                Box(
                                    modifier = Modifier
                                        .size(width = 3.dp, height = 6.dp)
                                        .background(
                                            if (lit) scannerDrawerAccent else scannerDrawerAccent.copy(alpha = 0.2f),
                                            RoundedCornerShape(1.dp),
                                        ),
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.BatteryChargingFull,
                                contentDescription = "Battery",
                                tint = if (!save.proScannerUnlocked && scannerState.battery < 20.0) NeonRed else BodegaGreen,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = if (save.proScannerUnlocked) "INF" else "${scannerState.battery.toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = ChalkWhite,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (scannerState.isPowerOn) BodegaGreen.copy(alpha = 0.25f) else Color(0xFF232832))
                                .border(
                                    1.5.dp,
                                    if (scannerState.isPowerOn) BodegaGreen else Color(0xFF4A5568),
                                    RoundedCornerShape(6.dp),
                                )
                                .clickable {
                                    val next = viewModel.acquireOrToggleScanner()
                                    if (next == true) sfxManager.play(SoundEffect.SCANNER_POWER_ON)
                                    else if (next == false) sfxManager.play(SoundEffect.SCANNER_POWER_OFF)
                                }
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
                                    tint = if (scannerState.isPowerOn) BodegaGreen else ChalkWhite.copy(alpha = 0.6f),
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = if (scannerState.isPowerOn) "PWR ON" else "STANDBY",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = if (scannerState.isPowerOn) BodegaGreen else ChalkWhite.copy(alpha = 0.7f),
                                )
                            }
                        }

                        IconButton(
                            onClick = { showScannerOptionsDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("scanner_options_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Scanner Options",
                                tint = scannerDrawerAccent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        } else null,
        footerContent = if (isEditAptMode) {
            { DrawerSideSwapButton(currentLeft = utilitySideLeft, onSwap = onSwapUtilitySide) }
        } else null,
    ) {
        PoliceScannerOverlay(
            state = session.scannerState,
            coins = save.coins,
            visualTier = scannerVisualTier,
            tierProgressLabel = "DAY ${save.dayCount} • KARMA ${save.karma}",
            onToggleOrAcquire = {
                val next = viewModel.acquireOrToggleScanner()
                if (next == true) sfxManager.play(SoundEffect.SCANNER_POWER_ON)
                else if (next == false) sfxManager.play(SoundEffect.SCANNER_POWER_OFF)
            },
            onCycleChannel = {
                viewModel.cycleScannerChannel()
                sfxManager.play(SoundEffect.SCANNER_TICK)
            },
            onToggleHold = {
                viewModel.toggleScannerHold()
                sfxManager.playButtonClick()
            },
            onCycleBank = {
                viewModel.cycleScannerBank()
                sfxManager.play(SoundEffect.SCANNER_QUINDAR)
            },
            onCycleArea = {
                viewModel.cycleScannerArea()
                sfxManager.play(SoundEffect.SCANNER_QUINDAR)
            },
            onSelectChannelPreset = { idx ->
                viewModel.selectScannerChannelIndex(idx)
                sfxManager.play(SoundEffect.SCANNER_TICK)
            },
            onReplayDispatch = {
                viewModel.replayScannerDispatch()
                sfxManager.play(SoundEffect.POLICE_RADIO)
            },
            backgroundLockScreenActive = settings.backgroundScannerEnabled,
            onBackgroundAudioToggle = { enabled ->
                onSettingsChanged(settings.copy(backgroundScannerEnabled = enabled))
            },
            hasNotificationPermission = hasNotificationPermission,
            colorTheme = scannerColorTheme,
            onColorThemeSelected = { chosen ->
                sfxManager.playButtonConfirm()
                onSettingsChanged(settings.copy(scannerColorThemeId = chosen.id))
            },
            neonGlowEnabled = settings.scannerNeonGlowEnabled,
            onNeonGlowToggle = { enabled ->
                sfxManager.playButtonClick()
                onSettingsChanged(settings.copy(scannerNeonGlowEnabled = enabled))
            },
            externalShowOptionsDialog = showScannerOptionsDialog,
            onExternalOptionsDialogChange = { showScannerOptionsDialog = it },
            showInlineHeaderBar = false,
            proScannerUnlocked = save.proScannerUnlocked,
            ttsEnabled = scannerVoiceEnabled,
            onTtsEnabledToggle = onTtsEnabledChanged,
            onTtsSpeakingChanged = { speaking -> viewModel.setScannerTtsSpeaking(speaking) },
            activeMediaSource = activeMediaSource,
            onSwitchMediaSource = onSwitchMediaSource,
            boomboxOwned = boomboxOwned,
            boomboxPlaying = session.boomboxPlaying,
            boomboxStationTitle = activeBoomboxStation.callSign,
            boomboxFrequency = activeBoomboxStation.frequency,
            isAudioMuted = isAudioMuted,
            onToggleMute = { soundManager.toggleMute() },
            onPrevChannel = {
                viewModel.cycleScannerChannel(-1)
                sfxManager.play(SoundEffect.SCANNER_TICK)
            },
            onToggleMediaPlayPause = onMediaPlayPause,
            onNextMediaTrack = onMediaNext,
            onPrevMediaTrack = onMediaPrev,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun MainGameDialogsOverlay(
    context: Context,
    gameRootView: android.view.View,
    scope: kotlinx.coroutines.CoroutineScope,
    currentUserId: String,
    currentUserEmail: String,
    save: KrappySave,
    session: KrappySessionState,
    syncStatus: CloudSyncStatus,
    catalog: List<ShopItem>,
    settings: GameSettings,
    discordPayload: com.example.social.DiscordPresencePayload,
    discordActivityPrefs: com.example.social.DiscordActivityPrefs,
    shareRecorder: GameplayReplayRecorder,
    liveStreamer: LiveGameplayStreamer,
    capturedShareBitmap: Bitmap?,
    showClipShareDialog: Boolean,
    openShareLiveTab: Boolean,
    openShareVideoTab: Boolean,
    shareArcadeTitle: String?,
    shareArcadeSummary: String?,
    showDiscordDialog: Boolean,
    showOptionsDialog: Boolean,
    showPawnShopDialog: Boolean,
    showGraffitiDialog: Boolean,
    showJunkCrewDialog: Boolean,
    hasNotificationPermission: Boolean,
    viewModel: KrappyViewModel,
    sfxManager: SoundEffectManager,
    sprayCanHaptics: SprayCanHaptics,
    onSettingsChanged: (GameSettings) -> Unit,
    onDiscordActivityPrefsChanged: (com.example.social.DiscordActivityPrefs) -> Unit,
    onCapturedShareBitmapUpdated: (Bitmap?) -> Unit,
    onDismissClipShare: () -> Unit,
    onOpenShareFromDiscord: () -> Unit,
    onDismissDiscord: () -> Unit,
    onDismissOptions: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onNavigateFromOptions: (GameTab) -> Unit,
    onOpenDiscordFromOptions: () -> Unit,
    onDismissPawnShop: () -> Unit,
    onDismissGraffiti: () -> Unit,
    onDismissJunkCrew: () -> Unit,
    onOpenRagdollArenaFromCrew: () -> Unit,
) {
    if (showClipShareDialog) {
        GameplayClipShareDialog(
            payload = discordPayload,
            save = save,
            recorder = shareRecorder,
            liveStreamer = liveStreamer,
            initialGameBitmap = capturedShareBitmap,
            discordWebhookUrl = discordActivityPrefs.webhookUrl.ifBlank { settings.discordWebhookUrl },
            onDiscordWebhookUpdated = { newUrl ->
                val updatedPrefs = discordActivityPrefs.copy(
                    webhookUrl = newUrl,
                    isConnected = discordActivityPrefs.isConnected ||
                        DiscordPresenceManager.isValidDiscordWebhook(newUrl),
                )
                onDiscordActivityPrefsChanged(updatedPrefs)
                onSettingsChanged(settings.copy(discordWebhookUrl = newUrl))
                DiscordPresenceManager.saveActivityPrefs(context, updatedPrefs)
            },
            openLiveTabInitially = openShareLiveTab,
            preferVideoTabInitially = openShareVideoTab,
            arcadeGameTitle = shareArcadeTitle,
            arcadeHighlightSummary = shareArcadeSummary,
            onDismiss = onDismissClipShare,
        )
    }

    if (showDiscordDialog) {
        DiscordPresenceDialog(
            payload = discordPayload,
            activityPrefs = discordActivityPrefs,
            onActivityPrefsChanged = { updatedPrefs ->
                sfxManager.playButtonClick()
                onDiscordActivityPrefsChanged(updatedPrefs)
                onSettingsChanged(
                    settings.copy(
                        discordWebhookUrl = updatedPrefs.webhookUrl,
                        discordAutoSync = updatedPrefs.autoSync,
                    ),
                )
                DiscordPresenceManager.saveActivityPrefs(context, updatedPrefs)
            },
            onShareScreenOrVideo = {
                scope.launch {
                    onCapturedShareBitmapUpdated(shareRecorder.captureCrispGameBitmap(gameRootView))
                    onOpenShareFromDiscord()
                }
            },
            onDismiss = onDismissDiscord,
        )
    }

    if (showOptionsDialog) {
        OptionsMenuDialog(
            settings = settings,
            onSettingsChanged = onSettingsChanged,
            onDismiss = onDismissOptions,
            isAdminUser = com.example.auth.AdminAccess.isAdminEmail(currentUserEmail) ||
                currentUserEmail.contains("admin", ignoreCase = true) ||
                currentUserId.startsWith("admin", ignoreCase = true),
            hasNotificationPermission = hasNotificationPermission,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onOpenAdminPanel = { onNavigateFromOptions(GameTab.ADMIN) },
            onOpenDiscordPresence = onOpenDiscordFromOptions,
            onOpenAchievements = { onNavigateFromOptions(GameTab.ACHIEVEMENTS) },
            syncStatus = syncStatus,
            onOpenSyncStatus = { onNavigateFromOptions(GameTab.CLOUD_SYNC) },
            onTriggerMoralDilemma = { viewModel.triggerMoralDilemmaManually() },
        )
    }

    if (showPawnShopDialog) {
        PawnShopOverlayDialog(
            save = save,
            catalog = catalog,
            onPurchaseItem = { item ->
                viewModel.purchasePawnItem(item)
                sfxManager.play(SoundEffect.SHOP_BUY)
            },
            onDismiss = onDismissPawnShop,
            onPurchaseCatalogItem = { item ->
                viewModel.purchaseOrUseItem(item)
                sfxManager.play(SoundEffect.SHOP_BUY)
            },
            onEquipItem = { item ->
                viewModel.equipItem(item)
                sfxManager.play(SoundEffect.EQUIP_ITEM)
            },
            onPurchaseUpgrade = { id ->
                viewModel.purchaseStoreUpgrade(id)
                sfxManager.play(SoundEffect.SHOP_BUY)
            },
            onPurchaseTheme = { id ->
                viewModel.purchaseApartmentTheme(id)
                sfxManager.play(SoundEffect.SHOP_BUY)
            },
        )
    }

    if (showGraffitiDialog) {
        GraffitiCustomizationDialog(
            save = save,
            onDismiss = onDismissGraffiti,
            onSprayTag = { tag ->
                sfxManager.playSprayCanClack()
                sfxManager.playSprayHiss()
                sprayCanHaptics.triggerCanClackPulse()
                sprayCanHaptics.triggerNozzlePulse()
                viewModel.sprayGraffitiTag(tag)
                onDismissGraffiti()
            },
            onBuySticker = { stickerId ->
                if (viewModel.buyGraffitiSticker(stickerId)) {
                    sfxManager.play(SoundEffect.SHOP_BUY)
                } else {
                    sfxManager.playButtonError()
                }
            },
            onApplySticker = { stickerId ->
                if (viewModel.applyGraffitiSticker(stickerId)) {
                    sfxManager.playSprayCanClack()
                    sfxManager.playSprayHiss()
                    sprayCanHaptics.triggerCanClackPulse()
                }
            },
        )
    }

    if (showJunkCrewDialog) {
        JunkCrewOverlayDialog(
            save = save,
            recentFinds = session.recentJunkFinds,
            onCollectStash = {
                val earned = viewModel.collectIdleJunkCash()
                if (earned > 0L) {
                    sfxManager.play(SoundEffect.COIN_CATCH)
                } else {
                    sfxManager.playButtonClick()
                }
            },
            onHireBum = {
                if (viewModel.hireUrbanBum()) {
                    sfxManager.play(SoundEffect.SHOP_BUY)
                } else {
                    sfxManager.playButtonError()
                }
            },
            onAdoptRaccoon = {
                if (viewModel.adoptStrayRaccoon()) {
                    sfxManager.play(SoundEffect.SHOP_BUY)
                } else {
                    sfxManager.playButtonError()
                }
            },
            onUpgradeCart = {
                if (viewModel.upgradeJunkCart()) {
                    sfxManager.play(SoundEffect.REPAIR_FIX)
                } else {
                    sfxManager.playButtonError()
                }
            },
            onOpenRagdollArena = onOpenRagdollArenaFromCrew,
            onDismiss = onDismissJunkCrew,
        )
    }
}

@Composable
private fun MainGameTopHud(
    save: KrappySave,
    session: KrappySessionState,
    syncStatus: CloudSyncStatus,
    onOpenArcadeDrawer: () -> Unit,
    onToggleEditApt: () -> Unit,
    isEditAptMode: Boolean,
    onOpenShare: () -> Unit,
    onOpenDiscord: () -> Unit,
    discordConnected: Boolean,
    onOpenOptions: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSyncStatus: () -> Unit,
    onCycleWeather: () -> Unit,
    onCycleTimeOfDay: () -> Unit,
    onOpenJunkCrew: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allItemsLocked = save.ownedFurnitureIds.isNotEmpty() &&
        save.lockedFurnitureIds.size >= save.ownedFurnitureIds.size

    Surface(
        color = AsphaltBlack,
        border = BorderStroke(1.dp, BorderPixel),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Row 1: Top Navigation & Action Header (Unblocked Options & Lock on Top Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left: Pull-out Arcade Drawer Button + Day / Cash / Karma
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = onOpenArcadeDrawer,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_arcade_drawer_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = "Arcade Games Menu",
                            tint = StreetAmber,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "D${save.dayCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ChalkWhite,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Text(
                                text = "•",
                                color = AshGrey,
                                fontSize = 10.sp,
                            )
                            Text(
                                text = "$${save.coins}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = BodegaGreen,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "${save.karma}★ KARMA",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = StreetAmber,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Right: Share, Discord, Lock (Apt Edit), Options (Settings) — Unblocked on Top Right
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    // Share Button (Opens Broadcast Sheet)
                    IconButton(
                        onClick = onOpenShare,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_top_share"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Game Clip & Stats",
                            tint = BodegaGreen,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    // Discord Activity Connection Button
                    IconButton(
                        onClick = onOpenDiscord,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_top_discord"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radio,
                            contentDescription = if (discordConnected) {
                                "Discord Activity Connected"
                            } else {
                                "Connect Discord Activity"
                            },
                            tint = if (discordConnected) Color(0xFF23A55A) else Color(0xFF5865F2),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    // Lock / Edit Apartment Items Button (Top Right)
                    IconButton(
                        onClick = onToggleEditApt,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_toggle_edit_apt"),
                    ) {
                        Icon(
                            imageVector = if (isEditAptMode || allItemsLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = "Lock & Edit Apartment Items",
                            tint = if (isEditAptMode) StreetAmber else if (allItemsLocked) RainCyan else ChalkWhite,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    // Options Menu Button (Top Right)
                    IconButton(
                        onClick = onOpenOptions,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_top_options"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Game Options & Settings",
                            tint = ChalkWhite,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }

            // Row 2: Weather Pill & Apt Lock Status Strip (Separated from Top-Right Buttons!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WeatherPill(
                    weather = WeatherType.fromRaw(save.weather),
                    secondsRemaining = session.weatherSecondsRemaining,
                    onClick = onCycleWeather,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("weather_pill"),
                )

                DayNightPill(
                    progress = session.dayCycleProgress,
                    weather = WeatherType.fromRaw(save.weather),
                    onClick = onCycleTimeOfDay,
                    modifier = Modifier.testTag("day_night_pill"),
                )

                Surface(
                    color = if (isEditAptMode) StreetAmber.copy(alpha = 0.2f) else ConcreteSurface,
                    shape = RoundedCornerShape(3.dp),
                    border = BorderStroke(1.dp, if (isEditAptMode) StreetAmber else BorderPixel),
                    modifier = Modifier.clickable(onClick = onToggleEditApt),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = if (allItemsLocked || isEditAptMode) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = null,
                            tint = if (isEditAptMode || allItemsLocked) StreetAmber else AshGrey,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = "${save.lockedFurnitureIds.size}/${save.ownedFurnitureIds.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = if (isEditAptMode) StreetAmber else ChalkWhite,
                            maxLines = 1,
                        )
                    }
                }

                val unlockedCount = AchievementEngine.countUnlocked(save)
                val readyCount = AchievementEngine.countUnclaimedRewards(save)
                val totalBadges = AchievementEngine.BADGES.size
                Surface(
                    color = if (readyCount > 0) BodegaGreen.copy(alpha = 0.2f) else ConcreteSurface,
                    shape = RoundedCornerShape(3.dp),
                    border = BorderStroke(1.dp, if (readyCount > 0) BodegaGreen else StreetAmber),
                    modifier = Modifier
                        .clickable(onClick = onOpenAchievements)
                        .testTag("btn_top_achievements"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Achievements and Badges",
                            tint = if (readyCount > 0) BodegaGreen else StreetAmber,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = if (readyCount > 0) "$unlockedCount/$totalBadges!" else "$unlockedCount/$totalBadges",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = if (readyCount > 0) BodegaGreen else ChalkWhite,
                            maxLines = 1,
                        )
                    }
                }

                val syncTint = when (syncStatus.phase) {
                    SyncPhase.SYNCED -> BodegaGreen
                    SyncPhase.ERROR -> NeonRed
                    SyncPhase.QUEUED_LOCAL -> StreetAmber
                    else -> RainCyan
                }
                val syncPillIcon = when (syncStatus.phase) {
                    SyncPhase.SYNCED -> Icons.Default.CloudDone
                    SyncPhase.ERROR -> Icons.Default.CloudOff
                    else -> Icons.Default.CloudSync
                }
                val syncShortText = when (syncStatus.phase) {
                    SyncPhase.SYNCED -> "SYNC"
                    SyncPhase.SYNCING -> "..."
                    SyncPhase.QUEUED_LOCAL -> "QUEUE"
                    SyncPhase.ERROR -> "ERR"
                    SyncPhase.INITIALIZING -> "INIT"
                }
                Surface(
                    color = syncTint.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(3.dp),
                    border = BorderStroke(1.dp, syncTint),
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 28.dp)
                        .clickable(onClick = onOpenSyncStatus)
                        .testTag("btn_top_sync_status"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = syncPillIcon,
                            contentDescription = "Cloud Sync Status",
                            tint = syncTint,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = syncShortText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = syncTint,
                            maxLines = 1,
                        )
                    }
                }

                // Passive Idle Junk Crew Pill (Urban Bums + Stray Raccoons)
                val crewHasCash = save.pendingJunkCash > 0L
                Surface(
                    color = if (crewHasCash) BodegaGreen.copy(alpha = 0.2f) else ConcreteSurface,
                    shape = RoundedCornerShape(3.dp),
                    border = BorderStroke(1.dp, if (crewHasCash) BodegaGreen else StreetAmber),
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 28.dp)
                        .clickable(onClick = onOpenJunkCrew)
                        .testTag("btn_top_junk_crew"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = "Idle Junk Crew",
                            tint = if (crewHasCash) BodegaGreen else StreetAmber,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = if (crewHasCash) "+$${save.pendingJunkCash}" else "CREW",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold),
                            color = if (crewHasCash) BodegaGreen else ChalkWhite,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Row 3: Compact Health / Hunger / Hygiene / Mood status pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                StatusMiniChip("HP", save.energy.toInt(), if (save.energy < 30) CrimsonGlow else BodegaGreen, Modifier.weight(1f))
                StatusMiniChip("FOOD", save.hunger.toInt(), if (save.hunger < 30) CrimsonGlow else StreetAmber, Modifier.weight(1f))
                StatusMiniChip("HYG", save.hygiene.toInt(), RainCyan, Modifier.weight(1f))
                StatusMiniChip("MOOD", save.happiness.toInt(), StreetAmber, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatusMiniChip(
    label: String,
    value: Int,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(ConcreteSurface, RoundedCornerShape(3.dp))
            .border(1.dp, BorderPixel, RoundedCornerShape(3.dp))
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "$label ${value.coerceIn(0, 100)}%",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1,
        )
    }
}

@Composable
private fun MainGameBottomNav(
    currentTab: GameTab,
    onSelectTab: (GameTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 5 primary destinations with Main APT anchored strictly in the center slot (index 2)
    val primaryTabs = listOf(
        GameTab.MAP,
        GameTab.MISSIONS,
        GameTab.APARTMENT,
        GameTab.SHOP,
        GameTab.WARDROBE,
    )

    NavigationBar(
        containerColor = AsphaltBlack,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets.navigationBars,
        modifier = modifier
            .border(1.dp, BorderPixel)
            .testTag("main_game_bottom_nav"),
    ) {
        primaryTabs.forEach { tab ->
            val selected = currentTab == tab
            val isCenterApt = tab == GameTab.APARTMENT
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    if (isCenterApt) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) StreetAmber else Color(0xFF1F2530),
                                )
                                .border(
                                    1.5.dp,
                                    if (selected) ChalkWhite else StreetAmber.copy(alpha = 0.65f),
                                    RoundedCornerShape(10.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = "Main Apartment",
                                tint = if (selected) AsphaltBlack else StreetAmber,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (isCenterApt) 10.sp else 9.5.sp,
                            fontWeight = if (isCenterApt || selected) FontWeight.ExtraBold else FontWeight.Bold,
                        ),
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = AsphaltBlack,
                    selectedTextColor = StreetAmber,
                    indicatorColor = if (isCenterApt) Color.Transparent else StreetAmber,
                    unselectedIconColor = AshGrey,
                    unselectedTextColor = if (isCenterApt) StreetAmber.copy(alpha = 0.85f) else DimSlate,
                ),
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
            )
        }
    }
}

private val DrawerSlideSpringSpec = spring<IntOffset>(
    dampingRatio = 0.722f,
    stiffness = 300f,
)

private val DrawerDragSpringSpec = spring<Float>(
    dampingRatio = 0.722f,
    stiffness = 300f,
)

@Composable
private fun FlickableSideDrawer(
    visible: Boolean,
    isLeft: Boolean,
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    bottomClearance: androidx.compose.ui.unit.Dp,
    drawerTag: String,
    flickHandleTag: String,
    closeTag: String,
    onDismiss: () -> Unit,
    neonGlowColors: List<Color>? = null,
    headerBarBottomContent: (@Composable () -> Unit)? = null,
    footerContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    var dragOffset by remember(visible, isLeft) { mutableFloatStateOf(0f) }
    val animatedDragOffset by animateFloatAsState(
        targetValue = dragOffset,
        animationSpec = DrawerDragSpringSpec,
        label = "drawerSpringOffset",
    )

    val hasNeonGlow = !neonGlowColors.isNullOrEmpty()
    val glowOrbitDeg = if (visible && hasNeonGlow) {
        val infiniteTransition = rememberInfiniteTransition(label = "drawer_neon_glow_orbit")
        val deg by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "drawer_neon_glow_angle",
        )
        deg
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 6.dp, bottom = bottomClearance),
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(
                animationSpec = DrawerSlideSpringSpec,
                initialOffsetX = { if (isLeft) -it else it },
            ) + fadeIn(),
            exit = slideOutHorizontally(
                animationSpec = DrawerSlideSpringSpec,
                targetOffsetX = { if (isLeft) -it else it },
            ) + fadeOut(),
            modifier = Modifier.align(if (isLeft) Alignment.CenterStart else Alignment.CenterEnd),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxHeight()
                    .offset { IntOffset(x = animatedDragOffset.roundToInt(), y = 0) }
                    .pointerInput(isLeft) {
                        val velocityTracker = VelocityTracker()
                        detectHorizontalDragGestures(
                            onDragStart = {
                                velocityTracker.resetTracking()
                            },
                            onDragEnd = {
                                val velX = velocityTracker.calculateVelocity().x
                                val shouldClose = if (isLeft) {
                                    dragOffset < -45f || velX < -420f
                                } else {
                                    dragOffset > 45f || velX > 420f
                                }
                                if (shouldClose) {
                                    onDismiss()
                                }
                                dragOffset = 0f
                            },
                            onDragCancel = {
                                dragOffset = 0f
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                dragOffset = if (isLeft) {
                                    (dragOffset + dragAmount).coerceAtMost(18f)
                                } else {
                                    (dragOffset + dragAmount).coerceAtLeast(-18f)
                                }
                            },
                        )
                    },
            ) {
                if (!isLeft) {
                    DrawerFlickHandle(
                        isLeftDrawer = false,
                        accentColor = accentColor,
                        onClick = onDismiss,
                        testTag = flickHandleTag,
                    )
                }

                val panelShape = if (isLeft) {
                    RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
                } else {
                    RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)
                }

                val glowIntColors = remember(neonGlowColors) {
                    if (neonGlowColors.isNullOrEmpty()) {
                        IntArray(0)
                    } else {
                        (neonGlowColors + neonGlowColors.first()).map { it.toArgb() }.toIntArray()
                    }
                }
                val glowSweepBrush = if (hasNeonGlow && glowIntColors.size >= 2) {
                    remember(glowIntColors, glowOrbitDeg) {
                        object : ShaderBrush() {
                            override fun createShader(size: Size): Shader {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val shader = android.graphics.SweepGradient(cx, cy, glowIntColors, null)
                                val matrix = android.graphics.Matrix().apply {
                                    postRotate(glowOrbitDeg, cx, cy)
                                }
                                shader.setLocalMatrix(matrix)
                                return shader
                            }
                        }
                    }
                } else {
                    null
                }

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = 316.dp)
                        .fillMaxWidth(0.86f)
                        .then(
                            if (glowSweepBrush != null) {
                                Modifier.drawWithContent {
                                    drawContent()
                                    val outline = panelShape.createOutline(size, layoutDirection, this)
                                    // Outer bloom + mid aura + crisp circling neon perimeter strictly around this drawer window
                                    drawOutline(
                                        outline = outline,
                                        brush = glowSweepBrush,
                                        alpha = 0.24f,
                                        style = Stroke(width = 8.dp.toPx()),
                                    )
                                    drawOutline(
                                        outline = outline,
                                        brush = glowSweepBrush,
                                        alpha = 0.52f,
                                        style = Stroke(width = 4.5.dp.toPx()),
                                    )
                                    drawOutline(
                                        outline = outline,
                                        brush = glowSweepBrush,
                                        alpha = 1.0f,
                                        style = Stroke(width = 2.dp.toPx()),
                                    )
                                }
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    Surface(
                        shape = panelShape,
                        color = AsphaltBlack.copy(alpha = 0.98f),
                        border = BorderStroke(
                            width = if (glowSweepBrush != null) 1.dp else 2.dp,
                            color = if (glowSweepBrush != null) accentColor.copy(alpha = 0.3f) else accentColor,
                        ),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {}
                            .testTag(drawerTag),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(accentColor.copy(alpha = 0.16f))
                                            .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = title,
                                            tint = accentColor,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = ChalkWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = accentColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag(closeTag),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close $title",
                                        tint = ChalkWhite,
                                    )
                                }
                            }

                            if (headerBarBottomContent != null) {
                                headerBarBottomContent()
                            }

                            HorizontalDivider(color = BorderPixel, thickness = 1.dp)

                            Box(modifier = Modifier.weight(1f)) {
                                content()
                            }

                            if (footerContent != null) {
                                footerContent()
                            }
                        }
                    }
                }

                if (isLeft) {
                    DrawerFlickHandle(
                        isLeftDrawer = true,
                        accentColor = accentColor,
                        onClick = onDismiss,
                        testTag = flickHandleTag,
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerFlickHandle(
    isLeftDrawer: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    val handleShape = if (isLeftDrawer) {
        RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
    } else {
        RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp)
    }
    Surface(
        shape = handleShape,
        color = AsphaltBlack.copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, accentColor),
        modifier = Modifier
            .sizeIn(minWidth = 28.dp, minHeight = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 14.dp)
            .testTag(testTag),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = if (isLeftDrawer) {
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft
                } else {
                    Icons.AutoMirrored.Filled.KeyboardArrowRight
                },
                contentDescription = "Flick to close",
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
            Icon(
                imageVector = Icons.Default.DragIndicator,
                contentDescription = null,
                tint = DimSlate,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

@Composable
private fun DrawerSideSwapButton(
    currentLeft: Boolean,
    onSwap: () -> Unit,
) {
    Button(
        onClick = onSwap,
        colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("toggle_utility_side"),
    ) {
        Text(
            text = "MOVE SIDE TO ${if (currentLeft) "RIGHT" else "LEFT"}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
        )
    }
}

@Composable
private fun ArcadeDrawerCard(
    mode: ArcadeGameMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ConcreteSurface,
        border = BorderStroke(1.5.dp, mode.accentColor.copy(alpha = 0.85f)),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .testTag(mode.testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(AsphaltBlack)
                    .border(1.dp, mode.accentColor, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = mode.icon,
                    contentDescription = mode.title,
                    tint = mode.accentColor,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mode.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = ChalkWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when (mode) {
                        ArcadeGameMode.HUSTLE -> "Catch coins & dodge shoes on 6th St"
                        ArcadeGameMode.SCAVENGER -> "Salvage tool piles & rare junk"
                        ArcadeGameMode.HOT_DOG -> "Catch hot dogs & pair fresh buns"
                        ArcadeGameMode.SCRAP -> "Dual-bin recycle & trash sorting"
                        ArcadeGameMode.FREESTYLE -> "Catch fire bars on mic stand"
                        ArcadeGameMode.RAGDOLL_SANDBOX -> "Tap, drag, or shake for 3D physics chaos & cash"
                        ArcadeGameMode.TERRLET_WARZ -> "Classic 🚽🪠🧻💩🔧 slot machine • 💩💩💩 Jackpot"
                        ArcadeGameMode.DICE -> "San Julian back-alley dice toss"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = AshGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Play ${mode.title}",
                tint = mode.accentColor,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ApartmentGameplayActionDock(
    isSleeping: Boolean,
    isSitting: Boolean,
    isTagging: Boolean,
    energy: Double,
    hygiene: Double,
    hunger: Double,
    streetCred: Long,
    vandalismRisk: Float,
    claimedWalls: Int = 0,
    totalWalls: Int = 5,
    fadingWalls: Int = 0,
    rivalWalls: Int = 0,
    onSleepToggle: () -> Unit,
    onWash: () -> Unit,
    onSitToggle: () -> Unit,
    onEat: () -> Unit,
    onTagToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AsphaltBlack.copy(alpha = 0.95f),
        border = BorderStroke(1.5.dp, Color(0xFF425166)),
        shadowElevation = 10.dp,
        modifier = modifier
            .padding(horizontal = 6.dp)
            .testTag("apartment_gameplay_dock"),
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1A202B), Color(0xFF0E1218)),
                    ),
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GameplayActionButton(
                label = if (isSleeping) "WAKE" else "SLEEP",
                stat = "${energy.toInt()}%",
                progress = (energy / 100.0).toFloat(),
                icon = Icons.Default.Bedtime,
                accentColor = RainCyan,
                isActive = isSleeping,
                onClick = onSleepToggle,
                testTag = "btn_quick_sleep",
            )

            GameplayActionButton(
                label = "WASH",
                stat = "${hygiene.toInt()}%",
                progress = (hygiene / 100.0).toFloat(),
                icon = Icons.Default.CleaningServices,
                accentColor = BodegaGreen,
                isActive = false,
                onClick = onWash,
                testTag = "btn_quick_wash",
            )

            GameplayActionButton(
                label = if (isSitting) "STAND" else "SIT",
                stat = "${energy.toInt()}%",
                progress = (energy / 100.0).toFloat(),
                icon = Icons.Default.Chair,
                accentColor = StreetAmber,
                isActive = isSitting,
                onClick = onSitToggle,
                testTag = "btn_quick_sit",
            )

            GameplayActionButton(
                label = "EAT",
                stat = "${hunger.toInt()}%",
                progress = (hunger / 100.0).toFloat(),
                icon = Icons.Default.Fastfood,
                accentColor = Color(0xFFFF9100),
                isActive = false,
                onClick = onEat,
                testTag = "btn_quick_feed",
            )

            val tagAccent = when {
                vandalismRisk >= 70f || rivalWalls > 0 -> NeonRed
                fadingWalls > 0 -> StreetAmber
                isTagging -> Color(0xFFE040FB)
                else -> Color(0xFFE040FB)
            }
            val tagStat = when {
                vandalismRisk >= 5f -> "${vandalismRisk.toInt()}%!"
                rivalWalls > 0 -> "${rivalWalls}RIV!"
                fadingWalls > 0 -> "FADE!"
                claimedWalls > 0 -> "$claimedWalls/$totalWalls"
                else -> "${streetCred}C"
            }
            val tagProgress = when {
                vandalismRisk >= 5f -> vandalismRisk / 100f
                totalWalls > 0 && claimedWalls > 0 -> (claimedWalls.toFloat() / totalWalls).coerceIn(0.15f, 1f)
                else -> ((streetCred % 100L) / 100f).coerceAtLeast(0.15f)
            }
            GameplayActionButton(
                label = if (isTagging) "SPRAY" else "TAG",
                stat = tagStat,
                progress = tagProgress,
                icon = Icons.Default.FormatPaint,
                accentColor = tagAccent,
                isActive = isTagging,
                onClick = onTagToggle,
                testTag = "btn_quick_tag",
            )
        }
    }
}

@Composable
private fun GameplayActionButton(
    label: String,
    stat: String,
    progress: Float,
    icon: ImageVector,
    accentColor: Color,
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val bgBrush = if (isActive) {
        Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.34f), accentColor.copy(alpha = 0.16f)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF232B38), Color(0xFF161B24)))
    }
    val borderColor = if (isActive) accentColor else accentColor.copy(alpha = 0.45f)

    Box(
        modifier = modifier
            .widthIn(min = 56.dp)
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgBrush)
            .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 5.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isActive) accentColor else ChalkWhite,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = if (isActive) accentColor else ChalkWhite,
                    maxLines = 1,
                )
            }
            Text(
                text = stat,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 7.5.sp,
                    fontFamily = SilkscreenFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (isActive) ChalkWhite else accentColor,
                maxLines = 1,
            )
            // Compact tactical status micro-bar
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(AsphaltBlack),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                        .fillMaxHeight()
                        .background(accentColor),
                )
            }
        }
    }
}

@Composable
private fun UtilityEdgeTabButton(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    isLeft: Boolean,
    isBuildMode: Boolean,
    testTag: String,
    onClick: () -> Unit,
    onDragOrMove: () -> Unit,
    onSlideOpen: () -> Unit = onClick,
) {
    val shape = if (isLeft) {
        RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
    } else {
        RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)
    }

    val animatedScale by animateFloatAsState(
        targetValue = if (isBuildMode) 1.12f else 1f,
        animationSpec = DrawerDragSpringSpec,
        label = "utilitySpringScale",
    )

    var accumulatedDrag by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .scale(animatedScale)
            .clip(shape)
            .background(AsphaltBlack.copy(alpha = 0.96f))
            .border(1.5.dp, if (isBuildMode) StreetAmber else accentColor, shape)
            .pointerInput(isLeft, isBuildMode) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val triggered = if (isLeft) accumulatedDrag > 18f else accumulatedDrag < -18f
                        if (triggered) {
                            if (isBuildMode) onDragOrMove() else onSlideOpen()
                        }
                        accumulatedDrag = 0f
                    },
                    onDragCancel = { accumulatedDrag = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        accumulatedDrag += dragAmount
                    }
                )
            }
            .clickable {
                if (isBuildMode) {
                    onDragOrMove()
                } else {
                    onClick()
                }
            }
            .sizeIn(minWidth = 42.dp, minHeight = 48.dp)
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isBuildMode) StreetAmber else accentColor,
                modifier = Modifier.size(21.dp),
            )
            if (isBuildMode) {
                Box(
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .size(4.dp)
                        .background(StreetAmber, CircleShape),
                )
            }
        }
    }
}