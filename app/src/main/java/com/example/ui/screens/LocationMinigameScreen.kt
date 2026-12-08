package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SilkscreenFamily
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class LocationGameType(
    val title: String,
    val locationLabel: String,
    val subtitle: String,
    val accentColor: Color,
) {
    HOT_DOG_CATCH(
        title = "HOT DOG CATCHING",
        locationLabel = "METRO RAIL STATION",
        subtitle = "Catch hot dogs & pair buns! Don't catch 2 buns in a row without a dog!",
        accentColor = StreetAmber,
    ),
    SCRAP_SORTING(
        title = "TRASH & RECYCLE SORT",
        locationLabel = "6TH ST SORTING YARD",
        subtitle = "Slide BOTH cans! Blue RECYCLE = cans/bottles/copper • Black TRASH = bags & scraps!",
        accentColor = RainCyan,
    ),
    FREESTYLE_BATTLE(
        title = "FREESTYLE BATTLE",
        locationLabel = "CLUB 240 LIVE STAGE",
        subtitle = "Catch Mics, Keyboards & Gold Chains on stage • AVOID HUGE TOMATOES!",
        accentColor = BodegaGreen,
    ),
    BACK_ALLEY_DICE(
        title = "BACK-ALLEY DICE",
        locationLabel = "SAN JULIAN ALLEY DICE",
        subtitle = "Catch single falling dice like money grab! Avoid giant loaded hazard dice!",
        accentColor = NeonRed,
    ),
}

private enum class LocDropKind {
    // Hot Dog Catch
    BUN, WIENER, CHILI_DOG, ROTTEN_FOOD,
    // Trash & Recycle Sorting
    ALUMINUM_CAN, PLASTIC_BOTTLE, COPPER_WIRE, TRASH_BAG, FOOD_SCRAPS, OLD_BOOT,
    // Freestyle Battle (Club Music Items & Giant Rotten Tomato Hazard)
    MUSIC_MIC, MUSIC_KEYBOARD, MUSIC_GOLD_CHAIN, MUSIC_VINYL, MUSIC_HEADPHONES, MUSIC_BEAT_PAD,
    HUGE_TOMATO,
    // Back Alley Dice (Money Grab style Single Dice & Large Hazard Die)
    SINGLE_DIE,
    HAZARD_DIE,
}

private data class LocFallingItem(
    val id: Int,
    var xNorm: Float,
    var yNorm: Float,
    val speedNorm: Float,
    val phase: Float,
    val kind: LocDropKind,
    val label: String = "",
    val dieValue: Int = 1,
)

private data class LocPopup(
    val id: Int,
    val xNorm: Float,
    var yNorm: Float,
    val text: String,
    val color: Color,
    var lifeSec: Float = 0.8f,
)

