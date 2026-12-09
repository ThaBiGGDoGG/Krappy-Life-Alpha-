package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.example.simulation.ScavengedItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.LocalSoundEffectManager
import com.example.model.KrappySave
import com.example.model.ShopItem
import com.example.simulation.DailyMissionEngine
import com.example.simulation.PoliceScannerState
import com.example.simulation.RagdollPhysics
import com.example.simulation.SurvivalEngine
import com.example.ui.components.PixelPanel
import com.example.ui.components.parseHexColor
import com.example.ui.ragdoll.RagdollEmotionSystem
import com.example.ui.ragdoll.drawKrappyRagdoll3D
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.NeonRed
import com.example.ui.theme.PixelNeonCyan
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SilkscreenFamily
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private enum class DropKind(val coinValue: Int, val scoreValue: Int) {
    CASH(5, 10),
    GOLD_STACK(10, 25),
    MONEY_BAG(20, 45),
    SHOE(0, -15),
}

private data class FallingDrop(
    val id: Int,
    var xNorm: Float,
    var yNorm: Float,
    val speedNorm: Float,
    val phaseOffset: Float,
    val spinSpeed: Float,
    val kind: DropKind,
)

private data class CatchPopup(
    val id: Int,
    val xNorm: Float,
    var yNorm: Float,
    val label: String,
    val color: Color,
    var lifeSec: Float = 0.75f,
)

enum class ArcadeGameMode(
    val title: String,
    val icon: ImageVector,
    val accentColor: Color,
    val testTag: String,
    val locationGameType: LocationGameType? = null,
    val isCasino: Boolean = false,
) {
    HUSTLE(
        title = "STREET HUSTLE",
        icon = Icons.Default.SportsEsports,
        accentColor = StreetAmber,
        testTag = "tab_hustle_mode",
        locationGameType = null,
        isCasino = false,
    ),
    SCAVENGER(
        title = "URBAN SCAVENGER",
        icon = Icons.Default.Explore,
        accentColor = BodegaGreen,
        testTag = "tab_scavenger_mode",
        locationGameType = null,
        isCasino = false,
    ),
    HOT_DOG(
        title = "HOT DOG CATCH",
        icon = Icons.Default.Fastfood,
        accentColor = StreetAmber,
        testTag = "tab_arcade_hot_dog",
        locationGameType = LocationGameType.HOT_DOG_CATCH,
        isCasino = false,
    ),
    SCRAP(
        title = "TRASH SORT",
        icon = Icons.Default.Build,
        accentColor = RainCyan,
        testTag = "tab_arcade_scrap",
        locationGameType = LocationGameType.SCRAP_SORTING,
        isCasino = false,
    ),
    FREESTYLE(
        title = "FREESTYLE BATTLE",
        icon = Icons.Default.Mic,
        accentColor = BodegaGreen,
        testTag = "tab_arcade_freestyle",
        locationGameType = LocationGameType.FREESTYLE_BATTLE,
        isCasino = false,
    ),
    RAGDOLL_SANDBOX(
        title = "3D RAGDOLL ARENA",
        icon = Icons.Default.SportsKabaddi,
        accentColor = PixelNeonCyan,
        testTag = "tab_ragdoll_sandbox",
        locationGameType = null,
        isCasino = false,
    ),
    TERRLET_WARZ(
        title = "TERRLET WARZ",
        icon = Icons.Default.Casino,
        accentColor = StreetAmber,
        testTag = "tab_arcade_terrlet_warz",
        locationGameType = null,
        isCasino = true,
    ),
    DICE(
        title = "BACK-ALLEY DICE",
        icon = Icons.Default.AttachMoney,
        accentColor = NeonRed,
        testTag = "tab_arcade_dice",
        locationGameType = LocationGameType.BACK_ALLEY_DICE,
        isCasino = true,
    ),
}

typealias MinigameTab = ArcadeGameMode