@Composable
fun LocationMinigameScreen(
    gameType: LocationGameType,
    save: KrappySave,
    scannerState: PoliceScannerState,
    onConsumePlay: () -> Boolean,
    onGrantBonusPlay: () -> Unit,
    onOpenStorefront: () -> Unit,
    onRoundComplete: (gameTitle: String, earnedCoins: Int, score: Int, karmaDelta: Long, performedWell: Boolean) -> Unit,
    onCollectSfx: () -> Unit,
    onPenaltySfx: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    onRecycleSortSfx: () -> Unit = onCollectSfx,
    onTrashSortSfx: () -> Unit = onCollectSfx,
    onWrongBinSfx: () -> Unit = onPenaltySfx,
    onBinSlideSfx: () -> Unit = {},
    onCrowdCheerSfx: () -> Unit = onCollectSfx,
    onCrowdBooSfx: () -> Unit = onPenaltySfx,
    onDiceRollSfx: () -> Unit = onCollectSfx,
    onArcadeRoundStart: (String) -> Unit = {},
    onShareArcadeNow: (gameTitle: String, summary: String, preferVideo: Boolean) -> Unit = { _, _, _ -> },
    catalog: List<ShopItem> = emptyList(),
) {
    BackHandler { onExit() }

    val dateKey = DailyMissionEngine.dateKeyFor(System.currentTimeMillis())
    val hasUnlimited = SurvivalEngine.hasUnlimitedPlays(save)
    val remainingPlays = SurvivalEngine.remainingFreeMinigamePlays(save, dateKey)
    val policeHeatActive = scannerState.heatLevel >= 3 || scannerState.patrolEtaSec != null || save.karma < 0L

    var isRunning by remember(gameType) { mutableStateOf(false) }
    var roundFinished by remember(gameType) { mutableStateOf(false) }
    var showPaywallGate by remember(gameType) { mutableStateOf(false) }
    var promoSecondsLeft by remember { mutableIntStateOf(0) }

    var timeLeftSec by remember(gameType) { mutableIntStateOf(30) }
    var playerXNorm by remember(gameType) { mutableFloatStateOf(0.5f) }
    var trashBinXNorm by remember(gameType) { mutableFloatStateOf(0.28f) }
    var recycleBinXNorm by remember(gameType) { mutableFloatStateOf(0.72f) }
    var trashBinBounce by remember(gameType) { mutableFloatStateOf(0f) }
    var recycleBinBounce by remember(gameType) { mutableFloatStateOf(0f) }
    var sortStreak by remember(gameType) { mutableIntStateOf(0) }
    var score by remember(gameType) { mutableIntStateOf(0) }
    var earnedCoins by remember(gameType) { mutableIntStateOf(0) }
    var credDelta by remember(gameType) { mutableIntStateOf(0) }
    var failures by remember(gameType) { mutableIntStateOf(0) }
    var consecutiveBuns by remember(gameType) { mutableIntStateOf(0) }
    var callHighDice by remember(gameType) { mutableStateOf(true) }
    var statusText by remember(gameType) { mutableStateOf(gameType.subtitle) }

    var animTimeSec by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var canvasW by remember { mutableFloatStateOf(0f) }
    var canvasH by remember { mutableFloatStateOf(0f) }

    val items = remember(gameType) { mutableStateListOf<LocFallingItem>() }
    val popups = remember(gameType) { mutableStateListOf<LocPopup>() }
    val ragdoll = remember(gameType) { RagdollPhysics() }
    val emotionSystem = remember(gameType) { RagdollEmotionSystem() }
    val itemMap = remember(catalog) { catalog.associateBy { it.id } }
    val textMeasurer = rememberTextMeasurer()

    val latestRunning by rememberUpdatedState(isRunning)
    val latestSave by rememberUpdatedState(save)

    // Simulated compliant in-app promo break countdown (no external ad SDK)
    LaunchedEffect(promoSecondsLeft) {
        if (promoSecondsLeft > 0) {
            delay(1000L)
            promoSecondsLeft -= 1
            if (promoSecondsLeft == 0) {
                onGrantBonusPlay()
                showPaywallGate = false
                statusText = "BONUS PLAY READY! TAP START!"
            }
        }
    }

    LaunchedEffect(gameType) {
        var lastNanos = 0L
        var spawnAccum = 0f
        var secAccum = 0f
        var nextId = 1
        var hotDogToggle = 0

        val goodBars = listOf("FIRE BARS!", "6TH ST KING", "WEST COAST", "GOLD MIC!", "TRUE FLOW")
        val weakBars = listOf("WACK BAR", "OFF BEAT!", "CRINGE...", "BOOOOO!")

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
                if (trashBinBounce > 0f) trashBinBounce = (trashBinBounce - dt * 4.5f).coerceAtLeast(0f)
                if (recycleBinBounce > 0f) recycleBinBounce = (recycleBinBounce - dt * 4.5f).coerceAtLeast(0f)

                if (canvasW > 0f && canvasH > 0f) {
                    val floorY = canvasH * 0.86f
                    ragdoll.initIfNeeded(canvasW * 0.5f, floorY)
                    val targetX = if (gameType == LocationGameType.SCRAP_SORTING) {
                        ((trashBinXNorm + recycleBinXNorm) * 0.5f) * canvasW
                    } else {
                        playerXNorm * canvasW
                    }
                    ragdoll.stepHustleRunner(
                        targetX = targetX,
                        boundsW = canvasW,
                        boundsH = canvasH,
                        floorY = floorY,
                        isRunning = latestRunning,
                        dtSec = dt,
                    )
                }

                if (!latestRunning) {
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
                        val performedWell = score >= 35 && failures < 5
                        onRoundComplete(
                            gameType.title,
                            earnedCoins,
                            score,
                            credDelta.toLong(),
                            performedWell,
                        )
                        return@withFrameNanos
                    }
                }

                val spawnInterval = when (gameType) {
                    LocationGameType.BACK_ALLEY_DICE -> 0.62f
                    LocationGameType.HOT_DOG_CATCH -> 0.56f
                    LocationGameType.SCRAP_SORTING -> 0.60f
                    LocationGameType.FREESTYLE_BATTLE -> 0.62f
                }

                spawnAccum += dt
                if (spawnAccum >= spawnInterval) {
                    spawnAccum = 0f
                    val x = Random.nextFloat().coerceIn(0.10f, 0.90f)
                    when (gameType) {
                        LocationGameType.HOT_DOG_CATCH -> {
                            hotDogToggle = (hotDogToggle + 1) % 5
                            val kind = when {
                                hotDogToggle == 0 || hotDogToggle == 2 -> LocDropKind.BUN
                                hotDogToggle == 4 && Random.nextFloat() < 0.35f -> LocDropKind.ROTTEN_FOOD
                                hotDogToggle == 4 -> LocDropKind.CHILI_DOG
                                else -> LocDropKind.WIENER
                            }
                            items.add(
                                LocFallingItem(
                                    id = nextId++,
                                    xNorm = x,
                                    yNorm = -0.05f,
                                    speedNorm = 0.34f + Random.nextFloat() * 0.16f,
                                    phase = Random.nextFloat() * 6.28f,
                                    kind = kind,
                                )
                            )
                        }
                        LocationGameType.SCRAP_SORTING -> {
                            val r = Random.nextFloat()
                            val kind = when {
                                r < 0.22f -> LocDropKind.ALUMINUM_CAN
                                r < 0.40f -> LocDropKind.PLASTIC_BOTTLE
                                r < 0.52f -> LocDropKind.COPPER_WIRE
                                r < 0.72f -> LocDropKind.TRASH_BAG
                                r < 0.87f -> LocDropKind.FOOD_SCRAPS
                                else -> LocDropKind.OLD_BOOT
                            }
                            items.add(
                                LocFallingItem(
                                    id = nextId++,
                                    xNorm = x,
                                    yNorm = -0.05f,
                                    speedNorm = 0.30f + Random.nextFloat() * 0.16f,
                                    phase = Random.nextFloat() * 6.28f,
                                    kind = kind,
                                )
                            )
                        }
                        LocationGameType.FREESTYLE_BATTLE -> {
                            val isTomato = Random.nextFloat() < 0.22f
                            val kind = if (isTomato) {
                                LocDropKind.HUGE_TOMATO
                            } else {
                                when (Random.nextInt(6)) {
                                    0 -> LocDropKind.MUSIC_MIC
                                    1 -> LocDropKind.MUSIC_KEYBOARD
                                    2 -> LocDropKind.MUSIC_GOLD_CHAIN
                                    3 -> LocDropKind.MUSIC_VINYL
                                    4 -> LocDropKind.MUSIC_HEADPHONES
                                    else -> LocDropKind.MUSIC_BEAT_PAD
                                }
                            }
                            val speed = if (isTomato) 0.38f + Random.nextFloat() * 0.12f else 0.30f + Random.nextFloat() * 0.16f
                            items.add(
                                LocFallingItem(
                                    id = nextId++,
                                    xNorm = x,
                                    yNorm = -0.06f,
                                    speedNorm = speed,
                                    phase = Random.nextFloat() * 6.28f,
                                    kind = kind,
                                )
                            )
                        }
                        LocationGameType.BACK_ALLEY_DICE -> {
                            val isHazard = Random.nextFloat() < 0.22f
                            val kind = if (isHazard) LocDropKind.HAZARD_DIE else LocDropKind.SINGLE_DIE
                            val dVal = Random.nextInt(1, 7)
                            val speed = if (isHazard) 0.36f + Random.nextFloat() * 0.12f else 0.30f + Random.nextFloat() * 0.14f
                            items.add(
                                LocFallingItem(
                                    id = nextId++,
                                    xNorm = x,
                                    yNorm = -0.06f,
                                    speedNorm = speed,
                                    phase = Random.nextFloat() * 6.28f,
                                    kind = kind,
                                    dieValue = dVal,
                                )
                            )
                        }
                    }
                }

                val iter = items.listIterator()
                while (iter.hasNext()) {
                    val item = iter.next()
                    item.yNorm += item.speedNorm * dt

                    if (gameType == LocationGameType.SCRAP_SORTING) {
                        val binWNorm = if (canvasW > 0f) ((canvasW * 0.22f).coerceIn(114f, 180f) / canvasW) else 0.22f
                        val binTol = (binWNorm * 0.56f).coerceIn(0.10f, 0.16f)
                        if (item.yNorm in 0.71f..0.93f) {
                            val distTrash = abs(item.xNorm - trashBinXNorm)
                            val distRecycle = abs(item.xNorm - recycleBinXNorm)
                            val hitTrash = distTrash <= binTol
                            val hitRecycle = distRecycle <= binTol
                            if (hitTrash || hitRecycle) {
                                val caughtInTrash = hitTrash && (!hitRecycle || distTrash <= distRecycle)
                                val isRecyclable = item.kind == LocDropKind.ALUMINUM_CAN ||
                                    item.kind == LocDropKind.PLASTIC_BOTTLE ||
                                    item.kind == LocDropKind.COPPER_WIRE
                                val (pts, cash, itemName) = when (item.kind) {
                                    LocDropKind.COPPER_WIRE -> Triple(22, 8, "COPPER")
                                    LocDropKind.PLASTIC_BOTTLE -> Triple(14, 5, "BOTTLE")
                                    LocDropKind.ALUMINUM_CAN -> Triple(12, 4, "SODA CAN")
                                    LocDropKind.OLD_BOOT -> Triple(12, 4, "OLD BOOT")
                                    LocDropKind.FOOD_SCRAPS -> Triple(10, 3, "SCRAPS")
                                    else -> Triple(10, 3, "TRASH BAG")
                                }
                                val isCorrectBin = (isRecyclable && !caughtInTrash) || (!isRecyclable && caughtInTrash)
                                if (caughtInTrash) trashBinBounce = 1f else recycleBinBounce = 1f

                                if (isCorrectBin) {
                                    sortStreak = (sortStreak + 1).coerceAtMost(5)
                                    val streakBonus = if (sortStreak >= 3) 4 else 0
                                    score += pts + streakBonus
                                    earnedCoins += cash
                                    val destLabel = if (isRecyclable) "RECYCLE" else "TRASH"
                                    statusText = "$destLabel! $itemName +$$cash (${sortStreak}x)"
                                    popups.add(
                                        LocPopup(
                                            nextId++,
                                            item.xNorm,
                                            0.66f,
                                            "+$$cash ${if (isRecyclable) "♻" else "BIN"}",
                                            if (isRecyclable) RainCyan else BodegaGreen,
                                        )
                                    )
                                    ragdoll.triggerHustleCatch()
                                    if (canvasW > 0f && canvasH > 0f) {
                                        emotionSystem.spawnPokeBurst(
                                            origin = Offset(item.xNorm * canvasW, 0.72f * canvasH),
                                            happiness = latestSave.happiness.coerceAtLeast(80.0),
                                            energy = latestSave.energy.coerceAtLeast(80.0),
                                        )
                                    }
                                    if (isRecyclable) onRecycleSortSfx() else onTrashSortSfx()
                                } else {
                                    sortStreak = 0
                                    score = (score - 12).coerceAtLeast(0)
                                    failures += 1
                                    statusText = if (isRecyclable) {
                                        "WRONG BIN! $itemName GOES IN BLUE RECYCLE!"
                                    } else {
                                        "WRONG BIN! $itemName GOES IN BLACK TRASH!"
                                    }
                                    popups.add(LocPopup(nextId++, item.xNorm, 0.66f, "WRONG CAN -12", NeonRed))
                                    if (canvasW > 0f && canvasH > 0f) {
                                        ragdoll.triggerHustleHit(item.xNorm * canvasW, 0.76f * canvasH)
                                        emotionSystem.spawnThrowBurst(
                                            origin = Offset(item.xNorm * canvasW, 0.74f * canvasH),
                                            happiness = 20.0,
                                            energy = 35.0,
                                            highSpeed = true,
                                        )
                                    }
                                    onWrongBinSfx()
                                }
                                iter.remove()
                                continue
                            }
                        } else if (item.yNorm > 1.04f) {
                            sortStreak = 0
                            iter.remove()
                            continue
                        }
                        continue
                    }

                    val catchZoneTop = 0.66f
                    val catchZoneBottom = 0.92f
                    val hitTol = if (gameType == LocationGameType.BACK_ALLEY_DICE) 0.15f else 0.13f

                    if (item.yNorm in catchZoneTop..catchZoneBottom && abs(item.xNorm - playerXNorm) < hitTol) {
                        when (item.kind) {
                            LocDropKind.BUN -> {
                                consecutiveBuns += 1
                                if (consecutiveBuns >= 2) {
                                    consecutiveBuns = 0
                                    val lostPts = score
                                    score = 0
                                    failures += 1
                                    statusText = "DROPPED FOOD! 2 BUNS IN A ROW! SCORE RESET!"
                                    popups.add(
                                        LocPopup(
                                            nextId++,
                                            playerXNorm,
                                            0.64f,
                                            if (lostPts > 0) "-$lostPts PTS" else "-0 RESET",
                                            NeonRed,
                                        )
                                    )
                                    if (canvasW > 0f && canvasH > 0f) {
                                        ragdoll.triggerHustleHit(item.xNorm * canvasW, item.yNorm * canvasH)
                                    }
                                    onPenaltySfx()
                                } else {
                                    score += 6
                                    statusText = "GOT BUN! NOW CATCH A HOT DOG!"
                                    popups.add(LocPopup(nextId++, item.xNorm, 0.64f, "BUN +6", StreetAmber))
                                    ragdoll.triggerHustleCatch()
                                    onCollectSfx()
                                }
                            }
                            LocDropKind.WIENER -> {
                                val paired = consecutiveBuns > 0
                                consecutiveBuns = 0
                                val pts = if (paired) 18 else 10
                                val cash = if (paired) 6 else 4
                                score += pts
                                earnedCoins += cash
                                statusText = if (paired) "PAIRED HOT DOG! +$$cash (+$pts PTS)" else "HOT DOG! +$$cash (+$pts PTS)"
                                popups.add(LocPopup(nextId++, item.xNorm, 0.64f, "+$$cash", BodegaGreen))
                                ragdoll.triggerHustleCatch()
                                onCollectSfx()
                            }
                            LocDropKind.CHILI_DOG -> {
                                consecutiveBuns = 0
                                score += 25
                                earnedCoins += 10
                                statusText = "GOLD CHILI DOG! +$10 (+25 PTS)"
                                popups.add(LocPopup(nextId++, item.xNorm, 0.64f, "+$10 GOLD!", StreetAmber))
                                ragdoll.triggerHustleCatch()
                                onCollectSfx()
                            }
                            LocDropKind.ROTTEN_FOOD -> {
                                consecutiveBuns = 0
                                score = (score - 12).coerceAtLeast(0)
                                failures += 1
                                statusText = "EW! SPOILED STREET FOOD! -12 PTS"
                                popups.add(LocPopup(nextId++, playerXNorm, 0.64f, "-12", NeonRed))
                                if (canvasW > 0f && canvasH > 0f) {
                                    ragdoll.triggerHustleHit(item.xNorm * canvasW, item.yNorm * canvasH)
                                }
                                onPenaltySfx()
                            }
                            LocDropKind.ALUMINUM_CAN,
                            LocDropKind.PLASTIC_BOTTLE,
                            LocDropKind.COPPER_WIRE,
                            LocDropKind.TRASH_BAG,
                            LocDropKind.FOOD_SCRAPS,
                            LocDropKind.OLD_BOOT -> Unit
                            LocDropKind.MUSIC_MIC -> {
                                score += 15
                                earnedCoins += 5
                                credDelta += 1
                                statusText = "CAUGHT VINTAGE MIC! +$5 & +15 PTS"
                                popups.add(LocPopup(nextId++, item.xNorm, 0.64f, "MIC +$5", RainCyan))
                                ragdoll.triggerHustleCatch()
                                onCollectSfx()
                                onCrowdCheerSfx()
                            }
                            LocDropKind.MUSIC_KEYBOARD -> {
                                score += 25
                                earnedCoins += 8
                                credDelta += 2
                                statusText = "CAUGHT SYNTH KEYBOARD! +$8 & +25 PTS"
                                popups.add(LocPopup(nextId++, item.xNorm, 0.64f, "KEYBOARD +$8", BodegaGreen))
                                ragdoll.triggerHustleCatch()
                                onCollectSfx()
                                onCrowdCheerSfx()
                            }
                            LocDropKind.MUSIC_GOLD_CHAIN -> {
                                score += 35
                                earnedCoins += 12
                                credDelta += 3
                                statusText = "CAUGHT GOLD CHAIN BLING! +$12 & +35 PTS"
                                popups.add(LocPopup(nextId++, item.xNorm, 0.64f, "GOLD CHAIN +$12!", StreetAmber))
                                ragdoll.triggerHustleCatch()
                                onCollectSfx()
                                onCrowdCheerSfx()
                            }
                            LocDropKind.MUSIC_VINYL -> {
                                score += 18
                                earnedCoins += 6
                                credDelta += 1
                                statusText = "CAUGHT VINYL RECORD! +$6 & +18 PTS"
                                popups.add(LocPopup(nextId++, item.xNorm, 0.64f, "VINYL +$6", RainCyan))
                                ragdoll.triggerHustleCatch()
                                onCollectSfx()
                                onCrowdCheerSfx()
                            }
                            LocDropKind.MUSIC_HEADPHONES -> {
                                score += 20
                                earnedCoins += 7
                                credDelta += 2
                                statusText = "CAUGHT DJ HEADPHONES! +$7 & +20 PTS"
                                popups.add(LocPopup(nextId++, item.xNorm, 0.64f, "HEADPHONES +$7", BodegaGreen))
                                ragdoll.triggerHustleCatch()
                                onCollectSfx()
                                onCrowdCheerSfx()
                            }
                            LocDropKind.MUSIC_BEAT_PAD -> {
                                score += 30
                                earnedCoins += 10
                                credDelta += 2
                                statusText = "CAUGHT MPC BEAT MACHINE! +$10 & +30 PTS"
                                popups.add(LocPopup(nextId++, item.xNorm, 0.64f, "BEAT MACHINE +$10", StreetAmber))
                                ragdoll.triggerHustleCatch()
                                onCollectSfx()
                                onCrowdCheerSfx()
                            }
                            LocDropKind.HUGE_TOMATO -> {
                                score = (score - 25).coerceAtLeast(0)
                                credDelta -= 2
                                failures += 1
                                statusText = "SPLAT! HUGE ROTTEN TOMATO HIT! -25 PTS & TOOK DAMAGE!"
                                popups.add(LocPopup(nextId++, playerXNorm, 0.62f, "SPLAT! -25 DMG", NeonRed))
                                if (canvasW > 0f && canvasH > 0f) {
                                    ragdoll.triggerHustleHit(item.xNorm * canvasW, item.yNorm * canvasH)
                                    emotionSystem.spawnThrowBurst(
                                        origin = Offset(item.xNorm * canvasW, 0.72f * canvasH),
                                        happiness = 10.0,
                                        energy = 20.0,
                                        highSpeed = true,
                                    )
                                }
                                onPenaltySfx()
                                onCrowdBooSfx()
                            }
                            LocDropKind.SINGLE_DIE -> {
                                val valPts = item.dieValue * 6
                                val valCoins = item.dieValue * 2
                                score += valPts
                                earnedCoins += valCoins
                                statusText = if (item.dieValue == 6) {
                                    "ROLLED A 6! CRITICAL JACKPOT +$$valCoins!"
                                } else {
                                    "CAUGHT DIE [${item.dieValue}]! +$$valCoins (+$valPts PTS)"
                                }
                                popups.add(
                                    LocPopup(
                                        nextId++,
                                        item.xNorm,
                                        0.64f,
                                        if (item.dieValue == 6) "CRIT 6! +$$valCoins" else "[${item.dieValue}] +$$valCoins",
                                        if (item.dieValue == 6) StreetAmber else BodegaGreen,
                                    )
                                )
                                ragdoll.triggerHustleCatch()
                                onDiceRollSfx()
                                if (item.dieValue == 6) onCrowdCheerSfx() else onCollectSfx()
                            }
                            LocDropKind.HAZARD_DIE -> {
                                score = (score - 25).coerceAtLeast(0)
                                earnedCoins -= 6
                                failures += 1
                                statusText = "CRUNCH! LOADED HAZARD DIE CRUSH! -25 PTS!"
                                popups.add(LocPopup(nextId++, playerXNorm, 0.62f, "CRUNCH -25 PTS", NeonRed))
                                if (canvasW > 0f && canvasH > 0f) {
                                    ragdoll.triggerHustleHit(item.xNorm * canvasW, item.yNorm * canvasH)
                                    emotionSystem.spawnThrowBurst(
                                        origin = Offset(item.xNorm * canvasW, 0.72f * canvasH),
                                        happiness = 10.0,
                                        energy = 20.0,
                                        highSpeed = true,
                                    )
                                }
                                onDiceRollSfx()
                                onPenaltySfx()
                            }
                        }
                        iter.remove()
                    } else if (item.yNorm > 1.05f) {
                        iter.remove()
                    }
                }

                val pIter = popups.listIterator()
                while (pIter.hasNext()) {
                    val p = pIter.next()
                    p.yNorm -= 0.16f * dt
                    p.lifeSec -= dt
                    if (p.lifeSec <= 0f) pIter.remove()
                }
            }
        }
    }

    val startRoundAction: () -> Unit = {
        if (onConsumePlay()) {
            items.clear()
            popups.clear()
            score = 0
            earnedCoins = 0
            credDelta = 0
            failures = 0
            consecutiveBuns = 0
            timeLeftSec = 30
            playerXNorm = 0.5f
            trashBinXNorm = 0.28f
            recycleBinXNorm = 0.72f
            trashBinBounce = 0f
            recycleBinBounce = 0f
            sortStreak = 0
            roundFinished = false
            showPaywallGate = false
            statusText = gameType.subtitle
            isRunning = true
        } else {
            showPaywallGate = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .padding(8.dp)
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
            }
            .testTag("location_minigame_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Standardized Location Mini-Game HUD
        PixelPanel(borderColor = gameType.accentColor) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = gameType.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChalkWhite,
                        )
                        if (policeHeatActive) {
                            Icon(
                                imageVector = Icons.Default.LocalPolice,
                                contentDescription = "Police Heat Active",
                                tint = NeonRed,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = StreetAmber, modifier = Modifier.size(13.dp))
                            Text(
                                text = "${timeLeftSec}s",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (timeLeftSec <= 5) NeonRed else StreetAmber,
                            )
                        }
                        Text(
                            text = "PTS: $score",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = RainCyan,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AttachMoney, contentDescription = null, tint = BodegaGreen, modifier = Modifier.size(13.dp))
                            Text(
                                text = if (earnedCoins >= 0) "+$earnedCoins" else "$earnedCoins",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (earnedCoins >= 0) BodegaGreen else NeonRed,
                            )
                        }
                        if (gameType == LocationGameType.FREESTYLE_BATTLE) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = RainCyan, modifier = Modifier.size(12.dp))
                                Text(
                                    text = if (credDelta >= 0) "+$credDelta" else "$credDelta",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RainCyan,
                                )
                            }
                        }
                    }
                    if (gameType == LocationGameType.SCRAP_SORTING || gameType == LocationGameType.BACK_ALLEY_DICE) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = ChalkWhite.copy(alpha = 0.85f),
                            maxLines = 1,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Button(
                        onClick = {
                            onShareArcadeNow(
                                gameType.title,
                                "Score $score • ${if (earnedCoins >= 0) "+$$earnedCoins" else "-$${-earnedCoins}"}",
                                true,
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RainCyan, contentColor = AsphaltBlack),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("btn_location_share_now"),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share Highlight Now", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("SHARE", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold))
                    }

                    IconButton(
                        onClick = onExit,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("location_minigame_exit"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Exit Mini-Game", tint = ChalkWhite)
                    }
                }
            }
        }

        // Playable Falling-Object Canvas
        PixelPanel(
            borderColor = if (isRunning) gameType.accentColor else BorderPixel,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged {
                        canvasW = it.width.toFloat()
                        canvasH = it.height.toFloat()
                    }
                    .pointerInput(isRunning, gameType) {
                        if (!isRunning) return@pointerInput
                        if (gameType == LocationGameType.SCRAP_SORTING) {
                            awaitPointerEventScope {
                                val activeBinByPointer = HashMap<PointerId, Int>()
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (size.width <= 0) continue
                                    val wPx = size.width.toFloat()
                                    for (change in event.changes) {
                                        val normX = (change.position.x / wPx).coerceIn(0.09f, 0.91f)
                                        if (change.changedToDown()) {
                                            val targetBin = when {
                                                1 in activeBinByPointer.values && 2 !in activeBinByPointer.values -> 2
                                                2 in activeBinByPointer.values && 1 !in activeBinByPointer.values -> 1
                                                abs(normX - trashBinXNorm) <= abs(normX - recycleBinXNorm) -> 1
                                                else -> 2
                                            }
                                            activeBinByPointer[change.id] = targetBin
                                            if (targetBin == 1) trashBinXNorm = normX else recycleBinXNorm = normX
                                            onBinSlideSfx()
                                            change.consume()
                                        } else if (change.pressed && change.positionChanged()) {
                                            val assigned = activeBinByPointer[change.id] ?: if (abs(normX - trashBinXNorm) <= abs(normX - recycleBinXNorm)) 1 else 2
                                            activeBinByPointer[change.id] = assigned
                                            if (assigned == 1) trashBinXNorm = normX else recycleBinXNorm = normX
                                            onBinSlideSfx()
                                            change.consume()
                                        } else if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                                            activeBinByPointer.remove(change.id)
                                        }
                                    }
                                }
                            }
                        } else {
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
                        }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    @Suppress("UNUSED_VARIABLE")
                    val tick = frameTick
                    val w = size.width
                    val h = size.height
                    val floorY = h * 0.86f

                    drawLocationBackdrop(gameType, w, h, floorY, animTimeSec)

                    // Falling items
                    for (item in items) {
                        val cx = item.xNorm * w
                        val cy = item.yNorm * h
                        drawFallingLocationItem(item, cx, cy, animTimeSec, textMeasurer)
                    }

                    // Bottom Articulated 3D Krappy Ragdoll + Mode Props
                    val px = playerXNorm * w
                    if (ragdoll.nodes.size == 15) {
                        val ragdollScale = (floorY / 530f).coerceIn(0.60f, 0.86f)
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
                                hasOpenMoneyBag = gameType == LocationGameType.SCRAP_SORTING,
                                hasPaperPlate = gameType == LocationGameType.HOT_DOG_CATCH,
                                holdingBunOnPlate = consecutiveBuns > 0,
                                hasDiceCup = false,
                                diceCupCallHigh = false,
                                isHoldingMic = gameType == LocationGameType.FREESTYLE_BATTLE,
                                timeSec = animTimeSec,
                            )
                        }
                    }

                    if (gameType == LocationGameType.SCRAP_SORTING) {
                        drawTwoLargeSortingBins(
                            trashX = trashBinXNorm * w,
                            recycleX = recycleBinXNorm * w,
                            floorY = floorY,
                            canvasW = w,
                            canvasH = h,
                            trashBounce = trashBinBounce,
                            recycleBounce = recycleBinBounce,
                            textMeasurer = textMeasurer,
                        )
                    }

                    emotionSystem.draw(this, textMeasurer)

                    // Popups
                    for (p in popups) {
                        val alpha = (p.lifeSec / 0.8f).coerceIn(0f, 1f)
                        val outline = textMeasurer.measure(
                            text = p.text,
                            style = TextStyle(
                                color = Color.Black.copy(alpha = alpha),
                                fontSize = 13.sp,
                                fontFamily = SilkscreenFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        val measured = textMeasurer.measure(
                            text = p.text,
                            style = TextStyle(
                                color = p.color.copy(alpha = alpha),
                                fontSize = 13.sp,
                                fontFamily = SilkscreenFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        val pos = Offset((p.xNorm * w) - measured.size.width * 0.5f, p.yNorm * h)
                        drawText(textLayoutResult = outline, topLeft = pos + Offset(-1.5f, 0f))
                        drawText(textLayoutResult = outline, topLeft = pos + Offset(1.5f, 0f))
                        drawText(textLayoutResult = outline, topLeft = pos + Offset(0f, -1.5f))
                        drawText(textLayoutResult = outline, topLeft = pos + Offset(0f, 1.5f))
                        drawText(textLayoutResult = measured, topLeft = pos)
                    }
                }

                // Start / Summary / Monetization Gate Overlay
                if (!isRunning) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AsphaltBlack.copy(alpha = 0.56f))
                            .padding(18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (showPaywallGate) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = StreetAmber, modifier = Modifier.size(28.dp))
                                Text(
                                    text = "DAILY FREE PLAYS USED (3/3)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = StreetAmber,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "Watch a 3-second promo break for +1 bonus play, or unlock Unlimited Plays / VIP Pass in the Storefront!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChalkWhite,
                                    textAlign = TextAlign.Center,
                                )
                                if (promoSecondsLeft > 0) {
                                    Text(
                                        text = "SPONSORED PROMO BREAK... ${promoSecondsLeft}s",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = RainCyan,
                                    )
                                    LinearProgressIndicator(
                                        progress = { (3 - promoSecondsLeft) / 3f },
                                        color = RainCyan,
                                        trackColor = SteelPanel,
                                        modifier = Modifier.fillMaxWidth(0.75f),
                                    )
                                } else {
                                    Button(
                                        onClick = { promoSecondsLeft = 3 },
                                        colors = ButtonDefaults.buttonColors(containerColor = RainCyan, contentColor = AsphaltBlack),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_promo_bonus_play"),
                                    ) {
                                        Text("BONUS PROMO BREAK (+1 PLAY)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                    }
                                    Button(
                                        onClick = onOpenStorefront,
                                        colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                    ) {
                                        Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("STOREFRONT (VIP / UNLIMITED)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = gameType.locationLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = gameType.accentColor,
                                )
                                Text(
                                    text = if (roundFinished) "ROUND COMPLETE!" else gameType.title,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ChalkWhite,
                                    textAlign = TextAlign.Center,
                                )
                                val summaryText = if (roundFinished) {
                                    val performedWell = score >= 35 && failures < 5
                                    val needNote = if (performedWell) "Mood & Energy Boosted!" else "Stress & Fatigue (-Hunger/-Sleep)"
                                    "Score: $score  •  Cash: ${if (earnedCoins >= 0) "+$$earnedCoins" else "-$${-earnedCoins}"}\n$needNote"
                                } else {
                                    gameType.subtitle
                                }
                                Text(
                                    text = summaryText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChalkWhite.copy(alpha = 0.9f),
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = if (hasUnlimited) "VIP / UNLIMITED PLAYS ACTIVE" else "FREE PLAYS REMAINING TODAY: $remainingPlays / 3",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (hasUnlimited || remainingPlays > 0) BodegaGreen else NeonRed,
                                )
                                Button(
                                    onClick = {
                                        onArcadeRoundStart(gameType.title)
                                        startRoundAction()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.height(50.dp).testTag("btn_start_location_minigame"),
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (roundFinished) "PLAY AGAIN (30s)" else "START 30s CHALLENGE",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                                if (roundFinished) {
                                    Button(
                                        onClick = {
                                            onShareArcadeNow(
                                                gameType.title,
                                                "Score: $score • ${if (earnedCoins >= 0) "+$$earnedCoins" else "-$${-earnedCoins}"}",
                                                true,
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.height(48.dp).testTag("btn_location_share_highlight"),
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "SHARE HIGHLIGHT REEL",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Left/Right Arcade Controls + Live Status Readout (Hot Dog Catch, Freestyle Battle & Back Alley Dice)
        if (gameType == LocationGameType.HOT_DOG_CATCH || gameType == LocationGameType.FREESTYLE_BATTLE || gameType == LocationGameType.BACK_ALLEY_DICE) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { playerXNorm = (playerXNorm - 0.12f).coerceIn(0.08f, 0.92f) },
                    enabled = isRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = ChalkWhite),
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.weight(0.8f).height(48.dp).testTag("loc_game_left"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move Left")
                }

                Surface(
                    color = BrickDark,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, BorderPixel),
                    modifier = Modifier.weight(1.8f).height(48.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = ChalkWhite,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Button(
                    onClick = { playerXNorm = (playerXNorm + 0.12f).coerceIn(0.08f, 0.92f) },
                    enabled = isRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = ChalkWhite),
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.weight(0.8f).height(48.dp).testTag("loc_game_right"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move Right")
                }
            }
        }
    }
}

private fun DrawScope.drawLocationBackdrop(
    gameType: LocationGameType,
    w: Float,
    h: Float,
    floorY: Float,
    timeSec: Float,
) {
    when (gameType) {
        LocationGameType.HOT_DOG_CATCH -> {
            // Metro Rail Station Platform & Tile Wall
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF101726), Color(0xFF1E293B), Color(0xFF334155))),
                size = Size(w, floorY),
            )
            // Metro Tile Stripe
            drawRect(Color(0xFFF59E0B).copy(alpha = 0.7f), Offset(0f, floorY * 0.42f), Size(w, 8f))
            // Metro Rail Car Silhouette passing
            val trainX = ((timeSec * 55f) % (w + 180f)) - 180f
            drawRoundRect(Color(0xFF94A3B8), Offset(trainX, floorY * 0.50f), Size(160f, floorY * 0.34f), CornerRadius(6f, 6f))
            drawRect(Color(0xFFF59E0B), Offset(trainX, floorY * 0.64f), Size(160f, 7f))
            drawRect(Color(0xFF0A0C10), Offset(trainX + 18f, floorY * 0.55f), Size(28f, 18f))
            drawRect(Color(0xFF0A0C10), Offset(trainX + 64f, floorY * 0.55f), Size(28f, 18f))
            drawRect(Color(0xFF0A0C10), Offset(trainX + 110f, floorY * 0.55f), Size(28f, 18f))
            // Platform tactile yellow strip
            drawRect(Color(0xFF1F242D), Offset(0f, floorY), Size(w, h - floorY))
            drawRect(Color(0xFFFBBF24), Offset(0f, floorY), Size(w, 6f))
        }
        LocationGameType.SCRAP_SORTING -> {
            // 6th St Scrapyard & Viaduct Arches
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF1C1917), Color(0xFF292524), Color(0xFF44403C))),
                size = Size(w, floorY),
            )
            // Viaduct Bridge Silhouette
            drawRect(Color(0xFF0C0A09), Offset(0f, floorY * 0.30f), Size(w, 16f))
            drawRect(Color(0xFF0C0A09), Offset(w * 0.18f, floorY * 0.30f), Size(20f, floorY * 0.70f))
            drawRect(Color(0xFF0C0A09), Offset(w * 0.78f, floorY * 0.30f), Size(20f, floorY * 0.70f))
            // Scrap piles
            drawCircle(Color(0xFF57534E), 45f, Offset(w * 0.14f, floorY))
            drawCircle(Color(0xFF57534E), 52f, Offset(w * 0.88f, floorY))
            drawRect(Color(0xFF27272A), Offset(0f, floorY), Size(w, h - floorY))
        }
        LocationGameType.FREESTYLE_BATTLE -> {
            drawClubEnvironment(w, floorY, h, timeSec)
        }
        LocationGameType.BACK_ALLEY_DICE -> {
            // San Julian Brick Back Alley with gritty bricks & night lamplight (no bookie on lower left)
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF0A0A0F), Color(0xFF1E1418), Color(0xFF2A181D))),
                size = Size(w, floorY),
            )
            // Brick lines
            for (row in 1..7) {
                drawLine(Color(0xFF160E12), Offset(0f, floorY * (row / 8f)), Offset(w, floorY * (row / 8f)), strokeWidth = 2f)
            }
            // Alley streetlamp casting warm sodium halo
            drawRect(Color(0xFF334155), Offset(w * 0.12f, 0f), Size(6f, floorY * 0.38f))
            drawCircle(Color(0xFFFDE047).copy(alpha = 0.24f), 55f, Offset(w * 0.12f + 3f, floorY * 0.38f))
            drawCircle(Color(0xFFFEF08A), 9f, Offset(w * 0.12f + 3f, floorY * 0.38f))

            drawRect(Color(0xFF141519), Offset(0f, floorY), Size(w, h - floorY))
        }
    }
    drawLine(Color(0xFF4B5563), Offset(0f, floorY), Offset(w, floorY), strokeWidth = 3f)
}

private fun DrawScope.drawFallingLocationItem(
    item: LocFallingItem,
    cx: Float,
    cy: Float,
    timeSec: Float,
    textMeasurer: TextMeasurer,
) {
    val outline = Color(0xFF0A0C10)
    when (item.kind) {
        LocDropKind.BUN -> {
            drawRoundRect(Color(0xFFE0A96D), Offset(cx - 22f, cy - 10f), Size(44f, 20f), CornerRadius(9f, 9f))
            drawLine(Color(0xFFC68B50), Offset(cx - 18f, cy), Offset(cx + 18f, cy), strokeWidth = 4f)
            drawRoundRect(outline, Offset(cx - 22f, cy - 10f), Size(44f, 20f), CornerRadius(9f, 9f), style = Stroke(2.2f))
        }
        LocDropKind.WIENER -> {
            drawRoundRect(Color(0xFFB91C1C), Offset(cx - 24f, cy - 7f), Size(48f, 14f), CornerRadius(7f, 7f))
            drawLine(Color(0xFFFACC15), Offset(cx - 16f, cy), Offset(cx + 16f, cy), strokeWidth = 2.5f)
            drawRoundRect(outline, Offset(cx - 24f, cy - 7f), Size(48f, 14f), CornerRadius(7f, 7f), style = Stroke(2.2f))
        }
        LocDropKind.CHILI_DOG -> {
            drawCircle(Color(0xFFFBBF24).copy(alpha = 0.25f), 28f, Offset(cx, cy))
            drawRoundRect(Color(0xFFD97706), Offset(cx - 24f, cy - 11f), Size(48f, 22f), CornerRadius(9f, 9f))
            drawRoundRect(Color(0xFF991B1B), Offset(cx - 20f, cy - 5f), Size(40f, 10f), CornerRadius(5f, 5f))
            drawLine(Color(0xFFFDE047), Offset(cx - 15f, cy), Offset(cx + 15f, cy), strokeWidth = 3f)
            drawRoundRect(outline, Offset(cx - 24f, cy - 11f), Size(48f, 22f), CornerRadius(9f, 9f), style = Stroke(2.2f))
        }
        LocDropKind.ROTTEN_FOOD -> {
            drawRoundRect(Color(0xFF4D7C0F), Offset(cx - 16f, cy - 12f), Size(32f, 24f), CornerRadius(6f, 6f))
            drawLine(NeonRed, Offset(cx - 8f, cy - 6f), Offset(cx + 8f, cy + 6f), strokeWidth = 3f)
            drawLine(NeonRed, Offset(cx + 8f, cy - 6f), Offset(cx - 8f, cy + 6f), strokeWidth = 3f)
            drawRoundRect(outline, Offset(cx - 16f, cy - 12f), Size(32f, 24f), CornerRadius(6f, 6f), style = Stroke(2.2f))
        }
        LocDropKind.ALUMINUM_CAN -> {
            // Cyan-blue recycle glow behind soda can
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.25f), 26f, Offset(cx, cy))
            drawRoundRect(Color(0xFFE2E8F0), Offset(cx - 13f, cy - 18f), Size(26f, 36f), CornerRadius(5f, 5f))
            drawRect(Color(0xFF0284C7), Offset(cx - 13f, cy - 6f), Size(26f, 12f))
            drawLine(Color.White.copy(alpha = 0.65f), Offset(cx - 7f, cy - 15f), Offset(cx - 7f, cy + 14f), strokeWidth = 2.5f)
            drawRoundRect(outline, Offset(cx - 13f, cy - 18f), Size(26f, 36f), CornerRadius(5f, 5f), style = Stroke(2.2f))
        }
        LocDropKind.PLASTIC_BOTTLE -> {
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.26f), 26f, Offset(cx, cy))
            // Bottle cap + neck
            drawRect(Color(0xFF0284C7), Offset(cx - 5f, cy - 22f), Size(10f, 6f))
            drawRoundRect(Color(0xFFBAE6FD), Offset(cx - 12f, cy - 14f), Size(24f, 32f), CornerRadius(6f, 6f))
            drawRect(Color(0xFF0EA5E9), Offset(cx - 12f, cy - 3f), Size(24f, 9f))
            drawRoundRect(outline, Offset(cx - 12f, cy - 14f), Size(24f, 32f), CornerRadius(6f, 6f), style = Stroke(2.2f))
        }
        LocDropKind.COPPER_WIRE -> {
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.24f), 26f, Offset(cx, cy))
            drawCircle(Color(0xFFD97706), 17f, Offset(cx, cy), style = Stroke(6.5f))
            drawCircle(Color(0xFFF59E0B), 10.5f, Offset(cx, cy), style = Stroke(3.2f))
            drawCircle(outline, 20f, Offset(cx, cy), style = Stroke(2f))
        }
        LocDropKind.TRASH_BAG -> {
            // Tied black municipal garbage bag (goes in BLACK TRASH bin)
            drawCircle(Color(0xFFF97316).copy(alpha = 0.16f), 26f, Offset(cx, cy))
            drawCircle(Color(0xFF1F2937), 20f, Offset(cx, cy + 3f))
            drawRect(Color(0xFF111827), Offset(cx - 8f, cy - 20f), Size(16f, 9f))
            drawLine(Color(0xFFEA580C), Offset(cx - 8f, cy - 12f), Offset(cx + 8f, cy - 12f), strokeWidth = 3f)
            drawCircle(outline, 20f, Offset(cx, cy + 3f), style = Stroke(2.4f))
        }
        LocDropKind.FOOD_SCRAPS -> {
            // Leaky brown takeout carton + half-eaten scraps (goes in BLACK TRASH bin)
            drawCircle(Color(0xFFF97316).copy(alpha = 0.16f), 26f, Offset(cx, cy))
            drawRoundRect(Color(0xFF92400E), Offset(cx - 17f, cy - 12f), Size(34f, 24f), CornerRadius(4f, 4f))
            drawRect(Color(0xFFD97706), Offset(cx - 14f, cy - 7f), Size(28f, 6f))
            drawLine(Color(0xFF84CC16), Offset(cx - 6f, cy - 17f), Offset(cx - 4f, cy - 23f), strokeWidth = 2.5f)
            drawLine(Color(0xFF84CC16), Offset(cx + 6f, cy - 17f), Offset(cx + 8f, cy - 23f), strokeWidth = 2.5f)
            drawRoundRect(outline, Offset(cx - 17f, cy - 12f), Size(34f, 24f), CornerRadius(4f, 4f), style = Stroke(2.2f))
        }
        LocDropKind.OLD_BOOT -> {
            // Smelly torn work boot (goes in BLACK TRASH bin)
            drawCircle(Color(0xFFF97316).copy(alpha = 0.16f), 26f, Offset(cx, cy))
            val boot = Path().apply {
                moveTo(cx - 14f, cy - 15f)
                lineTo(cx - 2f, cy - 15f)
                lineTo(cx - 2f, cy + 1f)
                lineTo(cx + 16f, cy + 4f)
                lineTo(cx + 16f, cy + 14f)
                lineTo(cx - 14f, cy + 14f)
                close()
            }
            drawPath(boot, Color(0xFF57534E))
            drawPath(boot, outline, style = Stroke(2.4f))
            drawRect(Color(0xFF292524), Offset(cx - 15f, cy + 11f), Size(32f, 5f))
        }
        LocDropKind.MUSIC_MIC -> {
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.25f), 26f, Offset(cx, cy))
            rotate(sin(timeSec * 5f + item.phase) * 15f, Offset(cx, cy)) {
                drawRoundRect(Color(0xFF334155), Offset(cx - 5f, cy - 2f), Size(10f, 26f), CornerRadius(3f, 3f))
                drawRoundRect(outline, Offset(cx - 5f, cy - 2f), Size(10f, 26f), CornerRadius(3f, 3f), style = Stroke(2f))
                drawRect(Color(0xFFFBBF24), Offset(cx - 6f, cy - 4f), Size(12f, 4f))
                drawOval(Color(0xFFCBD5E1), Offset(cx - 10f, cy - 22f), Size(20f, 20f))
                drawLine(Color(0xFF64748B), Offset(cx - 7f, cy - 12f), Offset(cx + 7f, cy - 12f), strokeWidth = 2f)
                drawLine(Color(0xFF64748B), Offset(cx, cy - 19f), Offset(cx, cy - 5f), strokeWidth = 2f)
                drawOval(outline, Offset(cx - 10f, cy - 22f), Size(20f, 20f), style = Stroke(2.2f))
            }
        }
        LocDropKind.MUSIC_KEYBOARD -> {
            drawCircle(Color(0xFF4ADE80).copy(alpha = 0.25f), 28f, Offset(cx, cy))
            drawRoundRect(Color(0xFF1E293B), Offset(cx - 26f, cy - 13f), Size(52f, 26f), CornerRadius(5f, 5f))
            drawRoundRect(outline, Offset(cx - 26f, cy - 13f), Size(52f, 26f), CornerRadius(5f, 5f), style = Stroke(2.2f))
            val keyW = 4.8f
            for (k in 0..7) {
                drawRect(Color(0xFFF8FAFC), Offset(cx - 21f + k * 5.4f, cy - 4f), Size(keyW, 14f))
                drawRect(outline, Offset(cx - 21f + k * 5.4f, cy - 4f), Size(keyW, 14f), style = Stroke(1.2f))
            }
            for (bk in listOf(0, 1, 3, 4, 5)) {
                drawRect(Color(0xFF0F172A), Offset(cx - 19f + bk * 5.4f, cy - 4f), Size(3f, 8f))
            }
            drawRect(Color(0xFF0284C7), Offset(cx - 20f, cy - 10f), Size(16f, 4f))
        }
        LocDropKind.MUSIC_GOLD_CHAIN -> {
            drawCircle(Color(0xFFF59E0B).copy(alpha = 0.32f), 28f, Offset(cx, cy))
            drawCircle(Color(0xFFFBBF24), 16f, Offset(cx, cy - 4f), style = Stroke(5f))
            drawCircle(Color(0xFFD97706), 16f, Offset(cx, cy - 4f), style = Stroke(1.8f))
            drawCircle(Color(0xFFFEF08A), 9f, Offset(cx, cy + 14f))
            drawCircle(Color(0xFFB45309), 9f, Offset(cx, cy + 14f), style = Stroke(2f))
            drawLine(Color(0xFF15803D), Offset(cx, cy + 8f), Offset(cx, cy + 20f), strokeWidth = 2.4f)
            drawLine(Color(0xFF15803D), Offset(cx - 3.5f, cy + 11f), Offset(cx + 3.5f, cy + 11f), strokeWidth = 2f)
            drawLine(Color(0xFF15803D), Offset(cx - 3.5f, cy + 17f), Offset(cx + 3.5f, cy + 17f), strokeWidth = 2f)
        }
        LocDropKind.MUSIC_VINYL -> {
            rotate(timeSec * 90f + item.phase, Offset(cx, cy)) {
                drawCircle(Color(0xFF18181B), 20f, Offset(cx, cy))
                drawCircle(outline, 20f, Offset(cx, cy), style = Stroke(2.2f))
                drawCircle(Color(0xFF27272A), 15f, Offset(cx, cy), style = Stroke(1.2f))
                drawCircle(Color(0xFF27272A), 11f, Offset(cx, cy), style = Stroke(1.2f))
                drawCircle(Color(0xFFEC4899), 7f, Offset(cx, cy))
                drawCircle(Color(0xFF0F172A), 2.2f, Offset(cx, cy))
            }
        }
        LocDropKind.MUSIC_HEADPHONES -> {
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.25f), 26f, Offset(cx, cy))
            val headArch = Path().apply {
                moveTo(cx - 16f, cy + 4f)
                cubicTo(cx - 16f, cy - 18f, cx + 16f, cy - 18f, cx + 16f, cy + 4f)
            }
            drawPath(headArch, Color(0xFF334155), style = Stroke(width = 4.5f, cap = StrokeCap.Round))
            drawPath(headArch, outline, style = Stroke(width = 1.6f, cap = StrokeCap.Round))
            drawRoundRect(Color(0xFF0284C7), Offset(cx - 20f, cy - 4f), Size(9f, 18f), CornerRadius(4f, 4f))
            drawRoundRect(outline, Offset(cx - 20f, cy - 4f), Size(9f, 18f), CornerRadius(4f, 4f), style = Stroke(2f))
            drawRoundRect(Color(0xFF0284C7), Offset(cx + 11f, cy - 4f), Size(9f, 18f), CornerRadius(4f, 4f))
            drawRoundRect(outline, Offset(cx + 11f, cy - 4f), Size(9f, 18f), CornerRadius(4f, 4f), style = Stroke(2f))
        }
        LocDropKind.MUSIC_BEAT_PAD -> {
            drawCircle(Color(0xFFF59E0B).copy(alpha = 0.25f), 28f, Offset(cx, cy))
            drawRoundRect(Color(0xFF1E293B), Offset(cx - 22f, cy - 20f), Size(44f, 40f), CornerRadius(5f, 5f))
            drawRoundRect(outline, Offset(cx - 22f, cy - 20f), Size(44f, 40f), CornerRadius(5f, 5f), style = Stroke(2.2f))
            drawRect(Color(0xFF0284C7), Offset(cx - 17f, cy - 16f), Size(34f, 6f))
            val colors = listOf(Color(0xFFF43F5E), Color(0xFFFBBF24), Color(0xFF10B981), Color(0xFF38BDF8))
            for (r in 0..2) {
                for (c in 0..3) {
                    val padColor = colors[(r + c) % colors.size]
                    drawRect(padColor, Offset(cx - 17f + c * 9f, cy - 6f + r * 8f), Size(7f, 6f))
                }
            }
        }
        LocDropKind.HUGE_TOMATO -> {
            val rot = sin(timeSec * 7f + item.phase) * 18f
            rotate(rot, Offset(cx, cy)) {
                val r = 30f
                drawCircle(Color(0xFFDC2626).copy(alpha = 0.28f), r + 8f, Offset(cx, cy))
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFF87171), Color(0xFFEF4444), Color(0xFFB91C1C), Color(0xFF7F1D1D)),
                        center = Offset(cx - 7f, cy - 7f),
                        radius = r,
                    ),
                    radius = r,
                    center = Offset(cx, cy + 2f),
                )
                drawCircle(outline, r, Offset(cx, cy + 2f), style = Stroke(3f))
                drawCircle(Color.White.copy(alpha = 0.55f), 5.5f, Offset(cx - 10f, cy - 8f))

                val stemY = cy - r + 3f
                drawCircle(Color(0xFF15803D), 6f, Offset(cx, stemY))
                drawLine(Color(0xFF166534), Offset(cx, stemY), Offset(cx - 14f, stemY + 5f), strokeWidth = 3.5f)
                drawLine(Color(0xFF166534), Offset(cx, stemY), Offset(cx + 14f, stemY + 5f), strokeWidth = 3.5f)
                drawLine(Color(0xFF166534), Offset(cx, stemY), Offset(cx - 8f, stemY - 7f), strokeWidth = 3.5f)
                drawLine(Color(0xFF166534), Offset(cx, stemY), Offset(cx + 8f, stemY - 7f), strokeWidth = 3.5f)
                drawLine(Color(0xFF14532D), Offset(cx, stemY), Offset(cx + 2f, stemY - 14f), strokeWidth = 4f)
            }
        }
        LocDropKind.SINGLE_DIE -> {
            val spin = sin(timeSec * 6f + item.phase) * 14f
            rotate(spin, Offset(cx, cy)) {
                drawDie(cx, cy, 48f, item.dieValue, outline, isHazard = false)
            }
        }
        LocDropKind.HAZARD_DIE -> {
            val spin = sin(timeSec * 8f + item.phase) * 20f
            rotate(spin, Offset(cx, cy)) {
                drawDie(cx, cy, 66f, 6, outline, isHazard = true)
            }
        }
    }
}