@Composable
fun MinigameScreen(
    save: KrappySave,
    onRoundComplete: (earnedCoins: Int, score: Int) -> Unit,
    onCoinCatch: () -> Unit = {},
    onBrickHit: () -> Unit = {},
    onUseScavengedItem: (ScavengedItem) -> Unit = {},
    onRecordScavengeHaul: (items: List<ScavengedItem>, coins: Int, locationTitle: String) -> Unit = { _, _, _ -> },
    onPlayRummageSfx: () -> Unit = {},
    onPlayJackpotSfx: () -> Unit = {},
    onPlayAlertSfx: () -> Unit = {},
    modifier: Modifier = Modifier,
    catalog: List<ShopItem> = emptyList(),
    scannerState: PoliceScannerState = PoliceScannerState(),
    onToggleOrAcquireScanner: () -> Unit = {},
    onCycleScannerChannel: () -> Unit = {},
    onToggleScannerCollapse: () -> Unit = {},
    onToggleScannerHold: () -> Unit = {},
    onCycleScannerBank: () -> Unit = {},
    onCycleScannerArea: () -> Unit = {},
    onConsumeLocationPlay: () -> Boolean = { true },
    onGrantBonusLocationPlay: () -> Unit = {},
    onRecordLocationGameResult: (title: String, coinsEarned: Int, score: Int, karmaDelta: Long, performedWell: Boolean) -> Unit = { _, _, _, _, _ -> },
    onOpenStorefront: () -> Unit = {},
    onRecycleSortSfx: () -> Unit = onCoinCatch,
    onTrashSortSfx: () -> Unit = onCoinCatch,
    onWrongBinSfx: () -> Unit = onBrickHit,
    onBinSlideSfx: () -> Unit = {},
    onCrowdCheerSfx: () -> Unit = onCoinCatch,
    onCrowdBooSfx: () -> Unit = onBrickHit,
    onDiceRollSfx: () -> Unit = onCoinCatch,
    onArcadeModeChanged: (ArcadeGameMode) -> Unit = {},
    onArcadeRoundStart: (String) -> Unit = {},
    onShareArcadeNow: (gameTitle: String, summary: String, preferVideo: Boolean) -> Unit = { _, _, _ -> },
    onTerrletWarzSpin: (wagerCoins: Long, payoutCoins: Long, isJackpot: Boolean) -> Unit = { _, _, _ -> },
    onSandboxCashEarned: (coinsEarned: Long, chaosScore: Int, impactCount: Int) -> Unit = { _, _, _ -> },
    onOpenJunkCrew: () -> Unit = {},
    initialArcadeMode: ArcadeGameMode = ArcadeGameMode.HUSTLE,
) {
    var activeArcadeMode by remember(initialArcadeMode) { mutableStateOf(initialArcadeMode) }
    var showingCasinoArea by remember(initialArcadeMode) { mutableStateOf(initialArcadeMode.isCasino) }
    LaunchedEffect(activeArcadeMode) {
        showingCasinoArea = activeArcadeMode.isCasino
        onArcadeModeChanged(activeArcadeMode)
        onArcadeRoundStart(activeArcadeMode.title)
    }
    var isRunning by remember { mutableStateOf(false) }
    var roundFinished by remember { mutableStateOf(false) }
    var timeLeftSec by remember { mutableIntStateOf(25) }
    var playerXNorm by remember { mutableFloatStateOf(0.5f) }
    var earnedCoins by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(1) }
    var animTimeSec by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var canvasW by remember { mutableFloatStateOf(0f) }
    var canvasH by remember { mutableFloatStateOf(0f) }
    val drops = remember { mutableStateListOf<FallingDrop>() }
    val popups = remember { mutableStateListOf<CatchPopup>() }
    val ragdoll = remember { RagdollPhysics() }
    val emotionSystem = remember { RagdollEmotionSystem() }
    val itemMap = remember(catalog) { catalog.associateBy { it.id } }
    val textMeasurer = rememberTextMeasurer()

    val latestIsRunning by rememberUpdatedState(isRunning)
    val latestSave by rememberUpdatedState(save)

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var spawnAccum = 0f
        var secAccum = 0f
        var nextId = 1
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                lastNanos = nanos
                animTimeSec += dt
                frameTick = nanos

                emotionSystem.step(dt)
                if (canvasW > 0f && canvasH > 0f) {
                    val floorY = canvasH * 0.86f
                    ragdoll.initIfNeeded(canvasW * 0.5f, floorY)
                    ragdoll.stepHustleRunner(
                        targetX = playerXNorm * canvasW,
                        boundsW = canvasW,
                        boundsH = canvasH,
                        floorY = floorY,
                        isRunning = latestIsRunning,
                        dtSec = dt,
                    )
                }

                if (!latestIsRunning) {
                    spawnAccum = 0f
                    secAccum = 0f
                    return@withFrameNanos
                }

                secAccum += dt
                if (secAccum >= 1f) {
                    secAccum -= 1f
                    timeLeftSec -= 1
                    if (timeLeftSec <= 0) {
                        isRunning = false
                        roundFinished = true
                        onRoundComplete(earnedCoins, score)
                        return@withFrameNanos
                    }
                }

                spawnAccum += dt
                if (spawnAccum >= 0.48f) {
                    spawnAccum = 0f
                    val roll = Random.nextFloat()
                    val kind = when {
                        roll < 0.45f -> DropKind.CASH
                        roll < 0.62f -> DropKind.GOLD_STACK
                        roll < 0.72f -> DropKind.MONEY_BAG
                        else -> DropKind.SHOE
                    }
                    drops.add(
                        FallingDrop(
                            id = nextId++,
                            xNorm = Random.nextFloat().coerceIn(0.08f, 0.92f),
                            yNorm = -0.05f,
                            speedNorm = 0.35f + Random.nextFloat() * 0.26f,
                            phaseOffset = Random.nextFloat() * 6.28f,
                            spinSpeed = if (kind == DropKind.SHOE) (Random.nextFloat() - 0.5f) * 320f else 0f,
                            kind = kind,
                        )
                    )
                }

                val floorY = if (canvasH > 0f) canvasH * 0.86f else 500f
                val ragdollScale = (floorY / 530f).coerceIn(0.62f, 0.88f)
                val ragdollXNorm = if (canvasW > 0f && ragdoll.nodes.size == 15) {
                    (ragdoll.pelvisCenter().x / canvasW).coerceIn(0.05f, 0.95f)
                } else {
                    playerXNorm
                }
                val catchTopNorm = if (canvasH > 0f) {
                    ((floorY - 210f * ragdollScale) / canvasH).coerceIn(0.45f, 0.78f)
                } else {
                    0.66f
                }

                val iterator = drops.listIterator()
                while (iterator.hasNext()) {
                    val d = iterator.next()
                    d.yNorm += d.speedNorm * dt
                    if (d.kind == DropKind.CASH) {
                        d.xNorm = (d.xNorm + sin(animTimeSec * 4.5f + d.phaseOffset) * 0.14f * dt).coerceIn(0.06f, 0.94f)
                    }
                    val hitHorizTol = if (d.kind == DropKind.SHOE) 0.085f else 0.12f
                    val hitTopNorm = if (d.kind == DropKind.SHOE) catchTopNorm + 0.03f else catchTopNorm
                    if (d.yNorm in hitTopNorm..0.92f && abs(d.xNorm - ragdollXNorm) < hitHorizTol) {
                        when (d.kind) {
                            DropKind.SHOE -> {
                                combo = 1
                                score = (score + d.kind.scoreValue).coerceAtLeast(0)
                                popups.add(
                                    CatchPopup(
                                        id = nextId++,
                                        xNorm = ragdollXNorm,
                                        yNorm = (catchTopNorm - 0.05f).coerceAtLeast(0.35f),
                                        label = "${d.kind.scoreValue} PTS",
                                        color = NeonRed,
                                    )
                                )
                                if (canvasW > 0f && canvasH > 0f) {
                                    ragdoll.triggerHustleHit(d.xNorm * canvasW, d.yNorm * canvasH)
                                    emotionSystem.spawnThrowBurst(
                                        origin = Offset(ragdollXNorm * canvasW, hitTopNorm * canvasH),
                                        happiness = 15.0,
                                        energy = 30.0,
                                        highSpeed = true,
                                    )
                                }
                                onBrickHit()
                            }
                            else -> {
                                val gained = d.kind.coinValue
                                earnedCoins += gained
                                score += d.kind.scoreValue * combo
                                combo = (combo + 1).coerceAtMost(5)
                                popups.add(
                                    CatchPopup(
                                        id = nextId++,
                                        xNorm = d.xNorm,
                                        yNorm = (catchTopNorm - 0.03f).coerceAtLeast(0.4f),
                                        label = if (d.kind == DropKind.MONEY_BAG) "BAG +$$gained!" else "+$$gained",
                                        color = if (d.kind == DropKind.CASH) BodegaGreen else StreetAmber,
                                    )
                                )
                                ragdoll.triggerHustleCatch()
                                if (canvasW > 0f && canvasH > 0f) {
                                    emotionSystem.spawnPokeBurst(
                                        origin = Offset(d.xNorm * canvasW, d.yNorm * canvasH),
                                        happiness = latestSave.happiness.coerceAtLeast(80.0),
                                        energy = latestSave.energy.coerceAtLeast(80.0),
                                    )
                                }
                                onCoinCatch()
                            }
                        }
                        iterator.remove()
                    } else if (d.yNorm > 1.06f) {
                        iterator.remove()
                    }
                }

                val pIter = popups.listIterator()
                while (pIter.hasNext()) {
                    val p = pIter.next()
                    p.yNorm -= 0.18f * dt
                    p.lifeSec -= dt
                    if (p.lifeSec <= 0f) pIter.remove()
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Area Switcher: Arcade Games vs Casino Games
        val sfx = LocalSoundEffectManager.current
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                color = if (!showingCasinoArea) StreetAmber else SteelPanel,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, if (!showingCasinoArea) ChalkWhite else BorderPixel),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable {
                        sfx?.playTabSwitch()
                        showingCasinoArea = false
                        if (activeArcadeMode.isCasino) {
                            activeArcadeMode = ArcadeGameMode.HUSTLE
                        }
                    }
                    .testTag("area_tab_arcade_games"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = "Arcade Games Area",
                        tint = if (!showingCasinoArea) AsphaltBlack else StreetAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ARCADE GAMES",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (!showingCasinoArea) AsphaltBlack else ChalkWhite,
                    )
                }
            }
            Surface(
                color = if (showingCasinoArea) NeonRed else SteelPanel,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, if (showingCasinoArea) ChalkWhite else BorderPixel),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable {
                        sfx?.playTabSwitch()
                        showingCasinoArea = true
                        if (!activeArcadeMode.isCasino) {
                            activeArcadeMode = ArcadeGameMode.TERRLET_WARZ
                        }
                    }
                    .testTag("area_tab_casino_games"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Casino,
                        contentDescription = "Casino Games Area",
                        tint = if (showingCasinoArea) ChalkWhite else NeonRed,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "CASINO GAMES",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ChalkWhite,
                    )
                }
            }
        }

        // Mode Selector: Filtered by Arcade Games vs Casino Games
        val visibleModes = remember(showingCasinoArea) {
            ArcadeGameMode.entries.filter { it.isCasino == showingCasinoArea }
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(visibleModes) { mode ->
                val selected = activeArcadeMode == mode
                Surface(
                    color = if (selected) mode.accentColor else SteelPanel,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (selected) ChalkWhite else BorderPixel),
                    modifier = Modifier
                        .height(38.dp)
                        .clickable {
                            if (activeArcadeMode != mode) {
                                sfx?.playTabSwitch()
                                activeArcadeMode = mode
                            } else {
                                sfx?.playButtonClick()
                            }
                        }
                        .testTag(mode.testTag),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = mode.icon,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (selected) AsphaltBlack else mode.accentColor,
                        )
                        Text(
                            text = mode.title,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            ),
                            color = if (selected) AsphaltBlack else ChalkWhite,
                        )
                    }
                }
            }
        }

        when {
            activeArcadeMode == ArcadeGameMode.TERRLET_WARZ -> {
                TerrletWarzScreen(
                    save = save,
                    onSpinSettled = onTerrletWarzSpin,
                    onTickSfx = onDiceRollSfx,
                    onWinSfx = onCoinCatch,
                    onJackpotSfx = {
                        onPlayJackpotSfx()
                        onCrowdCheerSfx()
                    },
                    onMissSfx = onBrickHit,
                    onShareWinNow = { summary ->
                        onShareArcadeNow("Terrlet Warz", summary, false)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            activeArcadeMode == ArcadeGameMode.RAGDOLL_SANDBOX -> {
                RagdollSandboxScreen(
                    save = save,
                    catalog = catalog,
                    onBankSandboxCash = onSandboxCashEarned,
                    onOpenJunkCrew = onOpenJunkCrew,
                    onImpactSfx = onBrickHit,
                    onCoinSfx = onCoinCatch,
                    modifier = Modifier.weight(1f),
                )
            }
            activeArcadeMode == ArcadeGameMode.SCAVENGER -> {
                ScavengerGameScreen(
                    save = save,
                    catalog = catalog,
                    onUseItem = onUseScavengedItem,
                    onFinishHaul = onRecordScavengeHaul,
                    onPlayRummageSfx = onPlayRummageSfx,
                    onPlayJackpotSfx = onPlayJackpotSfx,
                    onPlayAlertSfx = onPlayAlertSfx,
                    scannerState = scannerState,
                    onToggleOrAcquireScanner = onToggleOrAcquireScanner,
                    onCycleScannerChannel = onCycleScannerChannel,
                    onToggleScannerCollapse = onToggleScannerCollapse,
                    onToggleScannerHold = onToggleScannerHold,
                    onCycleScannerBank = onCycleScannerBank,
                    onCycleScannerArea = onCycleScannerArea,
                    onShareArcadeNow = onShareArcadeNow,
                    onArcadeRoundStart = { title -> onArcadeRoundStart(title) },
                    modifier = Modifier.weight(1f),
                )
            }
            activeArcadeMode.locationGameType != null -> {
                LocationMinigameScreen(
                    gameType = activeArcadeMode.locationGameType!!,
                    save = save,
                    catalog = catalog,
                    scannerState = scannerState,
                    onConsumePlay = onConsumeLocationPlay,
                    onGrantBonusPlay = onGrantBonusLocationPlay,
                    onOpenStorefront = onOpenStorefront,
                    onRoundComplete = onRecordLocationGameResult,
                    onCollectSfx = onCoinCatch,
                    onPenaltySfx = onBrickHit,
                    onRecycleSortSfx = onRecycleSortSfx,
                    onTrashSortSfx = onTrashSortSfx,
                    onWrongBinSfx = onWrongBinSfx,
                    onBinSlideSfx = onBinSlideSfx,
                    onCrowdCheerSfx = onCrowdCheerSfx,
                    onCrowdBooSfx = onCrowdBooSfx,
                    onDiceRollSfx = onDiceRollSfx,
                    onArcadeRoundStart = onArcadeRoundStart,
                    onShareArcadeNow = onShareArcadeNow,
                    onExit = { activeArcadeMode = ArcadeGameMode.HUSTLE },
                    modifier = Modifier.weight(1f),
                )
            }
            else -> {
                Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onPreviewKeyEvent { event ->
                        if (isRunning && event.type == KeyEventType.KeyDown) {
                            when (event.key.nativeKeyCode) {
                                android.view.KeyEvent.KEYCODE_DPAD_LEFT -> {
                                    playerXNorm = (playerXNorm - 0.12f).coerceIn(0.08f, 0.92f)
                                    true
                                }
                                android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                    playerXNorm = (playerXNorm + 0.12f).coerceIn(0.08f, 0.92f)
                                    true
                                }
                                else -> false
                            }
                        } else {
                            false
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Mini-game HUD
                PixelPanel(borderColor = BodegaGreen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "STREET HUSTLE MINI-GAME",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChalkWhite,
                    )
                    Text(
                        text = "HIGH: ${save.highScore}  •  TIME: ${timeLeftSec}s  •  ${combo}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = StreetAmber,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(Icons.Default.AttachMoney, contentDescription = null, tint = BodegaGreen)
                        Text(
                            text = "+$earnedCoins",
                            style = MaterialTheme.typography.headlineMedium,
                            color = BodegaGreen,
                        )
                    }
                    Button(
                        onClick = {
                            onShareArcadeNow(
                                "STREET HUSTLE",
                                "Score $score • +$$earnedCoins • ${combo}x Combo",
                                true,
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RainCyan,
                            contentColor = AsphaltBlack,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("btn_hustle_share_now"),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share Highlight Now", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SHARE NOW", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold))
                    }
                }
            }
        }

        // Playable Street Alley Canvas
        PixelPanel(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            borderColor = if (isRunning) RainCyan else BorderPixel,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("minigame_canvas")
                    .onSizeChanged { sz ->
                        canvasW = sz.width.toFloat()
                        canvasH = sz.height.toFloat()
                    }
                    .pointerInput(isRunning) {
                        if (!isRunning) return@pointerInput
                        detectTapGestures { offset ->
                            if (size.width > 0) {
                                playerXNorm = (offset.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                            }
                        }
                    }
                    .pointerInput(isRunning) {
                        if (!isRunning) return@pointerInput
                        detectDragGestures(
                            onDragStart = { offset ->
                                if (size.width > 0) {
                                    playerXNorm = (offset.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                if (size.width > 0) {
                                    playerXNorm = (change.position.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                                }
                            },
                        )
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    @Suppress("UNUSED_VARIABLE")
                    val tick = frameTick
                    val w = size.width
                    val h = size.height
                    val floorY = h * 0.86f

                    // 1. Realistic Night Alley Sky, City Skyline & Glowing Streetlamp
                    drawHustleBackdrop(w, h, floorY, animTimeSec)

                    // 2. Falling Cash Bills, Gold Stacks & Flying Shoes
                    for (d in drops) {
                        val cx = d.xNorm * w
                        val cy = d.yNorm * h
                        when (d.kind) {
                            DropKind.CASH -> drawCashBill(cx, cy, animTimeSec, d.phaseOffset)
                            DropKind.GOLD_STACK -> {
                                if (scannerState.isPowerOn) {
                                    // Tactical high-value target reticle + top edge indicator
                                    val pulse = 0.6f + 0.4f * sin(animTimeSec * 8f)
                                    drawCircle(
                                        color = RainCyan.copy(alpha = 0.65f * pulse),
                                        radius = 30f,
                                        center = Offset(cx, cy),
                                        style = Stroke(width = 2.5f),
                                    )
                                    drawCircle(RainCyan.copy(alpha = 0.85f), 5f, Offset(cx, 10f))
                                }
                                drawGoldCashStack(cx, cy, animTimeSec, d.phaseOffset)
                            }
                            DropKind.MONEY_BAG -> {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(StreetAmber.copy(alpha = 0.38f), Color.Transparent),
                                        Offset(cx, cy),
                                        34f,
                                    ),
                                    radius = 34f,
                                    center = Offset(cx, cy),
                                )
                                drawFallingOpenMoneyBag(cx, cy, animTimeSec, d.phaseOffset)
                            }
                            DropKind.SHOE -> {
                                if (scannerState.isPowerOn) {
                                    // Early hazard radar blip at top edge & warning ring
                                    val pulse = 0.6f + 0.4f * sin(animTimeSec * 11f)
                                    drawCircle(
                                        color = NeonRed.copy(alpha = 0.7f * pulse),
                                        radius = 28f,
                                        center = Offset(cx, cy),
                                        style = Stroke(width = 2f),
                                    )
                                    drawCircle(NeonRed.copy(alpha = 0.9f), 5.5f, Offset(cx, 10f))
                                }
                                drawFlyingShoe(cx, cy, animTimeSec * d.spinSpeed + d.id * 35f)
                            }
                        }
                    }

                    // 3. Articulated 3D Physics Ragdoll Krappy wearing equipped wardrobe
                    if (ragdoll.nodes.size == 15) {
                        val ragdollScale = (floorY / 530f).coerceIn(0.62f, 0.88f)
                        val pivotX = ragdoll.pelvisCenter().x
                        val hat = itemMap[save.equippedHatId]
                        val shirt = itemMap[save.equippedShirtId]
                        val pants = itemMap[save.equippedPantsId]
                        val shoes = itemMap[save.equippedShoesId]
                        val accessory = itemMap[save.equippedAccessoryId]
                        scale(scaleX = ragdollScale, scaleY = ragdollScale, pivot = Offset(pivotX, floorY)) {
                            drawKrappyRagdoll3D(
                                ragdoll = ragdoll,
                                floorY = floorY,
                                hatColor = parseHexColor(hat?.primaryColorHex ?: "#1B1D24"),
                                hatAccent = parseHexColor(hat?.secondaryColorHex ?: "#B0B7C3"),
                                hatId = save.equippedHatId,
                                shirtColor = parseHexColor(shirt?.primaryColorHex ?: "#181A20"),
                                shirtAccent = parseHexColor(shirt?.secondaryColorHex ?: "#8C93A0"),
                                shirtId = save.equippedShirtId,
                                pantsColor = parseHexColor(pants?.primaryColorHex ?: "#1F2633"),
                                pantsAccent = parseHexColor(pants?.secondaryColorHex ?: "#3B4659"),
                                shoeColor = parseHexColor(shoes?.primaryColorHex ?: "#CFD4DC"),
                                shoeAccent = parseHexColor(shoes?.secondaryColorHex ?: "#4E545E"),
                                shoeId = save.equippedShoesId,
                                accessoryId = save.equippedAccessoryId,
                                accessoryColor = parseHexColor(accessory?.primaryColorHex ?: "#E6B422"),
                                save = save,
                                isSleeping = false,
                                isKnockedOut = false,
                                isFlailing = ragdoll.isHustleHitActive(),
                                hasOpenMoneyBag = true,
                                timeSec = animTimeSec,
                            )
                        }
                    }
                    emotionSystem.draw(this, textMeasurer)

                    // 4. Floating Catch & Dodge Popups
                    for (popup in popups) {
                        val alpha = (popup.lifeSec / 0.75f).coerceIn(0f, 1f)
                        val outline = textMeasurer.measure(
                            text = popup.label,
                            style = TextStyle(
                                color = Color.Black.copy(alpha = alpha),
                                fontSize = 14.sp,
                                fontFamily = SilkscreenFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        val measured = textMeasurer.measure(
                            text = popup.label,
                            style = TextStyle(
                                color = popup.color.copy(alpha = alpha),
                                fontSize = 14.sp,
                                fontFamily = SilkscreenFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        val drawPos = Offset((popup.xNorm * w) - measured.size.width * 0.5f, popup.yNorm * h)
                        drawText(textLayoutResult = outline, topLeft = drawPos + Offset(-1.5f, 0f))
                        drawText(textLayoutResult = outline, topLeft = drawPos + Offset(1.5f, 0f))
                        drawText(textLayoutResult = outline, topLeft = drawPos + Offset(0f, -1.5f))
                        drawText(textLayoutResult = outline, topLeft = drawPos + Offset(0f, 1.5f))
                        drawText(textLayoutResult = measured, topLeft = drawPos)
                    }
                }

                // Start / Round Summary Overlay
                if (!isRunning) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AsphaltBlack.copy(alpha = 0.68f))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = if (roundFinished) "HUSTLE COMPLETE!" else "CATCH CASH & DODGE SHOES!",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (roundFinished) BodegaGreen else StreetAmber,
                            )
                            Text(
                                text = if (roundFinished) {
                                    "Earned +$$earnedCoins Street Bucks • Score: $score"
                                } else {
                                    "Drag or tap to grab flying bills & gold stacks, duck airborne sneakers! Earn cash for gear & crib upgrades."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChalkWhite,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = {
                                        drops.clear()
                                        popups.clear()
                                        earnedCoins = 0
                                        score = 0
                                        combo = 1
                                        timeLeftSec = 25
                                        playerXNorm = 0.5f
                                        roundFinished = false
                                        isRunning = true
                                        onArcadeRoundStart("STREET HUSTLE")
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BodegaGreen,
                                        contentColor = AsphaltBlack,
                                    ),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("start_minigame_button"),
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Text(
                                        text = if (roundFinished) "PLAY AGAIN" else "START HUSTLE",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                }
                                if (roundFinished) {
                                    Button(
                                        onClick = {
                                            onShareArcadeNow(
                                                "STREET HUSTLE",
                                                "Earned +$$earnedCoins • Score: $score",
                                                true,
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = StreetAmber,
                                            contentColor = AsphaltBlack,
                                        ),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .height(50.dp)
                                            .testTag("btn_hustle_share_highlight"),
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "SHARE REEL",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

            }
        }
    }
}
}
}
}

private fun DrawScope.drawHustleBackdrop(w: Float, h: Float, floorY: Float, timeSec: Float) {
    // Deep urban twilight gradient sky
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF0A0E1C), Color(0xFF161E34), Color(0xFF23293D)),
            startY = 0f,
            endY = floorY,
        ),
        size = Size(w, floorY),
    )

    // Distant city buildings & lit apartment windows
    val bWidths = listOf(0.16f, 0.22f, 0.14f, 0.24f, 0.24f)
    val bHeights = listOf(0.48f, 0.68f, 0.42f, 0.62f, 0.54f)
    var bx = 0f
    bWidths.forEachIndexed { idx, wf ->
        val bw = w * wf
        val bh = floorY * bHeights[idx]
        val by = floorY - bh
        drawRect(Color(0xFF0D111C), Offset(bx, by), Size(bw - 3f, bh))
        for (wy in 0..4) {
            val ly = by + 14f + wy * 24f
            if (ly < floorY - 24f) {
                val litA = (idx + wy) % 2 == 0
                val litB = (idx * 2 + wy) % 3 == 0
                drawRect(
                    if (litA) Color(0xFFFFD54F).copy(alpha = 0.55f) else Color(0xFF1F273B),
                    Offset(bx + bw * 0.22f, ly),
                    Size(7f, 10f),
                )
                drawRect(
                    if (litB) Color(0xFF81D4FA).copy(alpha = 0.42f) else Color(0xFF1F273B),
                    Offset(bx + bw * 0.58f, ly),
                    Size(7f, 10f),
                )
            }
        }
        bx += bw
    }

    // Alley fire-escape rail silhouette at top
    drawLine(Color(0xFF1F2430), Offset(0f, 28f), Offset(w, 28f), strokeWidth = 4f)
    for (rx in 0..10) {
        val px = w * (rx / 10f)
        drawLine(Color(0xFF1F2430), Offset(px, 0f), Offset(px, 28f), strokeWidth = 3f)
    }

    // Warm streetlamp on right edge casting pool onto sidewalk
    val lampX = w * 0.86f
    val lampY = floorY * 0.34f
    drawRect(Color(0xFF282F3E), Offset(lampX, lampY), Size(6f, floorY - lampY))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFE082).copy(alpha = 0.34f), Color.Transparent),
            center = Offset(lampX + 3f, lampY),
            radius = 120f,
        ),
        radius = 120f,
        center = Offset(lampX + 3f, lampY),
    )
    drawCircle(Color(0xFFFFF59D), 7f, Offset(lampX + 3f, lampY))

    // Wet concrete sidewalk & curb
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF333949), Color(0xFF1E222C)), startY = floorY, endY = h),
        topLeft = Offset(0f, floorY),
        size = Size(w, h - floorY),
    )
    drawLine(Color(0xFF4D566D), Offset(0f, floorY), Offset(w, floorY), strokeWidth = 3f)
    // Lamp sheen on wet sidewalk
    val pulse = 0.9f + 0.1f * sin(timeSec * 3f)
    drawOval(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFD54F).copy(alpha = 0.22f * pulse), Color.Transparent),
            center = Offset(lampX, floorY + (h - floorY) * 0.45f),
            radius = 90f,
        ),
        topLeft = Offset(lampX - 80f, floorY + 2f),
        size = Size(160f, (h - floorY) * 0.85f),
    )
}