private fun DrawScope.drawDie(cx: Float, cy: Float, sizePx: Float, value: Int, outline: Color, isHazard: Boolean = false) {
    val half = sizePx * 0.5f
    if (isHazard) {
        drawCircle(Color(0xFFDC2626).copy(alpha = 0.35f), half + 10f, Offset(cx, cy))
        drawRoundRect(Color(0xFF450A0A), Offset(cx - half, cy - half), Size(sizePx, sizePx), CornerRadius(8f, 8f))
        drawRoundRect(Color(0xFFDC2626), Offset(cx - half, cy - half), Size(sizePx, sizePx), CornerRadius(8f, 8f), style = Stroke(3.5f))

        val eyeR = sizePx * 0.12f
        drawCircle(Color(0xFFF87171), eyeR, Offset(cx - half * 0.35f, cy - half * 0.2f))
        drawCircle(Color(0xFFF87171), eyeR, Offset(cx + half * 0.35f, cy - half * 0.2f))
        drawLine(Color(0xFFEF4444), Offset(cx - half * 0.4f, cy + half * 0.3f), Offset(cx + half * 0.4f, cy + half * 0.3f), strokeWidth = 3f)
        drawLine(Color(0xFFEF4444), Offset(cx - half * 0.2f, cy + half * 0.15f), Offset(cx - half * 0.2f, cy + half * 0.45f), strokeWidth = 2.5f)
        drawLine(Color(0xFFEF4444), Offset(cx, cy + half * 0.15f), Offset(cx, cy + half * 0.45f), strokeWidth = 2.5f)
        drawLine(Color(0xFFEF4444), Offset(cx + half * 0.2f, cy + half * 0.15f), Offset(cx + half * 0.2f, cy + half * 0.45f), strokeWidth = 2.5f)
        return
    }

    drawRoundRect(Color(0xFF0F172A).copy(alpha = 0.30f), Offset(cx - half + 3f, cy - half + 4f), Size(sizePx, sizePx), CornerRadius(8f, 8f))
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9), Color(0xFFE2E8F0)), cy - half, cy + half),
        topLeft = Offset(cx - half, cy - half),
        size = Size(sizePx, sizePx),
        cornerRadius = CornerRadius(8f, 8f),
    )
    drawRoundRect(outline, Offset(cx - half, cy - half), Size(sizePx, sizePx), CornerRadius(8f, 8f), style = Stroke(2.8f))
    val d = sizePx * 0.26f
    val pipR = sizePx * 0.10f
    val pipColor = if (value == 1) Color(0xFFDC2626) else outline
    if (value in listOf(1, 3, 5)) drawCircle(pipColor, if (value == 1) pipR * 1.35f else pipR, Offset(cx, cy))
    if (value >= 2) {
        drawCircle(pipColor, pipR, Offset(cx - d, cy - d))
        drawCircle(pipColor, pipR, Offset(cx + d, cy + d))
    }
    if (value >= 4) {
        drawCircle(pipColor, pipR, Offset(cx + d, cy - d))
        drawCircle(pipColor, pipR, Offset(cx - d, cy + d))
    }
    if (value == 6) {
        drawCircle(pipColor, pipR, Offset(cx - d, cy))
        drawCircle(pipColor, pipR, Offset(cx + d, cy))
    }
}

private fun DrawScope.drawKrappyOpenHands(cx: Float, floorY: Float, holdingBun: Boolean) {
    val skin = Color(0xFFDAB390)
    val shade = Color(0xFFA97F5D)
    val outline = Color(0xFF0A0C10)
    val y = floorY - 26f
    // Sleeves / Forearms matching Krappy's style
    drawRoundRect(Color(0xFF181A20), Offset(cx - 46f, y + 6f), Size(22f, 24f), CornerRadius(6f, 6f))
    drawRoundRect(Color(0xFF181A20), Offset(cx + 24f, y + 6f), Size(22f, 24f), CornerRadius(6f, 6f))
    // Open catching hands
    drawRoundRect(Brush.horizontalGradient(listOf(skin, shade), cx - 44f, cx - 10f), Offset(cx - 44f, y - 10f), Size(34f, 22f), CornerRadius(7f, 7f))
    drawRoundRect(outline, Offset(cx - 44f, y - 10f), Size(34f, 22f), CornerRadius(7f, 7f), style = Stroke(2.5f))
    drawRoundRect(Brush.horizontalGradient(listOf(skin, shade), cx + 10f, cx + 44f), Offset(cx + 10f, y - 10f), Size(34f, 22f), CornerRadius(7f, 7f))
    drawRoundRect(outline, Offset(cx + 10f, y - 10f), Size(34f, 22f), CornerRadius(7f, 7f), style = Stroke(2.5f))
    if (holdingBun) {
        drawRoundRect(Color(0xFFE0A96D), Offset(cx - 18f, y - 14f), Size(36f, 16f), CornerRadius(7f, 7f))
        drawRoundRect(outline, Offset(cx - 18f, y - 14f), Size(36f, 16f), CornerRadius(7f, 7f), style = Stroke(2f))
    }
}