private fun DrawScope.drawCashBill(cx: Float, cy: Float, timeSec: Float, phase: Float) {
    val flutter = sin(timeSec * 6f + phase) * 18f
    rotate(degrees = flutter, pivot = Offset(cx, cy)) {
        // Drop shadow
        drawRoundRect(Color.Black.copy(alpha = 0.35f), Offset(cx - 21f, cy - 9f), Size(44f, 24f), CornerRadius(4f, 4f))
        // Crisp green dollar bill
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF66BB6A), Color(0xFF2E7D32))),
            topLeft = Offset(cx - 22f, cy - 12f),
            size = Size(44f, 24f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(Color(0xFF1B5E20), Offset(cx - 19f, cy - 9f), Size(38f, 18f), CornerRadius(2f, 2f), style = Stroke(1.8f))
        drawCircle(Color(0xFFA5D6A7), 6.5f, Offset(cx, cy))
        // "$" emblem bar inside seal
        drawLine(Color(0xFF1B5E20), Offset(cx, cy - 4f), Offset(cx, cy + 4f), strokeWidth = 2f)
        drawRoundRect(Color(0xFF0E2912), Offset(cx - 22f, cy - 12f), Size(44f, 24f), CornerRadius(4f, 4f), style = Stroke(2f))
    }
}