private fun DrawScope.drawTwoLargeSortingBins(
    trashX: Float,
    recycleX: Float,
    floorY: Float,
    canvasW: Float,
    canvasH: Float,
    trashBounce: Float,
    recycleBounce: Float,
    textMeasurer: TextMeasurer,
) {
    // Conveyor / Yard caster rail guide along floor
    drawRect(Color(0xFF18181B), Offset(16f, floorY + 2f), Size((canvasW - 32f).coerceAtLeast(40f), 8f))
    drawLine(Color(0xFF52525B), Offset(16f, floorY + 2f), Offset(canvasW - 16f, floorY + 2f), strokeWidth = 2f)

    val binW = (canvasW * 0.22f).coerceIn(114f, 180f)
    val binH = (canvasH * 0.21f).coerceIn(98f, 148f)

    // Draw back-most bin first depending on X, or Trash then Recycle cleanly
    drawLargeSortingCan(
        cx = trashX,
        floorY = floorY,
        binW = binW,
        binH = binH,
        bounce = trashBounce,
        isRecycleBin = false,
        textMeasurer = textMeasurer,
    )
    drawLargeSortingCan(
        cx = recycleX,
        floorY = floorY,
        binW = binW,
        binH = binH,
        bounce = recycleBounce,
        isRecycleBin = true,
        textMeasurer = textMeasurer,
    )
}

private fun DrawScope.drawLargeSortingCan(
    cx: Float,
    floorY: Float,
    binW: Float,
    binH: Float,
    bounce: Float,
    isRecycleBin: Boolean,
    textMeasurer: TextMeasurer,
) {
    val outline = Color(0xFF090B10)
    val effectiveH = binH * (1f + bounce * 0.10f)
    val wheelR = 8.5f
    val bodyBottomY = floorY - wheelR * 1.15f
    val topY = bodyBottomY - effectiveH
    val halfTopW = binW * 0.50f
    val halfBotW = binW * 0.40f

    // Floor contact shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.42f),
        topLeft = Offset(cx - halfBotW * 1.05f, floorY - 3f),
        size = Size(halfBotW * 2.1f, 9f),
    )

    // Rubber caster wheels
    drawCircle(Color(0xFF1F2937), wheelR, Offset(cx - halfBotW * 0.65f, floorY - wheelR * 0.7f))
    drawCircle(Color(0xFF94A3B8), wheelR * 0.35f, Offset(cx - halfBotW * 0.65f, floorY - wheelR * 0.7f))
    drawCircle(outline, wheelR, Offset(cx - halfBotW * 0.65f, floorY - wheelR * 0.7f), style = Stroke(2.2f))

    drawCircle(Color(0xFF1F2937), wheelR, Offset(cx + halfBotW * 0.65f, floorY - wheelR * 0.7f))
    drawCircle(Color(0xFF94A3B8), wheelR * 0.35f, Offset(cx + halfBotW * 0.65f, floorY - wheelR * 0.7f))
    drawCircle(outline, wheelR, Offset(cx + halfBotW * 0.65f, floorY - wheelR * 0.7f), style = Stroke(2.2f))

    // Tapered heavy-duty municipal can body
    val bodyPath = Path().apply {
        moveTo(cx - halfTopW, topY + 10f)
        lineTo(cx + halfTopW, topY + 10f)
        lineTo(cx + halfBotW, bodyBottomY)
        lineTo(cx - halfBotW, bodyBottomY)
        close()
    }
    val bodyColors = if (isRecycleBin) {
        listOf(Color(0xFF0EA5E9), Color(0xFF0369A1), Color(0xFF075985))
    } else {
        listOf(Color(0xFF3F3F46), Color(0xFF27272A), Color(0xFF18181B))
    }
    drawPath(
        path = bodyPath,
        brush = Brush.horizontalGradient(bodyColors, startX = cx - halfTopW, endX = cx + halfTopW),
    )
    drawPath(bodyPath, outline, style = Stroke(3f))

    // Specular plastic sheen & molded vertical ribs
    drawLine(
        color = Color.White.copy(alpha = 0.22f),
        start = Offset(cx - halfTopW * 0.68f, topY + 18f),
        end = Offset(cx - halfBotW * 0.68f, bodyBottomY - 10f),
        strokeWidth = 6f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color.Black.copy(alpha = 0.28f),
        start = Offset(cx, topY + 20f),
        end = Offset(cx, bodyBottomY - 10f),
        strokeWidth = 3f,
    )
    drawLine(
        color = Color.Black.copy(alpha = 0.28f),
        start = Offset(cx + halfTopW * 0.56f, topY + 20f),
        end = Offset(cx + halfBotW * 0.56f, bodyBottomY - 10f),
        strokeWidth = 3f,
    )

    // Accent trim band near upper rim
    val accentColor = if (isRecycleBin) Color(0xFFBAE6FD) else Color(0xFFF97316)
    drawRect(
        color = accentColor.copy(alpha = 0.85f),
        topLeft = Offset(cx - halfTopW * 0.92f, topY + 16f),
        size = Size(halfTopW * 1.84f, 6f),
    )

    // Open mouth interior cavity + thick molded rim at top
    drawOval(
        color = Color(0xFF090B10),
        topLeft = Offset(cx - halfTopW * 0.94f, topY - 4f),
        size = Size(halfTopW * 1.88f, 18f),
    )
    drawRoundRect(
        color = if (isRecycleBin) Color(0xFF38BDF8) else Color(0xFF52525B),
        topLeft = Offset(cx - halfTopW * 1.06f, topY + 4f),
        size = Size(halfTopW * 2.12f, 12f),
        cornerRadius = CornerRadius(5f, 5f),
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(cx - halfTopW * 1.06f, topY + 4f),
        size = Size(halfTopW * 2.12f, 12f),
        cornerRadius = CornerRadius(5f, 5f),
        style = Stroke(2.6f),
    )

    // Front emblem (Recycle Triangle vs Trash Emblem)
    val emblemY = topY + effectiveH * 0.44f
    if (isRecycleBin) {
        val r = 13f
        drawCircle(Color.White.copy(alpha = 0.16f), r + 4f, Offset(cx, emblemY))
        // Crisp chasing arrows triangle
        drawLine(Color.White, Offset(cx, emblemY - r), Offset(cx + r * 0.9f, emblemY + r * 0.65f), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(cx + r * 0.9f, emblemY + r * 0.65f), Offset(cx - r * 0.9f, emblemY + r * 0.65f), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(cx - r * 0.9f, emblemY + r * 0.65f), Offset(cx, emblemY - r), strokeWidth = 3f, cap = StrokeCap.Round)
    } else {
        // Slatted trash grille bars emblem
        drawRoundRect(Color(0xFF111827), Offset(cx - 13f, emblemY - 12f), Size(26f, 22f), CornerRadius(3f, 3f))
        drawLine(Color(0xFFF97316), Offset(cx - 6f, emblemY - 7f), Offset(cx - 6f, emblemY + 5f), strokeWidth = 2.6f)
        drawLine(Color(0xFFF97316), Offset(cx, emblemY - 7f), Offset(cx, emblemY + 5f), strokeWidth = 2.6f)
        drawLine(Color(0xFFF97316), Offset(cx + 6f, emblemY - 7f), Offset(cx + 6f, emblemY + 5f), strokeWidth = 2.6f)
    }

    // Stenciled label across front of each garbage can + subtle slide hint arrows
    val labelText = if (isRecycleBin) "RECYCLE" else "TRASH"
    val measured = textMeasurer.measure(
        text = labelText,
        style = TextStyle(
            color = Color.White,
            fontSize = 10.sp,
            fontFamily = SilkscreenFamily,
            fontWeight = FontWeight.Bold,
        ),
    )
    drawText(
        textLayoutResult = measured,
        topLeft = Offset(cx - measured.size.width * 0.5f, bodyBottomY - measured.size.height - 10f),
    )
}

private fun DrawScope.drawKrappyAtMicStand(cx: Float, floorY: Float, timeSec: Float) {
    val outline = Color(0xFF0A0C10)
    val skin = Color(0xFFDAB390)
    val skinShade = Color(0xFFA97F5D)
    val bob = sin(timeSec * 7f) * 3f
    // Mic stand
    drawLine(Color(0xFF94A3B8), Offset(cx + 26f, floorY), Offset(cx + 26f, floorY - 82f), strokeWidth = 4f)
    drawCircle(Color(0xFFCBD5E1), 7f, Offset(cx + 26f, floorY - 86f))
    drawCircle(outline, 7f, Offset(cx + 26f, floorY - 86f), style = Stroke(2f))
    // Torso (Raiders black hoodie)
    val torsoTop = floorY - 76f + bob
    drawRoundRect(Color(0xFF181A20), Offset(cx - 24f, torsoTop), Size(48f, 56f), CornerRadius(8f, 8f))
    drawRect(Color.White.copy(alpha = 0.14f), Offset(cx - 19f, torsoTop + 4f), Size(10f, 46f))
    drawRoundRect(outline, Offset(cx - 24f, torsoTop), Size(48f, 56f), CornerRadius(8f, 8f), style = Stroke(2.8f))
    // Krappy Head + Shades + Grey Beard + Cap (Double Size Head)
    val headY = torsoTop - 36f
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(skin, skinShade), cx - 44f, cx + 44f),
        topLeft = Offset(cx - 44f, headY - 44f),
        size = Size(88f, 88f),
        cornerRadius = CornerRadius(20f, 20f),
    )
    drawRoundRect(outline, Offset(cx - 44f, headY - 44f), Size(88f, 88f), CornerRadius(20f, 20f), style = Stroke(3.2f))
    // Shades (scaled for 2x head)
    drawRect(Color(0xFF141824), Offset(cx - 34f, headY - 14f), Size(28f, 20f))
    drawRect(Color(0xFF141824), Offset(cx + 6f, headY - 14f), Size(28f, 20f))
    drawLine(Color.White.copy(alpha = 0.28f), Offset(cx - 28f, headY - 10f), Offset(cx - 20f, headY + 2f), strokeWidth = 2.5f)
    // Beard
    val beard = Path().apply {
        moveTo(cx - 38f, headY + 8f)
        lineTo(cx + 38f, headY + 8f)
        lineTo(cx + 30f, headY + 48f)
        lineTo(cx, headY + 58f)
        lineTo(cx - 30f, headY + 48f)
        close()
    }
    drawPath(beard, Color(0xFF969CA6))
    drawPath(beard, outline, style = Stroke(3f))
    // Snapback cap
    drawRoundRect(Color(0xFF1B1D24), Offset(cx - 46f, headY - 60f), Size(92f, 32f), CornerRadius(16f, 16f))
    drawRoundRect(Color(0xFF1B1D24), Offset(cx - 52f, headY - 32f), Size(104f, 12f), CornerRadius(5f, 5f))
    drawRoundRect(outline, Offset(cx - 46f, headY - 60f), Size(92f, 32f), CornerRadius(16f, 16f), style = Stroke(3f))
}

private fun DrawScope.drawAlleyDiceCup(cx: Float, floorY: Float, callHigh: Boolean) {
    val outline = Color(0xFF0A0C10)
    val cupColor = if (callHigh) Color(0xFFB45309) else Color(0xFF0369A1)
    val topW = 76f
    val botW = 54f
    val topY = floorY - 52f
    val path = Path().apply {
        moveTo(cx - topW * 0.5f, topY)
        lineTo(cx + topW * 0.5f, topY)
        lineTo(cx + botW * 0.5f, floorY)
        lineTo(cx - botW * 0.5f, floorY)
        close()
    }
    drawPath(path, cupColor)
    drawPath(path, outline, style = Stroke(2.8f))
    drawRect(Color.White.copy(alpha = 0.16f), Offset(cx - 26f, topY + 6f), Size(10f, 38f))
}