private fun DrawScope.drawGoldCashStack(cx: Float, cy: Float, timeSec: Float, phase: Float) {
    val tilt = sin(timeSec * 4.5f + phase) * 10f
    rotate(degrees = tilt, pivot = Offset(cx, cy)) {
        // Golden gleam aura
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFFD54F).copy(alpha = 0.35f), Color.Transparent), Offset(cx, cy), 32f),
            radius = 32f,
            center = Offset(cx, cy),
        )
        // Stacked cash bundle
        drawRoundRect(Color(0xFF2E7D32), Offset(cx - 20f, cy - 7f), Size(40f, 20f), CornerRadius(3f, 3f))
        drawRoundRect(Color(0xFF43A047), Offset(cx - 20f, cy - 12f), Size(40f, 18f), CornerRadius(3f, 3f))
        // Gold currency wrapper band
        drawRect(Color(0xFFFFC107), Offset(cx - 7f, cy - 12f), Size(14f, 25f))
        drawRoundRect(Color(0xFF1B3A1D), Offset(cx - 20f, cy - 12f), Size(40f, 25f), CornerRadius(3f, 3f), style = Stroke(2f))
    }
}

private fun DrawScope.drawFlyingShoe(cx: Float, cy: Float, angleDeg: Float) {
    rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
        // Subtle danger halo around incoming sneaker
        drawCircle(Color(0xFFFF1744).copy(alpha = 0.18f), 26f, Offset(cx, cy))

        // Sneaker upper (high-top street shoe)
        val upper = Path().apply {
            moveTo(cx - 20f, cy + 5f)
            lineTo(cx - 20f, cy - 12f)
            lineTo(cx - 4f, cy - 14f)
            lineTo(cx + 4f, cy - 3f)
            lineTo(cx + 22f, cy + 1f)
            lineTo(cx + 22f, cy + 8f)
            close()
        }
        drawPath(upper, Brush.verticalGradient(listOf(Color(0xFFE53935), Color(0xFFB71C1C))))
        drawPath(upper, Color(0xFF111319), style = Stroke(width = 2.2f))

        // White shoelaces + ankle collar
        drawLine(Color.White, Offset(cx - 2f, cy - 8f), Offset(cx + 5f, cy - 6f), strokeWidth = 2f)
        drawLine(Color.White, Offset(cx + 2f, cy - 4f), Offset(cx + 9f, cy - 2f), strokeWidth = 2f)

        // Chunky rubber midsole
        drawRoundRect(Color(0xFFF5F5F5), Offset(cx - 21f, cy + 5f), Size(44f, 8f), CornerRadius(3f, 3f))
        drawRoundRect(Color(0xFF111319), Offset(cx - 21f, cy + 5f), Size(44f, 8f), CornerRadius(3f, 3f), style = Stroke(2f))
    }
}