private fun DrawScope.drawClubEnvironment(
    w: Float,
    floorY: Float,
    h: Float,
    timeSec: Float,
) {
    // 1. Deep Neon Club Gradient
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF090014), Color(0xFF1E0A3C), Color(0xFF2E1065), Color(0xFF0F0728))),
        size = Size(w, floorY),
    )

    // 2. Subtle diamond acoustic panel texture on back wall
    val panelStep = 32f
    val gridColor = Color(0xFF3B0764).copy(alpha = 0.35f)
    var py = 0f
    while (py < floorY) {
        drawLine(gridColor, Offset(0f, py), Offset(w, py), strokeWidth = 1.2f)
        py += panelStep
    }

    // 3. Stage Speaker Stacks on far Left & Right
    val speakerW = (w * 0.11f).coerceIn(36f, 56f)
    val speakerH = floorY * 0.58f
    val speakerTop = floorY - speakerH
    drawRoundRect(Color(0xFF0F172A), Offset(4f, speakerTop), Size(speakerW, speakerH), CornerRadius(4f, 4f))
    drawRoundRect(Color(0xFF334155), Offset(4f, speakerTop), Size(speakerW, speakerH), CornerRadius(4f, 4f), style = Stroke(2f))
    drawRoundRect(Color(0xFF0F172A), Offset(w - speakerW - 4f, speakerTop), Size(speakerW, speakerH), CornerRadius(4f, 4f))
    drawRoundRect(Color(0xFF334155), Offset(w - speakerW - 4f, speakerTop), Size(speakerW, speakerH), CornerRadius(4f, 4f), style = Stroke(2f))

    // Pulsing Subwoofer Cones
    val pulseBass = sin(timeSec * 8f) * 2.5f
    val subR = (speakerW * 0.36f).coerceIn(12f, 18f)
    for (i in 0..1) {
        val cySub = speakerTop + speakerH * (0.32f + i * 0.42f)
        drawCircle(Color(0xFF1E293B), subR, Offset(4f + speakerW * 0.5f, cySub))
        drawCircle(Color(0xFF38BDF8), (subR * 0.65f) + pulseBass, Offset(4f + speakerW * 0.5f, cySub), style = Stroke(2.2f))
        drawCircle(Color(0xFFE2E8F0), 3f, Offset(4f + speakerW * 0.5f, cySub))
        drawCircle(Color(0xFF1E293B), subR, Offset(w - speakerW * 0.5f - 4f, cySub))
        drawCircle(Color(0xFFF43F5E), (subR * 0.65f) + pulseBass, Offset(w - speakerW * 0.5f - 4f, cySub), style = Stroke(2.2f))
        drawCircle(Color(0xFFE2E8F0), 3f, Offset(w - speakerW * 0.5f - 4f, cySub))
    }

    // 4. Moving Club Spotlight Beams
    val beamPulse = 0.22f + 0.08f * sin(timeSec * 4f)
    val sweepA = (sin(timeSec * 1.8f) * 0.35f + 0.30f).coerceIn(0.08f, 0.92f)
    val sweepB = (cos(timeSec * 1.6f) * 0.35f + 0.70f).coerceIn(0.08f, 0.92f)
    drawLine(Color(0xFF00E5FF).copy(alpha = beamPulse), Offset(w * 0.22f, 0f), Offset(w * sweepA, floorY), strokeWidth = 48f)
    drawLine(Color(0xFFF43F5E).copy(alpha = beamPulse), Offset(w * 0.78f, 0f), Offset(w * sweepB, floorY), strokeWidth = 48f)
    drawLine(Color(0xFFFBBF24).copy(alpha = beamPulse * 0.75f), Offset(w * 0.50f, 0f), Offset(w * (1f - sweepA), floorY), strokeWidth = 36f)

    // 5. Ceiling Disco Ball with sparkling light specks
    val ballX = w * 0.5f
    val ballY = 22f
    val ballR = 15f
    drawLine(Color(0xFF94A3B8), Offset(ballX, 0f), Offset(ballX, ballY - ballR), strokeWidth = 2f)
    drawCircle(Color(0xFFE2E8F0), ballR, Offset(ballX, ballY))
    drawCircle(Color(0xFF0A0C10), ballR, Offset(ballX, ballY), style = Stroke(1.8f))
    for (d in 0..5) {
        val fAngle = (timeSec * 2f + d * 1.05f)
        val fx = ballX + cos(fAngle) * (ballR * 0.6f)
        val fy = ballY + sin(fAngle * 0.5f) * (ballR * 0.6f)
        drawCircle(if (d % 2 == 0) Color(0xFF00E5FF) else Color(0xFFFF007F), 2.2f, Offset(fx, fy))
    }
    for (s in 0..6) {
        val sAngle = (timeSec * 1.5f + s * 0.89f)
        val sx = ballX + cos(sAngle) * (w * 0.42f)
        val sy = ballY + sin(sAngle * 1.2f) * (floorY * 0.55f)
        if (sy in 0f..floorY && sx in 0f..w) {
            val sparkColor = when (s % 3) {
                0 -> Color(0xFF38BDF8)
                1 -> Color(0xFFF43F5E)
                else -> Color(0xFFFBBF24)
            }
            drawCircle(sparkColor.copy(alpha = 0.45f), 3.5f, Offset(sx, sy))
        }
    }

    // 6. Glowing Neon Sign "CLUB 240" in center-top
    val signY = floorY * 0.22f
    drawRoundRect(
        Color(0xFF1E1035),
        Offset(w * 0.5f - 60f, signY - 14f),
        Size(120f, 28f),
        CornerRadius(6f, 6f),
    )
    drawRoundRect(
        Color(0xFFE879F9),
        Offset(w * 0.5f - 60f, signY - 14f),
        Size(120f, 28f),
        CornerRadius(6f, 6f),
        style = Stroke(2.2f),
    )
    drawCircle(Color(0xFFFBBF24), 3.5f, Offset(w * 0.5f - 46f, signY))
    drawCircle(Color(0xFFFBBF24), 3.5f, Offset(w * 0.5f + 46f, signY))

    // 7. Mingling NPC Characters walking around and watching Krappy sing!
    drawClubCrowdMingling(w, floorY, timeSec)

    // 8. Club Stage Floor with glowing neon rim
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF18181B), Color(0xFF09090B)), floorY, h),
        topLeft = Offset(0f, floorY),
        size = Size(w, h - floorY),
    )
    drawRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFFE879F9), Color(0xFFFBBF24), Color(0xFF00E5FF))),
        topLeft = Offset(0f, floorY - 2.5f),
        size = Size(w, 5f),
    )
}

private fun DrawScope.drawClubCrowdMingling(w: Float, floorY: Float, timeSec: Float) {
    val outline = Color(0xFF0A0C10)

    // Back-row dense cheering audience silhouettes (14 fans jumping with phones & glowsticks)
    val backColors = listOf(
        Color(0xFF552583), // Lakers Purple
        Color(0xFF005A9C), // Dodgers Blue
        Color(0xFFFDB927), // Lakers Gold
        Color(0xFFE11D48),
        Color(0xFF10B981),
        Color(0xFF6366F1),
        Color(0xFFF97316),
    )
    for (b in 0 until 14) {
        val bx = w * (0.04f + b * 0.07f) + sin(timeSec * 2.2f + b) * 4f
        val jump = abs(sin(timeSec * 5.8f + b * 0.9f)) * 5f
        val by = floorY - 58f - jump
        val col = backColors[b % backColors.size].copy(alpha = 0.78f)
        drawRoundRect(col, Offset(bx - 10f, by + 10f), Size(20f, 24f), CornerRadius(4f, 4f))
        drawCircle(Color(0xFF9E7B5B).copy(alpha = 0.85f), 8f, Offset(bx, by + 2f))
        val waveY = by - 10f + sin(timeSec * 9f + b * 1.4f) * 4f
        drawLine(col, Offset(bx - 8f, by + 13f), Offset(bx - 13f, waveY), strokeWidth = 3f)
        drawLine(col, Offset(bx + 8f, by + 13f), Offset(bx + 13f, waveY), strokeWidth = 3f)
        if (b % 2 == 0) {
            // Glowing phone screen or glowstick waving in the crowd
            drawRoundRect(Color(0xFF38BDF8), Offset(bx + 11f, waveY - 6f), Size(5f, 8f), CornerRadius(1.5f, 1.5f))
        } else {
            drawCircle(Color(0xFFFDE047), 2.5f, Offset(bx - 13f, waveY))
        }
    }

    // Front-row close-up packed audience cheering on the freestyle battle
    val npcs = listOf(
        ClubNpcData(0.06f, 0.028f, 1, Color(0xFF552583), Color(0xFFFDB927), hasDrink = false, isCheering = true, hasShades = true),
        ClubNpcData(0.16f, 0.036f, -1, Color(0xFF9333EA), Color(0xFFFBBF24), hasDrink = true, isCheering = true, hasShades = true),
        ClubNpcData(0.28f, 0.032f, 1, Color(0xFF005A9C), Color(0xFFFFFFFF), hasDrink = false, isCheering = true, hasShades = false),
        ClubNpcData(0.39f, 0.025f, -1, Color(0xFF0284C7), Color(0xFFE2E8F0), hasDrink = false, isCheering = true, hasShades = false),
        ClubNpcData(0.51f, 0.022f, 1, Color(0xFF10B981), Color(0xFF78350F), hasDrink = true, isCheering = true, hasShades = true),
        ClubNpcData(0.63f, 0.038f, -1, Color(0xFFFDB927), Color(0xFF552583), hasDrink = false, isCheering = true, hasShades = true),
        ClubNpcData(0.75f, 0.034f, 1, Color(0xFFE11D48), Color(0xFF1E293B), hasDrink = false, isCheering = true, hasShades = false),
        ClubNpcData(0.87f, 0.029f, -1, Color(0xFF005A9C), Color(0xFFEF3E42), hasDrink = true, isCheering = true, hasShades = true),
        ClubNpcData(0.94f, 0.031f, 1, Color(0xFFF59E0B), Color(0xFF0D9488), hasDrink = false, isCheering = true, hasShades = false),
    )

    for ((idx, npc) in npcs.withIndex()) {
        val cycle = ((timeSec * npc.speed * 0.45f + npc.xBase) % 1.0f).let { if (it < 0f) it + 1f else it }
        val cx = cycle * (w - 50f) + 25f
        val bob = abs(sin(timeSec * 7.2f + idx * 1.1f)) * 4.5f
        val npcY = floorY - 46f - bob
        val skin = if (idx % 2 == 0) Color(0xFFDAB390) else Color(0xFF9C6B49)

        // Body / Shirt
        drawRoundRect(npc.shirtColor, Offset(cx - 10f, npcY + 12f), Size(20f, 25f), CornerRadius(4f, 4f))
        drawRoundRect(outline, Offset(cx - 10f, npcY + 12f), Size(20f, 25f), CornerRadius(4f, 4f), style = Stroke(1.6f))

        // Legs
        drawRect(Color(0xFF1E293B), Offset(cx - 8f, npcY + 37f), Size(6f, 10f))
        drawRect(Color(0xFF1E293B), Offset(cx + 2f, npcY + 37f), Size(6f, 10f))

        // Head
        drawRoundRect(skin, Offset(cx - 11f, npcY - 12f), Size(22f, 24f), CornerRadius(5f, 5f))
        drawRoundRect(outline, Offset(cx - 11f, npcY - 12f), Size(22f, 24f), CornerRadius(5f, 5f), style = Stroke(1.6f))

        // Hair / Cap
        drawRoundRect(npc.hairColor, Offset(cx - 12f, npcY - 16f), Size(24f, 9f), CornerRadius(4f, 4f))

        // Eyes / Shades
        if (npc.hasShades) {
            drawRect(Color(0xFF0F172A), Offset(cx - 8f, npcY - 5f), Size(16f, 5f))
            drawLine(Color.White.copy(alpha = 0.45f), Offset(cx - 6f, npcY - 4f), Offset(cx - 3f, npcY - 2f), strokeWidth = 1.2f)
        } else {
            drawCircle(Color.White, 2.6f, Offset(cx - 4.5f, npcY - 3.5f))
            drawCircle(Color.White, 2.6f, Offset(cx + 4.5f, npcY - 3.5f))
            drawCircle(outline, 1.3f, Offset(cx - 4.5f, npcY - 3.5f))
            drawCircle(outline, 1.3f, Offset(cx + 4.5f, npcY - 3.5f))
        }

        // Cheering Arms + Cups/Glowsticks
        val armWave = sin(timeSec * 9.5f + idx) * 4.5f
        drawLine(npc.shirtColor, Offset(cx - 9f, npcY + 15f), Offset(cx - 14f, npcY - 8f + armWave), strokeWidth = 3.6f)
        drawLine(npc.shirtColor, Offset(cx + 9f, npcY + 15f), Offset(cx + 14f, npcY - 8f - armWave), strokeWidth = 3.6f)
        if (npc.hasDrink) {
            drawRoundRect(Color(0xFFE2E8F0), Offset(cx + 11f, npcY - 13f - armWave), Size(6f, 8f), CornerRadius(1.5f, 1.5f))
            drawRect(Color(0xFFF43F5E), Offset(cx + 12f, npcY - 11f - armWave), Size(4f, 5f))
        } else {
            drawCircle(if (idx % 2 == 0) Color(0xFF00E5FF) else Color(0xFF4ADE80), 3f, Offset(cx + 14f, npcY - 9f - armWave))
        }
    }
}

private data class ClubNpcData(
    val xBase: Float,
    val speed: Float,
    val dir: Int,
    val shirtColor: Color,
    val hairColor: Color,
    val hasDrink: Boolean,
    val isCheering: Boolean,
    val hasShades: Boolean,
)