private fun DrawScope.drawFallingOpenMoneyBag(cx: Float, cy: Float, timeSec: Float, phase: Float) {
    val sway = sin(timeSec * 5f + phase) * 8f
    rotate(degrees = sway, pivot = Offset(cx, cy)) {
        val outline = Color(0xFF0A0C10)
        // Open burlap sack silhouette
        drawRoundRect(Color(0xFFD97706), Offset(cx - 16f, cy - 8f), Size(32f, 24f), CornerRadius(8f, 8f))
        drawRoundRect(outline, Offset(cx - 16f, cy - 8f), Size(32f, 24f), CornerRadius(8f, 8f), style = Stroke(2f))
        // Open mouth oval with bills & coins spilling out
        drawOval(Color(0xFFF59E0B), Offset(cx - 15f, cy - 14f), Size(30f, 10f))
        drawOval(Color(0xFF0F172A), Offset(cx - 12f, cy - 12f), Size(24f, 7f))
        drawRect(Color(0xFF4ADE80), Offset(cx - 8f, cy - 20f), Size(14f, 10f))
        drawRect(Color(0xFF166534), Offset(cx - 8f, cy - 20f), Size(14f, 10f), style = Stroke(1.5f))
        drawCircle(Color(0xFFFDE047), 4.5f, Offset(cx + 6f, cy - 13f))
        // "$" seal
        drawCircle(Color(0xFFFEF08A), 6f, Offset(cx, cy + 5f))
        drawLine(Color(0xFF166534), Offset(cx, cy + 1f), Offset(cx, cy + 9f), strokeWidth = 1.8f)
    }
}


