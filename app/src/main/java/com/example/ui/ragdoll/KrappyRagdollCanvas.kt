package com.example.ui.ragdoll

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.LaRadioStation
import com.example.audio.SprayCanHaptics
import com.example.model.GraffitiCatalog
import com.example.model.GraffitiStickerCatalog
import com.example.model.KrappySave
import com.example.model.ShopItem
import com.example.model.WeatherType
import com.example.simulation.ApartmentBrick
import com.example.simulation.ApartmentFoodObject
import com.example.simulation.ApartmentLiveSim
import com.example.simulation.BrickFlightState
import com.example.simulation.DayNightCycleEngine
import com.example.simulation.DoorDashVisitState
import com.example.simulation.FireEscapeStage
import com.example.simulation.FoodObjState
import com.example.simulation.GlobalLightProperties
import com.example.simulation.HomeObjectKind
import com.example.simulation.NeighborVisitState
import com.example.simulation.NpcActorActivity
import com.example.simulation.NpcActorRole
import com.example.simulation.NpcLiveActor
import com.example.simulation.PoliceEvasionMode
import com.example.simulation.PoliceEvasionState
import com.example.simulation.PolicePursuitEngine
import com.example.simulation.PoliceScannerState
import com.example.simulation.PoliceVisitState
import com.example.simulation.ProceduralStrokeKind
import com.example.simulation.ProceduralStreetArtPiece
import com.example.simulation.RagdollPhysics
import com.example.simulation.ScannerThreatBlip
import com.example.simulation.StreetLifeSimulation
import com.example.simulation.SurvivalEngine
import com.example.ui.components.drawConsumablePixelSprite
import com.example.ui.components.parseHexColor
import com.example.ui.theme.SilkscreenFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

private data class SprayPaintParticle(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    var lifeSec: Float,
    val maxLifeSec: Float,
    val color: Color,
    val radius: Float,
)

private fun computeApartmentWorldWidth(viewportW: Float): Float =
    max(viewportW * 2.2f, 1220f)

@Composable
fun KrappyRagdollCanvas(
    save: KrappySave,
    catalog: List<ShopItem>,
    isSleeping: Boolean,
    isSittingOnChair: Boolean,
    dayCycleProgress: Float = DayNightCycleEngine.INITIAL_DAY_PROGRESS,
    speechText: String,
    speechVisible: Boolean,
    speechExpiresAtMs: Long = 0L,
    washBurstActive: Boolean,
    feedBurstActive: Boolean,
    onPokeKrappy: () -> Unit,
    onThrowKrappy: (highSpeed: Boolean) -> Unit,
    onToggleChairSit: (sit: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    policeVisit: PoliceVisitState? = null,
    doorDashVisit: DoorDashVisitState? = null,
    neighborVisit: NeighborVisitState? = null,
    doorKnockingActive: Boolean = false,
    manualDoorOpen: Boolean = false,
    onDoorTapped: () -> Unit = {},
    scannerState: PoliceScannerState = PoliceScannerState(),
    onChairPickedUp: () -> Unit = {},
    onChairDropped: () -> Unit = {},
    windowHitAtMs: Long = 0L,
    doorBreachAtMs: Long = 0L,
    isPaused: Boolean = false,
    windowCrackSpots: List<String> = emptyList(),
    boomboxPlaying: Boolean = false,
    boomboxStation: LaRadioStation = LaRadioStation.POWER_106,
    onWindowTapped: () -> Unit = {},
    onItemInteracted: (itemId: String, actorName: String?) -> Unit = { _, _ -> },
    onBoomboxTapped: () -> Unit = {},
    onBrickClatter: () -> Unit = {},
    onBrickThrownOut: (inTrash: Boolean, byKrappy: Boolean) -> Unit = { _, _ -> },
    onLooseBricksChanged: (Int) -> Unit = {},
    onRagdollPoseRelax: () -> Unit = {},
    furnitureDropSeq: Long = 0L,
    lastDroppedFurnitureId: String? = null,
    selectedFurnitureId: String? = null,
    onSelectFurniture: (String?) -> Unit = {},
    onFurnitureMoved: (itemId: String, xFrac: Float, yFrac: Float) -> Unit = { _, _, _ -> },
    isEditAptMode: Boolean = false,
    onToggleLockFurniture: (String) -> Unit = {},
    fridgeStockCount: Int = 0,
    fridgeWalkRequestSeq: Long = 0L,
    droppedFoodSeq: Long = 0L,
    droppedFoodItemId: String? = null,
    eatingItemSeq: Long = 0L,
    eatingItemId: String? = null,
    onEatDroppedFood: (itemId: String) -> Unit = {},
    onKrappyReachedFridge: () -> Unit = {},
    onFridgeTapped: () -> Unit = {},
    onStoreFoodObjectToFridgeOrBag: (itemId: String) -> Unit = {},
    policeEvasion: PoliceEvasionState = PoliceEvasionState(),
    onFireEscapeTapped: () -> Unit = {},
    onStealthStatusUpdate: (hidingObjName: String?, isBehindCover: Boolean, nearestOfficerDistPx: Float, spottedOfficerName: String?) -> Unit = { _, _, _, _ -> },
    onFireEscapePursuitSync: (PoliceEvasionState) -> Unit = {},
    onSprintBoostTapped: () -> Unit = {},
    wallArtSpots: List<ProceduralStreetArtPiece> = emptyList(),
    isTagModeActive: Boolean = false,
    activeTaggingSpotId: String? = null,
    onWallTagStroke: (spotId: String, progressDelta: Float) -> Unit = { _, _ -> },
    onSpraySound: () -> Unit = {},
    onSprayCanClack: () -> Unit = {},
    onSprayPressHaptic: () -> Unit = {},
    onSprayHoldHaptic: () -> Unit = {},
    onSprayReleaseHaptic: () -> Unit = {},
    lakersWinActive: Boolean = false,
    onTrashCanDragged: () -> Unit = {},
    onStreetEventSfx: (String) -> Unit = {},
) {
    val ragdoll = remember { RagdollPhysics() }
    val emotionSystem = remember { RagdollEmotionSystem() }
    val itemMap = remember(catalog) { catalog.associateBy { it.id } }
    val textMeasurer = rememberTextMeasurer()
    val textCache = remember { CanvasTextCache() }

    var frameTick by remember { mutableLongStateOf(0L) }
    var canvasWidth by remember { mutableLongStateOf(0L) }
    var canvasHeight by remember { mutableLongStateOf(0L) }
    var cameraScrollX by remember { mutableFloatStateOf(0f) }
    var cameraInitialized by remember { mutableStateOf(false) }
    var isPanningCamera by remember { mutableStateOf(false) }
    var doorOpenProgress by remember { mutableFloatStateOf(0f) }
    var doorSlamFxSec by remember { mutableFloatStateOf(0f) }

    val bricks = remember { mutableListOf<ApartmentBrick>() }
    var nextBrickId by remember { mutableLongStateOf(1L) }
    var krappyTargetBrickId by remember { mutableLongStateOf(-1L) }
    var krappyHeldBrickId by remember { mutableLongStateOf(-1L) }
    var krappyBrickDisposalToTrash by remember { mutableStateOf(false) }
    var krappyBrickDestX by remember { mutableFloatStateOf(0f) }
    var grabbedBrickId by remember { mutableStateOf<Long?>(null) }
    var grabBrickTarget by remember { mutableStateOf<Offset?>(null) }

    val foodObjects = remember { mutableListOf<ApartmentFoodObject>() }
    var nextFoodObjId by remember { mutableLongStateOf(1L) }
    var krappyTargetFoodId by remember { mutableLongStateOf(-1L) }
    var grabbedFoodId by remember { mutableStateOf<Long?>(null) }
    var grabFoodTarget by remember { mutableStateOf<Offset?>(null) }
    var fridgeDoorPeekSec by remember { mutableFloatStateOf(0f) }
    var krappyEatingItemId by remember { mutableStateOf<String?>(null) }
    var krappyEatingTimerSec by remember { mutableFloatStateOf(0f) }

    val liveNpcs = remember { mutableListOf<NpcLiveActor>() }
    val visitorRagdolls = remember { mutableStateMapOf<String, RagdollPhysics>() }
    var grabbedNpcRagdoll by remember { mutableStateOf<RagdollPhysics?>(null) }
    val lightToggles = remember { mutableStateMapOf<HomeObjectKind, Boolean>() }
    var smoothDayProgress by remember { mutableFloatStateOf(dayCycleProgress) }

    val latestDayCycleProgress by rememberUpdatedState(dayCycleProgress)
    val latestSleeping by rememberUpdatedState(isSleeping)
    val latestSitting by rememberUpdatedState(isSittingOnChair)
    val latestKnockedOut by rememberUpdatedState(SurvivalEngine.isKnockedOut(save))
    val latestOwnedFurnitureIds by rememberUpdatedState(save.ownedFurnitureIds.toSet())
    val latestStoredFurnitureIds by rememberUpdatedState(save.storedFurnitureIds.toSet())
    val latestLockedFurnitureIds by rememberUpdatedState(save.lockedFurnitureIds.toSet())
    val latestFurniturePositions by rememberUpdatedState(save.furniturePositions)
    val latestHappiness by rememberUpdatedState(save.happiness)
    val latestEnergy by rememberUpdatedState(save.energy)
    val latestPoliceVisit by rememberUpdatedState(policeVisit)
    val latestPoliceEvasion by rememberUpdatedState(policeEvasion)
    val latestDoorDashVisit by rememberUpdatedState(doorDashVisit)
    val latestNeighborVisit by rememberUpdatedState(neighborVisit)
    val latestManualDoorOpen by rememberUpdatedState(manualDoorOpen)
    val latestWindowCrackSpots by rememberUpdatedState(windowCrackSpots)

    val currentOnPoke by rememberUpdatedState(onPokeKrappy)
    val currentOnThrow by rememberUpdatedState(onThrowKrappy)
    val currentOnSit by rememberUpdatedState(onToggleChairSit)
    val currentOnDoorTapped by rememberUpdatedState(onDoorTapped)
    val currentOnWindowTapped by rememberUpdatedState(onWindowTapped)
    val currentOnChairPickup by rememberUpdatedState(onChairPickedUp)
    val currentOnChairDrop by rememberUpdatedState(onChairDropped)
    val currentOnItemInteracted by rememberUpdatedState(onItemInteracted)
    val currentOnBoomboxTapped by rememberUpdatedState(onBoomboxTapped)
    val currentOnBrickClatter by rememberUpdatedState(onBrickClatter)
    val currentOnBrickThrownOut by rememberUpdatedState(onBrickThrownOut)
    val currentOnLooseBricksChanged by rememberUpdatedState(onLooseBricksChanged)
    val currentOnRagdollPoseRelax by rememberUpdatedState(onRagdollPoseRelax)
    val currentOnSelectFurniture by rememberUpdatedState(onSelectFurniture)
    val currentOnFurnitureMoved by rememberUpdatedState(onFurnitureMoved)
    val latestEditAptMode by rememberUpdatedState(isEditAptMode)
    val currentOnToggleLockFurniture by rememberUpdatedState(onToggleLockFurniture)
    val currentOnEatDroppedFood by rememberUpdatedState(onEatDroppedFood)
    val currentOnKrappyReachedFridge by rememberUpdatedState(onKrappyReachedFridge)
    val currentOnFridgeTapped by rememberUpdatedState(onFridgeTapped)
    val currentOnStoreFoodObject by rememberUpdatedState(onStoreFoodObjectToFridgeOrBag)
    val currentOnFireEscapeTapped by rememberUpdatedState(onFireEscapeTapped)
    val currentOnStealthStatusUpdate by rememberUpdatedState(onStealthStatusUpdate)
    val currentOnFireEscapePursuitSync by rememberUpdatedState(onFireEscapePursuitSync)
    val currentOnSprintBoostTapped by rememberUpdatedState(onSprintBoostTapped)
    val latestWallArtSpots by rememberUpdatedState(wallArtSpots)
    val latestIsTagModeActive by rememberUpdatedState(isTagModeActive)
    val currentOnWallTagStroke by rememberUpdatedState(onWallTagStroke)
    val currentOnSpraySound by rememberUpdatedState(onSpraySound)
    val currentOnSprayCanClack by rememberUpdatedState(onSprayCanClack)
    val currentOnSprayPressHaptic by rememberUpdatedState(onSprayPressHaptic)
    val currentOnSprayHoldHaptic by rememberUpdatedState(onSprayHoldHaptic)
    val currentOnSprayReleaseHaptic by rememberUpdatedState(onSprayReleaseHaptic)
    val currentOnTrashCanDragged by rememberUpdatedState(onTrashCanDragged)
    val currentOnStreetEventSfx by rememberUpdatedState(onStreetEventSfx)

    val sprayParticles = remember { mutableListOf<SprayPaintParticle>() }
    var sprayingWallSpotId by remember { mutableStateOf<String?>(null) }
    var activeSprayWorldPos by remember { mutableStateOf<Offset?>(null) }
    var sprayDragDistanceAccum by remember { mutableFloatStateOf(0f) }
    var lastSprayClackAtMs by remember { mutableLongStateOf(0L) }
    var lastSprayHissAtMs by remember { mutableLongStateOf(0L) }
    val previouslyTaggedSpotIds = remember { mutableStateOf<Set<String>>(emptySet()) }
    val previouslyRivalSpotIds = remember { mutableStateOf<Set<String>>(emptySet()) }
    var isPressSprayingActive by remember { mutableStateOf(false) }
    var activePressSprayPos by remember { mutableStateOf<Offset?>(null) }
    var krappySprayVisualTimerSec by remember { mutableFloatStateOf(0f) }
    var krappySprayColorHex by remember { mutableStateOf("#FF1744") }

    DisposableEffect(Unit) {
        onDispose {
            isPressSprayingActive = false
            activePressSprayPos = null
            currentOnSprayReleaseHaptic()
        }
    }

    LaunchedEffect(isPaused, lakersWinActive) {
        if (isPaused) return@LaunchedEffect
        var initialized = false
        var prevFireTruck = false
        var prevWreck = false
        var prevShooting = false
        var prevCuffing = false
        var prevLakersParade = false
        var lastJamHornAtMs = 0L
        while (true) {
            val tSec = (frameTick / 1_000_000_000.0).toFloat()
            val snap = StreetLifeSimulation.computeOutsideStreetSnapshot(
                timeSec = tSec,
                lakersWinActive = lakersWinActive,
            )
            if (!initialized) {
                initialized = true
                prevFireTruck = snap.fireTruckPresent
                prevWreck = snap.wreckPresent
                prevShooting = snap.shootingActive
                prevCuffing = snap.cuffingActive
                prevLakersParade = snap.lakersParadeActive
            } else {
                if (snap.fireTruckPresent && !prevFireTruck) {
                    currentOnStreetEventSfx("FIRE_HORN")
                }
                if (snap.wreckPresent && !prevWreck) {
                    currentOnStreetEventSfx("CAR_CRASH")
                }
                if (snap.shootingActive && !prevShooting) {
                    currentOnStreetEventSfx("GUNSHOTS")
                }
                if (snap.cuffingActive && !prevCuffing) {
                    currentOnStreetEventSfx("HANDCUFF_CLICK")
                }
                if (snap.lakersParadeActive && !prevLakersParade) {
                    currentOnStreetEventSfx("LAKERS_CELEBRATION")
                }
                val nowMs = System.currentTimeMillis()
                if (snap.trafficJamActive && nowMs - lastJamHornAtMs >= 3200L) {
                    lastJamHornAtMs = nowMs
                    currentOnStreetEventSfx("CAR_HORN")
                }
                prevFireTruck = snap.fireTruckPresent
                prevWreck = snap.wreckPresent
                prevShooting = snap.shootingActive
                prevCuffing = snap.cuffingActive
                prevLakersParade = snap.lakersParadeActive
            }
            delay(250L)
        }
    }

    LaunchedEffect(isPressSprayingActive) {
        if (!isPressSprayingActive) return@LaunchedEffect
        while (isPressSprayingActive) {
            delay(SprayCanHaptics.NOZZLE_COOLDOWN_MS)
            if (!isPressSprayingActive) break
            currentOnSprayHoldHaptic()

            val pos = activePressSprayPos
            if (pos != null && latestIsTagModeActive && sprayingWallSpotId == null && canvasWidth > 0L && canvasHeight > 0L) {
                val worldW = computeApartmentWorldWidth(canvasWidth.toFloat())
                val floorY = canvasHeight.toFloat() * 0.85f
                val worldPos = Offset(pos.x + cameraScrollX, pos.y)
                val hitSpot = latestWallArtSpots.firstOrNull { piece ->
                    if (!piece.isInteractiveForSpray) return@firstOrNull false
                    val cx = worldW * piece.xFrac
                    val cy = floorY * piece.yFrac
                    Rect(
                        cx - piece.widthPx * 0.65f - 28f,
                        cy - piece.heightPx * 0.65f - 28f,
                        cx + piece.widthPx * 0.65f + 28f,
                        cy + piece.heightPx * 0.65f + 28f,
                    ).contains(worldPos)
                }
                if (hitSpot != null) {
                    val pColor = parseHexColor(hitSpot.primaryHex)
                    val sColor = parseHexColor(hitSpot.secondaryHex)
                    repeat(2) { i ->
                        val jx = ((sprayParticles.size + i) % 5 - 2) * 5f
                        val jy = ((sprayParticles.size * 3 + i) % 5 - 2) * 5f
                        sprayParticles += SprayPaintParticle(
                            x = worldPos.x + jx * 0.35f,
                            y = worldPos.y + jy * 0.35f,
                            vx = jx * 4f,
                            vy = jy * 4f + 10f,
                            lifeSec = 0.34f,
                            maxLifeSec = 0.34f,
                            color = if (i % 2 == 0) pColor else sColor,
                            radius = 2.3f + (i % 2) * 1.2f,
                        )
                    }
                    val nowMs = System.currentTimeMillis()
                    if (nowMs - lastSprayHissAtMs >= 155L) {
                        lastSprayHissAtMs = nowMs
                        currentOnSpraySound()
                    }
                    currentOnWallTagStroke(hitSpot.id, 0.055f)
                }
            }
        }
    }

    var evasionGraceSec by remember { mutableFloatStateOf(0f) }
    var stealthSyncAccum by remember { mutableFloatStateOf(0f) }
    var pursuitSyncAccum by remember { mutableFloatStateOf(0f) }
    var lastHandledEvasionMode by remember { mutableStateOf(PoliceEvasionMode.NONE) }
    var lastHandledEvasionVisitId by remember { mutableLongStateOf(0L) }
    var needsInitialCoverPick by remember { mutableStateOf(false) }
    var localPursuitState by remember { mutableStateOf(PoliceEvasionState()) }
    var lastSeenSprintBoostCount by remember { mutableStateOf(0) }

    var lastHandledDropSeq by remember { mutableLongStateOf(furnitureDropSeq) }
    var lastHandledFridgeWalkSeq by remember { mutableLongStateOf(fridgeWalkRequestSeq) }
    var lastHandledDroppedFoodSeq by remember { mutableLongStateOf(droppedFoodSeq) }
    var lastHandledEatingSeq by remember { mutableLongStateOf(eatingItemSeq) }

    var lastNpcBumpCooldownSec by remember { mutableFloatStateOf(0f) }

    var prevWindowHitAtMs by remember { mutableLongStateOf(windowHitAtMs) }
    var prevDoorBreachAtMs by remember { mutableLongStateOf(doorBreachAtMs) }
    var prevDisturbanceCount by remember { mutableLongStateOf((policeVisit?.disturbanceCount ?: 0).toLong()) }
    var prevEnergy by remember { mutableFloatStateOf(save.energy.toFloat()) }
    var prevHappiness by remember { mutableFloatStateOf(save.happiness.toFloat()) }
    var prevCoins by remember { mutableLongStateOf(save.coins) }

    LaunchedEffect(wallArtSpots) {
        val prevDone = previouslyTaggedSpotIds.value
        val nowDone = wallArtSpots.filter { it.isTagged }.map { it.id }.toSet()
        val newlyCompleted = wallArtSpots.filter { it.isTagged && it.id !in prevDone }
        previouslyTaggedSpotIds.value = nowDone

        val prevRivals = previouslyRivalSpotIds.value
        val nowRivals = wallArtSpots.filter { it.rivalGang != null }.map { it.id }.toSet()
        val newlyStolenByRival = wallArtSpots.filter { it.rivalGang != null && it.id !in prevRivals }
        previouslyRivalSpotIds.value = nowRivals

        val viewW = canvasWidth.toFloat()
        val h = canvasHeight.toFloat()
        if (viewW > 0f && h > 0f) {
            val worldW = computeApartmentWorldWidth(viewW)
            val floorY = h * 0.72f
            newlyCompleted.forEach { piece ->
                emotionSystem.spawnDamageNumber(
                    origin = Offset(worldW * piece.xFrac, floorY * piece.yFrac - 28f),
                    amountText = "+${piece.streetCredReward} CRED!",
                    color = parseHexColor(piece.primaryHex),
                )
            }
            newlyStolenByRival.forEach { piece ->
                val gang = piece.rivalGang ?: return@forEach
                emotionSystem.spawnDamageNumber(
                    origin = Offset(worldW * piece.xFrac, floorY * piece.yFrac - 28f),
                    amountText = "${gang.tagSignature} OVERPAINT!",
                    color = parseHexColor(gang.primaryHex),
                )
            }
        }
    }

    LaunchedEffect(windowHitAtMs) {
        if (windowHitAtMs > 0L && windowHitAtMs != prevWindowHitAtMs) {
            prevWindowHitAtMs = windowHitAtMs
            val viewW = canvasWidth.toFloat()
            val h = canvasHeight.toFloat()
            if (viewW > 0f && h > 0f) {
                val worldW = computeApartmentWorldWidth(viewW)
                val floorY = h * 0.72f
                val windows = computeApartmentWindows(worldW, floorY)
                val spot = parseWindowCrackSpots(latestWindowCrackSpots, save.windowCondition).lastOrNull()
                    ?: Triple(1, 0.56f, 0.44f)
                val winRect = windows[spot.first.coerceIn(0, windows.lastIndex)].rect
                val entryX = winRect.left + winRect.width * spot.second
                val entryY = winRect.top + winRect.height * spot.third
                val throwVx = (if (spot.first >= 2) -135f else 135f) + ((nextBrickId % 3L) - 1L) * 45f
                bricks += ApartmentBrick(
                    id = nextBrickId++,
                    x = entryX,
                    y = entryY,
                    vx = throwVx,
                    vy = 95f,
                    rotDeg = 22f,
                    spinVel = 360f,
                    state = BrickFlightState.FLYING_IN,
                )
                currentOnLooseBricksChanged(bricks.size)
            }
            if (ragdoll.nodes.isNotEmpty()) {
                val upgraded = save.windowBarsInstalled || save.windowReinforcedGlass
                emotionSystem.spawnDamageNumber(
                    origin = ragdoll.headTop(),
                    amountText = if (upgraded) "ARMOR BLOCKED!" else "-34 GLASS",
                    color = if (upgraded) Color(0xFF4DD0E1) else Color(0xFFFFB300),
                )
            }
        }
    }

    LaunchedEffect(doorBreachAtMs) {
        if (doorBreachAtMs > 0L && doorBreachAtMs != prevDoorBreachAtMs) {
            prevDoorBreachAtMs = doorBreachAtMs
            val viewW = canvasWidth.toFloat()
            val h = canvasHeight.toFloat()
            if (viewW > 0f && h > 0f) {
                val worldW = computeApartmentWorldWidth(viewW)
                val floorY = h * 0.72f
                emotionSystem.spawnDamageNumber(
                    origin = Offset(worldW - 62f, floorY - 258f),
                    amountText = "-35 DOOR",
                    color = Color(0xFFFF2A3C),
                )
            }
            if (ragdoll.nodes.isNotEmpty()) {
                emotionSystem.spawnDamageNumber(
                    origin = ragdoll.headTop(),
                    amountText = "-15",
                    color = Color(0xFFFF2A3C),
                )
            }
        }
    }

    LaunchedEffect(furnitureDropSeq, lastDroppedFurnitureId) {
        if (furnitureDropSeq > lastHandledDropSeq && lastDroppedFurnitureId != null) {
            lastHandledDropSeq = furnitureDropSeq
            val viewW = canvasWidth.toFloat()
            val h = canvasHeight.toFloat()
            if (viewW > 0f && h > 0f) {
                val worldW = computeApartmentWorldWidth(viewW)
                val floorY = h * 0.72f
                val stagger = ((furnitureDropSeq % 5L) - 2L) * 28f
                val dropCenterX = cameraScrollX + viewW * 0.5f + stagger
                val droppedKind = ragdoll.dropItemIntoApartment(
                    itemId = lastDroppedFurnitureId,
                    dropCenterX = dropCenterX,
                    boundsW = worldW,
                    floorY = floorY,
                )
                if (droppedKind != null) {
                    currentOnSelectFurniture(droppedKind.itemId)
                    ragdoll.objectState(droppedKind)?.let { st ->
                        val restTopY = st.wallRestY ?: (floorY - droppedKind.height)
                        currentOnFurnitureMoved(
                            droppedKind.itemId,
                            (st.centerX / worldW).coerceIn(0.01f, 0.99f),
                            (restTopY / floorY).coerceIn(0.02f, 0.99f),
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(fridgeWalkRequestSeq) {
        if (fridgeWalkRequestSeq > lastHandledFridgeWalkSeq) {
            lastHandledFridgeWalkSeq = fridgeWalkRequestSeq
            krappyTargetBrickId = -1L
            krappyTargetFoodId = -1L
            ragdoll.clearExternalWalkTarget()
            val started = ragdoll.commandKrappyWalkToFridge()
            if (!started) {
                currentOnKrappyReachedFridge()
            }
        }
    }

    LaunchedEffect(droppedFoodSeq, droppedFoodItemId) {
        if (droppedFoodSeq > lastHandledDroppedFoodSeq && !droppedFoodItemId.isNullOrBlank()) {
            lastHandledDroppedFoodSeq = droppedFoodSeq
            val viewW = canvasWidth.toFloat()
            val h = canvasHeight.toFloat()
            if (viewW > 0f && h > 0f) {
                val worldW = computeApartmentWorldWidth(viewW)
                val floorY = h * 0.72f
                val krappyGroundY = ragdoll.foregroundFloorY(h, floorY)
                val spawnX = if (ragdoll.nodes.size == 15) {
                    (ragdoll.pelvisCenter().x + 48f).coerceIn(48f, worldW - 48f)
                } else {
                    (cameraScrollX + viewW * 0.5f).coerceIn(48f, worldW - 48f)
                }
                val spawnY = (krappyGroundY - 120f).coerceAtLeast(48f)
                foodObjects += ApartmentFoodObject(
                    id = nextFoodObjId++,
                    itemId = droppedFoodItemId,
                    x = spawnX,
                    y = spawnY,
                    vx = (((droppedFoodSeq % 3L) - 1L) * 65f),
                    vy = -140f,
                    rotDeg = 12f,
                    state = FoodObjState.FLYING,
                )
            }
        }
    }

    LaunchedEffect(eatingItemSeq, eatingItemId) {
        if (eatingItemSeq > lastHandledEatingSeq && !eatingItemId.isNullOrBlank()) {
            lastHandledEatingSeq = eatingItemSeq
            krappyEatingItemId = eatingItemId
            krappyEatingTimerSec = 2.2f
            fridgeDoorPeekSec = 1.0f
            ragdoll.triggerEatAnimation(2.2f)
            if (ragdoll.nodes.isNotEmpty()) {
                val eatenItem = itemMap[eatingItemId]
                val popupText = when {
                    eatenItem != null && eatenItem.hungerBonus > 0 && eatenItem.energyBonus > 0 ->
                        "+${eatenItem.hungerBonus} HUNGER  +${eatenItem.energyBonus} NRG"
                    eatenItem != null && eatenItem.hungerBonus > 0 ->
                        "+${eatenItem.hungerBonus} HUNGER!"
                    eatenItem != null && eatenItem.energyBonus > 0 ->
                        "+${eatenItem.energyBonus} ENERGY!"
                    else -> "+HUNGER +ENERGY!"
                }
                emotionSystem.spawnDamageNumber(
                    origin = ragdoll.headTop(),
                    amountText = popupText,
                    color = Color(0xFF4ADE80),
                )
            }
        }
    }

    LaunchedEffect(save.energy, save.happiness, save.coins, policeVisit?.disturbanceCount, policeVisit?.resolved) {
        val dCount = (policeVisit?.disturbanceCount ?: 0).toLong()
        if (dCount > prevDisturbanceCount && canvasWidth > 0L && canvasHeight > 0L) {
            val worldW = computeApartmentWorldWidth(canvasWidth.toFloat())
            val floorY = canvasHeight.toFloat() * 0.85f
            emotionSystem.spawnDamageNumber(
                origin = Offset(worldW - 62f, floorY - 258f),
                amountText = "ALERT!",
                color = Color(0xFFFF2A3C),
            )
        }
        prevDisturbanceCount = dCount

        if (ragdoll.nodes.isNotEmpty()) {
            val energyDrop = prevEnergy - save.energy.toFloat()
            val moodDrop = prevHappiness - save.happiness.toFloat()
            val coinDrop = prevCoins - save.coins
            if (energyDrop >= 4.0f) {
                emotionSystem.spawnDamageNumber(
                    origin = ragdoll.headTop(),
                    amountText = "-${energyDrop.roundToInt()}",
                    color = Color(0xFFFF2A3C),
                )
            } else if (moodDrop >= 4.0f) {
                emotionSystem.spawnDamageNumber(
                    origin = ragdoll.headTop(),
                    amountText = "-${moodDrop.roundToInt()}",
                    color = Color(0xFFFF9F1C),
                )
            }
            if (coinDrop > 0L && policeVisit?.resolved == true) {
                emotionSystem.spawnDamageNumber(
                    origin = ragdoll.headTop(),
                    amountText = "-$$coinDrop",
                    color = Color(0xFFFF2A3C),
                )
            }
        }
        prevEnergy = save.energy.toFloat()
        prevHappiness = save.happiness.toFloat()
        prevCoins = save.coins
    }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        var dragTrickleFrames = 0
        while (true) {
            withFrameNanos { nanos ->
                val dtSec = if (lastNanos == 0L) {
                    0.016f
                } else {
                    ((nanos - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                }
                lastNanos = nanos
                if (lastNpcBumpCooldownSec > 0f) {
                    lastNpcBumpCooldownSec = (lastNpcBumpCooldownSec - dtSec).coerceAtLeast(0f)
                }
                if (fridgeDoorPeekSec > 0f) {
                    fridgeDoorPeekSec = (fridgeDoorPeekSec - dtSec).coerceAtLeast(0f)
                }
                if (krappyEatingTimerSec > 0f) {
                    krappyEatingTimerSec = (krappyEatingTimerSec - dtSec).coerceAtLeast(0f)
                    if (krappyEatingTimerSec == 0f) krappyEatingItemId = null
                }

                var deltaDay = latestDayCycleProgress - smoothDayProgress
                if (deltaDay < -0.5f) deltaDay += 1f
                if (deltaDay > 0.5f) deltaDay -= 1f
                val dayLerp = if (abs(deltaDay) > 0.04f) (dtSec * 6.5f).coerceAtMost(1f) else (dtSec * 2.2f).coerceAtMost(1f)
                smoothDayProgress = DayNightCycleEngine.normalizeProgress(smoothDayProgress + deltaDay * dayLerp)

                val doorShouldBeOpen = (latestPoliceVisit?.doorOpened == true) ||
                    (latestDoorDashVisit?.doorOpened == true) ||
                    (latestNeighborVisit?.doorOpened == true) ||
                    latestManualDoorOpen
                val targetDoor = if (doorShouldBeOpen) 1f else 0f
                val prevDoor = doorOpenProgress
                doorOpenProgress += (targetDoor - doorOpenProgress) * 0.14f
                if (!doorShouldBeOpen && prevDoor >= 0.14f && doorOpenProgress < 0.14f) {
                    doorSlamFxSec = 0.50f
                }
                if (doorSlamFxSec > 0f) {
                    doorSlamFxSec = (doorSlamFxSec - dtSec).coerceAtLeast(0f)
                }

                val viewW = canvasWidth.toFloat()
                val h = canvasHeight.toFloat()
                if (viewW > 0f && h > 0f) {
                    val worldW = computeApartmentWorldWidth(viewW)
                    val floorY = h * 0.72f
                    val krappyGroundY = ragdoll.foregroundFloorY(h, floorY)
                    val doorW = (worldW * 0.08f).coerceIn(72f, 96f)
                    val doorX = worldW - doorW - 14f

                    ragdoll.initIfNeeded(worldW * 0.44f, floorY, boundsH = h)
                    if (!cameraInitialized) {
                        cameraInitialized = true
                        val maxScroll = (worldW - viewW).coerceAtLeast(0f)
                        cameraScrollX = (worldW * 0.44f - viewW * 0.5f).coerceIn(0f, maxScroll)
                    } else {
                        cameraScrollX = cameraScrollX.coerceIn(0f, (worldW - viewW).coerceAtLeast(0f))
                    }

                    // Sync stealth / fire-escape mode transitions cleanly
                    val evasionSnapshot = latestPoliceEvasion
                    if (evasionSnapshot.mode != lastHandledEvasionMode ||
                        evasionSnapshot.visitId != lastHandledEvasionVisitId
                    ) {
                        lastHandledEvasionMode = evasionSnapshot.mode
                        lastHandledEvasionVisitId = evasionSnapshot.visitId
                        when (evasionSnapshot.mode) {
                            PoliceEvasionMode.HIDING_IN_APT -> {
                                evasionGraceSec = 1.25f
                                stealthSyncAccum = 0.2f
                                needsInitialCoverPick = true
                                localPursuitState = PoliceEvasionState()
                            }
                            PoliceEvasionMode.FLEEING_FIRE_ESCAPE -> {
                                ragdoll.clearStealthHide()
                                needsInitialCoverPick = false
                                localPursuitState = evasionSnapshot
                                lastSeenSprintBoostCount = evasionSnapshot.sprintBoostCount
                                pursuitSyncAccum = 0f
                                ragdoll.commandKrappyWalkTo(PolicePursuitEngine.FIRE_ESCAPE_CENTER_X)
                            }
                            PoliceEvasionMode.NONE -> {
                                ragdoll.clearStealthHide()
                                needsInitialCoverPick = false
                                localPursuitState = PoliceEvasionState()
                            }
                        }
                    }

                    if (evasionSnapshot.mode == PoliceEvasionMode.FLEEING_FIRE_ESCAPE) {
                        if (evasionSnapshot.sprintBoostCount > lastSeenSprintBoostCount) {
                            val boosts = evasionSnapshot.sprintBoostCount - lastSeenSprintBoostCount
                            lastSeenSprintBoostCount = evasionSnapshot.sprintBoostCount
                            localPursuitState = localPursuitState.copy(
                                sprintBoostTimerSec = 0.65f,
                                sprintBoostCount = localPursuitState.sprintBoostCount + boosts,
                            )
                        }
                        if (localPursuitState.fireEscapeStage == FireEscapeStage.EXITING_APT) {
                            ragdoll.commandKrappyWalkTo(PolicePursuitEngine.FIRE_ESCAPE_CENTER_X)
                        }
                    }

                    // Autonomous Krappy brick cleanup (pick up & toss out window or into trash can!)
                    val knockingOut = latestKnockedOut || latestSleeping || latestSitting || ragdoll.isGrabbed() ||
                        evasionSnapshot.mode != PoliceEvasionMode.NONE
                    if (!knockingOut) {
                        if (krappyHeldBrickId > 0L) {
                            val heldBrick = bricks.firstOrNull { it.id == krappyHeldBrickId && it.state == BrickFlightState.HELD_BY_KRAPPY }
                            if (heldBrick == null) {
                                krappyHeldBrickId = -1L
                                ragdoll.clearExternalWalkTarget()
                            } else {
                                ragdoll.commandKrappyWalkTo(krappyBrickDestX)
                                if (ragdoll.nodes.size == 15 && abs(ragdoll.pelvisCenter().x - krappyBrickDestX) < 38f) {
                                    heldBrick.state = BrickFlightState.TOSSING_OUT
                                    heldBrick.disposeToTrash = krappyBrickDisposalToTrash
                                    heldBrick.floorRestSec = 0f
                                    if (krappyBrickDisposalToTrash) {
                                        heldBrick.vx = (krappyBrickDestX - heldBrick.x) * 2.5f
                                        heldBrick.vy = -210f
                                        heldBrick.spinVel = 280f
                                    } else {
                                        heldBrick.vx = (krappyBrickDestX - heldBrick.x) * 1.4f
                                        heldBrick.vy = -560f
                                        heldBrick.spinVel = 460f
                                    }
                                    krappyHeldBrickId = -1L
                                    ragdoll.clearExternalWalkTarget()
                                    currentOnBrickThrownOut(krappyBrickDisposalToTrash, true)
                                }
                            }
                        } else {
                            if (krappyTargetBrickId <= 0L) {
                                val staleBrick = bricks.firstOrNull {
                                    it.state == BrickFlightState.ON_FLOOR && it.floorRestSec > 5.0f
                                }
                                if (staleBrick != null) {
                                    krappyTargetBrickId = staleBrick.id
                                }
                            }
                            if (krappyTargetBrickId > 0L) {
                                val targetBrick = bricks.firstOrNull {
                                    it.id == krappyTargetBrickId && it.state == BrickFlightState.ON_FLOOR
                                }
                                if (targetBrick == null) {
                                    krappyTargetBrickId = -1L
                                    ragdoll.clearExternalWalkTarget()
                                } else {
                                    ragdoll.commandKrappyWalkTo(targetBrick.x)
                                    if (ragdoll.nodes.size == 15 && abs(ragdoll.pelvisCenter().x - targetBrick.x) < 40f) {
                                        targetBrick.state = BrickFlightState.HELD_BY_KRAPPY
                                        krappyHeldBrickId = targetBrick.id
                                        krappyTargetBrickId = -1L
                                        val trashState = ragdoll.objectState(HomeObjectKind.TRASH_CAN)
                                        if (trashState != null) {
                                            krappyBrickDisposalToTrash = true
                                            krappyBrickDestX = trashState.centerX
                                        } else {
                                            krappyBrickDisposalToTrash = false
                                            val nearestWin = computeApartmentWindows(worldW, floorY)
                                                .minByOrNull { abs(it.rect.center.x - targetBrick.x) }
                                            krappyBrickDestX = nearestWin?.rect?.center?.x ?: (worldW * 0.44f)
                                        }
                                        ragdoll.commandKrappyWalkTo(krappyBrickDestX)
                                    }
                                }
                            }
                        }
                    }

                    if (krappySprayVisualTimerSec > 0f) {
                        krappySprayVisualTimerSec = (krappySprayVisualTimerSec - dtSec).coerceAtLeast(0f)
                    }
                    val isHoldingCanForStep = !latestSleeping && !latestKnockedOut && (
                        latestIsTagModeActive || sprayingWallSpotId != null || isPressSprayingActive || krappySprayVisualTimerSec > 0f
                        )
                    val sprayTargetForStep = activeSprayWorldPos
                        ?: activePressSprayPos?.let { Offset(it.x + cameraScrollX, it.y) }

                    ragdoll.step(
                        boundsW = worldW,
                        boundsH = h,
                        floorY = floorY,
                        futonRect = null,
                        isSittingOnChair = latestSitting,
                        isSleeping = latestSleeping,
                        isKnockedOut = latestKnockedOut,
                        dtSec = dtSec,
                        ownedFurnitureIds = latestOwnedFurnitureIds,
                        lifeFurnitureIds = latestOwnedFurnitureIds,
                        storedFurnitureIds = latestStoredFurnitureIds,
                        lockedFurnitureIds = latestLockedFurnitureIds,
                        savedFurniturePositions = latestFurniturePositions,
                        isHoldingSprayCan = isHoldingCanForStep,
                        sprayTargetPos = sprayTargetForStep,
                    )

                    if (needsInitialCoverPick && ragdoll.homeObjects.isNotEmpty() && ragdoll.nodes.size == 15) {
                        needsInitialCoverPick = false
                        val bestCover = PolicePursuitEngine.pickBestCoverObject(
                            krappyX = ragdoll.pelvisCenter().x,
                            homeObjects = ragdoll.homeObjects.values,
                        )
                        ragdoll.commandStealthHideBehind(bestCover?.kind)
                    }

                    if (evasionSnapshot.mode == PoliceEvasionMode.FLEEING_FIRE_ESCAPE &&
                        latestPoliceVisit?.resolved == false
                    ) {
                        val prevStage = localPursuitState.fireEscapeStage
                        val krappyX = if (ragdoll.nodes.size == 15) ragdoll.pelvisCenter().x else PolicePursuitEngine.FIRE_ESCAPE_CENTER_X
                        val nextPursuit = PolicePursuitEngine.stepFireEscapePursuit(
                            current = localPursuitState,
                            krappyX = krappyX,
                            dtSec = dtSec,
                            krappyEnergy = latestEnergy,
                        )
                        if (prevStage == FireEscapeStage.RUNNING_OUTSIDE_STREET &&
                            nextPursuit.fireEscapeStage == FireEscapeStage.RETURNING_INSIDE_DOOR
                        ) {
                            ragdoll.teleportToDoorEntrance(worldW, floorY, h)
                            ragdoll.commandKrappyWalkTo((worldW * 0.72f).coerceAtMost(doorX - 70f))
                        }
                        localPursuitState = nextPursuit
                        pursuitSyncAccum += dtSec
                        val terminal =
                            (nextPursuit.fireEscapeStage == FireEscapeStage.RETURNING_INSIDE_DOOR && nextPursuit.stageProgress >= 1f) ||
                            nextPursuit.fireEscapeStage == FireEscapeStage.CAUGHT_OUTSIDE
                        if (nextPursuit.fireEscapeStage != prevStage || terminal || pursuitSyncAccum >= 0.08f) {
                            pursuitSyncAccum = 0f
                            currentOnFireEscapePursuitSync(nextPursuit)
                        }
                    }

                    if (ragdoll.consumePoseRelaxation()) {
                        if (ragdoll.nodes.isNotEmpty()) {
                            emotionSystem.spawnDamageNumber(
                                origin = ragdoll.headTop(),
                                amountText = "RELAXED +MOOD",
                                color = Color(0xFF4ADE80),
                            )
                        }
                        currentOnRagdollPoseRelax()
                    }
                    if (ragdoll.consumeObjectClunk()) {
                        currentOnChairDrop()
                    }
                    ragdoll.consumeInteractedObject()?.let { kind ->
                        currentOnItemInteracted(kind.itemId, null)
                    }
                    if (ragdoll.consumeFridgeArrival()) {
                        fridgeDoorPeekSec = 0.85f
                        currentOnKrappyReachedFridge()
                    }
                    // Step Krappy walking to tapped floor food object -> pick up & eat!
                    if (!knockingOut && krappyTargetFoodId > 0L) {
                        val targetFood = foodObjects.firstOrNull {
                            it.id == krappyTargetFoodId && it.state == FoodObjState.ON_FLOOR
                        }
                        if (targetFood == null) {
                            krappyTargetFoodId = -1L
                            ragdoll.clearExternalWalkTarget()
                        } else {
                            ragdoll.commandKrappyWalkTo(targetFood.x)
                            if (ragdoll.nodes.size == 15 && abs(ragdoll.pelvisCenter().x - targetFood.x) < 42f) {
                                targetFood.state = FoodObjState.HELD_BY_KRAPPY
                                targetFood.restSec = 0f
                                krappyTargetFoodId = -1L
                                ragdoll.clearExternalWalkTarget()
                            }
                        }
                    }
                    val eatenFloorItemId = ApartmentLiveSim.stepFoodObjects(
                        foods = foodObjects,
                        ragdoll = ragdoll,
                        worldW = worldW,
                        floorY = krappyGroundY - 6f,
                        dtSec = dtSec,
                        grabbedFoodId = grabbedFoodId,
                        grabFoodTarget = grabFoodTarget,
                    )
                    if (eatenFloorItemId != null) {
                        if (grabbedFoodId != null) {
                            grabbedFoodId = null
                            grabFoodTarget = null
                        }
                        krappyEatingItemId = eatenFloorItemId
                        krappyEatingTimerSec = 2.1f
                        ragdoll.triggerEatAnimation(2.1f)
                        currentOnEatDroppedFood(eatenFloorItemId)
                    }
                    if (latestSitting && ragdoll.isChairThrownHard()) {
                        currentOnSit(false)
                    }
                    ragdoll.consumeImpact()?.let { (pt, strength) ->
                        val headAbove = if (ragdoll.nodes.isNotEmpty()) ragdoll.headTop() else pt
                        emotionSystem.spawnImpactBurst(
                            origin = pt,
                            strength = strength,
                            happiness = latestHappiness,
                            energy = latestEnergy,
                            damageOrigin = headAbove,
                        )
                    }

                    // Step Brick Physics inside the wide apartment
                    val windows = computeApartmentWindows(worldW, floorY)
                    val firstBrickWin = windows[1].rect
                    val trashState = ragdoll.objectState(HomeObjectKind.TRASH_CAN)
                    val prevCount = bricks.size
                    val brickEvents = ApartmentLiveSim.stepBricks(
                        bricks = bricks,
                        ragdoll = ragdoll,
                        worldW = worldW,
                        floorY = krappyGroundY - 6f,
                        winCenterX = firstBrickWin.center.x,
                        winCenterY = firstBrickWin.center.y,
                        trashCenterX = trashState?.centerX,
                        dtSec = dtSec,
                        grabbedBrickId = grabbedBrickId,
                        grabBrickTarget = grabBrickTarget,
                    )
                    if (brickEvents.clatterBrick) currentOnBrickClatter()
                    if (brickEvents.brickTossedOut) currentOnBrickThrownOut(false, false)
                    if (brickEvents.brickTrashed) currentOnBrickThrownOut(true, false)
                    if (brickEvents.brickHitKrappy && ragdoll.nodes.isNotEmpty()) {
                        emotionSystem.spawnDamageNumber(ragdoll.headTop(), "-8 BRICK", Color(0xFFFF2A3C))
                    }
                    if (bricks.size != prevCount) {
                        currentOnLooseBricksChanged(bricks.size)
                    }

                    // Sync & Step Live Indoor NPC Actors (Neighbor roaming/rearranging items, Police/SWAT/Dasher)
                    val desiredActors = mutableMapOf<String, NpcLiveActor>()
                    latestNeighborVisit?.let { n ->
                        if (n.doorOpened && !n.resolved) {
                            val key = "neighbor_${n.visitId}"
                            desiredActors[key] = NpcLiveActor(
                                actorKey = key,
                                role = NpcActorRole.NEIGHBOR,
                                displayName = n.profile.name,
                                primaryHex = n.profile.hoodieHex,
                                accentHex = n.profile.accentHex,
                                skinToneIdx = n.profile.skinToneIdx,
                                hatStyle = n.profile.hatStyle,
                                x = doorX - 18f,
                                targetX = (worldW * 0.56f).coerceIn(90f, doorX - 40f),
                            )
                        }
                    }
                    latestPoliceVisit?.let { p ->
                        if (p.doorOpened && !p.resolved) {
                            val key = "police_${p.visitId}"
                            val role = if (p.isSwatRaid) NpcActorRole.SWAT else NpcActorRole.POLICE
                            desiredActors[key] = NpcLiveActor(
                                actorKey = key,
                                role = role,
                                displayName = if (p.isSwatRaid) "SWAT" else p.officerName,
                                primaryHex = if (p.isSwatRaid) "#1A1E26" else "#142138",
                                accentHex = if (p.isSwatRaid) "#00B0FF" else "#FFD54F",
                                skinToneIdx = (p.visitId % 4L).toInt(),
                                hatStyle = if (p.isSwatRaid) "SWAT_HELMET" else "POLICE_CAP",
                                isAluotto = p.officerName.contains("ALUOTTO", ignoreCase = true),
                                x = doorX - 18f,
                                targetX = (worldW * 0.68f).coerceIn(100f, doorX - 42f),
                            )
                        }
                    }
                    latestDoorDashVisit?.let { d ->
                        if (d.doorOpened && !d.resolved) {
                            val key = "dasher_${d.deliveryId}"
                            desiredActors[key] = NpcLiveActor(
                                actorKey = key,
                                role = NpcActorRole.DASHER,
                                displayName = d.dasherName,
                                primaryHex = "#FF3D00",
                                accentHex = "#FFFFFF",
                                skinToneIdx = (d.deliveryId % 4L).toInt(),
                                hatStyle = "CAP",
                                x = doorX - 18f,
                                targetX = (doorX - 96f).coerceAtLeast(100f),
                            )
                        }
                    }

                    val isStealthHiding = latestPoliceEvasion.mode == PoliceEvasionMode.HIDING_IN_APT &&
                        latestPoliceVisit?.resolved == false
                    val isFleeingFireEscape = latestPoliceEvasion.mode == PoliceEvasionMode.FLEEING_FIRE_ESCAPE &&
                        latestPoliceVisit?.resolved == false

                    desiredActors.forEach { (key, proto) ->
                        if (liveNpcs.none { it.actorKey == key }) {
                            liveNpcs += proto
                        } else {
                            liveNpcs.firstOrNull { it.actorKey == key }?.let { existing ->
                                if (isFleeingFireEscape && (existing.role == NpcActorRole.POLICE || existing.role == NpcActorRole.SWAT)) {
                                    existing.wantsToExit = false
                                    if (ragdoll.nodes.size == 15) {
                                        existing.targetX = ragdoll.pelvisCenter().x
                                    } else {
                                        existing.targetX = PolicePursuitEngine.FIRE_ESCAPE_CENTER_X
                                    }
                                } else {
                                    existing.wantsToExit = false
                                }
                            }
                        }
                    }
                    liveNpcs.forEach { actor ->
                        if (isFleeingFireEscape && (actor.role == NpcActorRole.POLICE || actor.role == NpcActorRole.SWAT)) {
                            actor.wantsToExit = false
                            if (ragdoll.nodes.size == 15) {
                                actor.targetX = ragdoll.pelvisCenter().x
                            } else {
                                actor.targetX = PolicePursuitEngine.FIRE_ESCAPE_CENTER_X
                            }
                        }
                    }

                    if (isFleeingFireEscape && localPursuitState.fireEscapeStage == FireEscapeStage.EXITING_APT && ragdoll.nodes.size == 15) {
                        val pelvis = ragdoll.pelvisCenter()
                        val officers = liveNpcs.filter { it.role == NpcActorRole.POLICE || it.role == NpcActorRole.SWAT }
                        for (cop in officers) {
                            if (abs(pelvis.x - cop.x) < 42f) {
                                onFireEscapePursuitSync(
                                    localPursuitState.copy(
                                        fireEscapeStage = FireEscapeStage.CAUGHT_OUTSIDE,
                                        stageProgress = 0f,
                                    )
                                )
                                break
                            }
                        }
                    }

                    val npcIter = liveNpcs.listIterator()
                    while (npcIter.hasNext()) {
                        val actor = npcIter.next()
                        if (isFleeingFireEscape && (actor.role == NpcActorRole.POLICE || actor.role == NpcActorRole.SWAT) && ragdoll.nodes.size == 15) {
                            actor.targetX = ragdoll.pelvisCenter().x
                            actor.activity = NpcActorActivity.ROAMING
                        }
                        val (interactedKind, movedKind) = ApartmentLiveSim.stepNpcActor(
                            actor = actor,
                            ragdoll = ragdoll,
                            worldW = worldW,
                            floorY = floorY,
                            doorX = doorX,
                            ownedFurnitureIds = latestOwnedFurnitureIds,
                            dtSec = dtSec,
                            boundsH = h,
                            isPoliceSearchSweep = isStealthHiding,
                            isFireEscapeChase = isFleeingFireEscape,
                        )
                        (movedKind ?: interactedKind)?.let { kind ->
                            currentOnItemInteracted(kind.itemId, actor.displayName)
                        }
                        if (actor.activity == NpcActorActivity.EXITING && actor.exitProgress >= 1f) {
                            npcIter.remove()
                        }
                    }

                    // Live proximity stealth detection: cops cannot see behind objects from far away,
                    // but spot Krappy immediately once they walk near his cover!
                    if (isStealthHiding && ragdoll.nodes.size == 15) {
                        evasionGraceSec = (evasionGraceSec - dtSec).coerceAtLeast(0f)
                        val pelvis = ragdoll.pelvisCenter()
                        val coverObj = PolicePursuitEngine.findCoveringObject(
                            krappyX = pelvis.x,
                            krappyPelvisY = pelvis.y,
                            floorY = krappyGroundY,
                            homeObjects = ragdoll.homeObjects.values,
                        )
                        val isBehindCover = coverObj != null && (ragdoll.isActivelyCrouchedInStealth || !ragdoll.isGrabbed())
                        val hiddenKind = if (isBehindCover) coverObj?.kind else null

                        var nearestDist = Float.MAX_VALUE
                        var spottedBy: String? = null
                        val officers = liveNpcs.filter {
                            it.role == NpcActorRole.POLICE || it.role == NpcActorRole.SWAT
                        }
                        for (cop in officers) {
                            if (cop.x > doorX - 38f) continue
                            val dist = abs(pelvis.x - cop.x)
                            if (dist < nearestDist) nearestDist = dist
                            if (evasionGraceSec <= 0f && PolicePursuitEngine.canOfficerSeeKrappy(
                                    officerX = cop.x,
                                    officerFacing = cop.facingDir,
                                    krappyX = pelvis.x,
                                    krappyPelvisY = pelvis.y,
                                    floorY = krappyGroundY,
                                    hiddenBehind = hiddenKind,
                                )
                            ) {
                                spottedBy = cop.displayName
                                break
                            }
                        }

                        stealthSyncAccum += dtSec
                        if (spottedBy != null || stealthSyncAccum >= 0.14f) {
                            stealthSyncAccum = 0f
                            val coverLabel = coverObj?.kind?.itemId?.let { id ->
                                itemMap[id]?.name?.uppercase()
                            } ?: coverObj?.kind?.name?.replace('_', ' ')
                            currentOnStealthStatusUpdate(
                                coverLabel,
                                hiddenKind != null,
                                nearestDist,
                                spottedBy,
                            )
                            if (spottedBy != null) {
                                emotionSystem.spawnDamageNumber(
                                    origin = ragdoll.headTop(),
                                    amountText = "! SPOTTED !",
                                    color = Color(0xFFFF2A3C),
                                )
                            }
                        }
                    }

                    // Step active doorway visitor as a live 15-node RagdollPhysics rig too
                    val simTimeSec = (nanos / 1_000_000_000.0).toFloat()
                    val activeDoorVisitorKey = when {
                        liveNpcs.isNotEmpty() || doorOpenProgress <= 0.2f -> null
                        latestPoliceVisit != null -> "door_police_${latestPoliceVisit!!.visitId}"
                        latestDoorDashVisit != null -> "door_dasher_${latestDoorDashVisit!!.deliveryId}"
                        latestNeighborVisit != null -> "door_neighbor_${latestNeighborVisit!!.visitId}"
                        else -> null
                    }
                    visitorRagdolls.keys.toList().forEach { key ->
                        if (key != activeDoorVisitorKey) visitorRagdolls.remove(key)
                    }
                    if (activeDoorVisitorKey != null) {
                        val doorVisitorX = worldW - 62f + (1f - doorOpenProgress) * 26f
                        val vRagdoll = visitorRagdolls.getOrPut(activeDoorVisitorKey) { RagdollPhysics() }
                        vRagdoll.stepAsNpcRagdoll(
                            boundsW = worldW,
                            boundsH = h,
                            floorY = floorY,
                            targetX = doorVisitorX,
                            facingDir = -1f,
                            isMoving = doorOpenProgress < 0.90f,
                            walkPhase = simTimeSec * 6f,
                            isSwatRam = latestPoliceVisit?.isSwatRaid == true,
                            isHoldingBag = latestPoliceVisit == null && latestDoorDashVisit != null,
                            isWaving = latestPoliceVisit == null && latestDoorDashVisit == null && latestNeighborVisit != null,
                            dtSec = dtSec,
                        )
                    }

                    // Ragdoll-to-ragdoll bump & knock impulse when throwing Krappy into NPCs
                    if (ragdoll.nodes.size == 15) {
                        val spd = ragdoll.currentSpeed()
                        val krappyPelvis = ragdoll.pelvisCenter()
                        val hitNpcRagdoll = liveNpcs.firstOrNull {
                            it.ragdoll.nodes.size == 15 && abs(krappyPelvis.x - it.ragdoll.pelvisCenter().x) < 68f
                        }?.ragdoll ?: activeDoorVisitorKey?.let { key ->
                            visitorRagdolls[key]?.takeIf {
                                it.nodes.size == 15 && abs(krappyPelvis.x - it.pelvisCenter().x) < 68f
                            }
                        }
                        if (hitNpcRagdoll != null && spd > 7.5f && lastNpcBumpCooldownSec <= 0f) {
                            lastNpcBumpCooldownSec = 0.45f
                            hitNpcRagdoll.pokeAt(krappyPelvis.x, krappyPelvis.y)
                            val npcDmg = (spd * 0.65f).roundToInt().coerceIn(3, 18)
                            emotionSystem.spawnDamageNumber(
                                origin = hitNpcRagdoll.headTop(),
                                amountText = "-$npcDmg",
                                color = Color(0xFFFF2A3C),
                            )
                        }
                    }

                    if (ragdoll.isGrabbed()) {
                        dragTrickleFrames++
                        if (dragTrickleFrames >= 9) {
                            dragTrickleFrames = 0
                            emotionSystem.spawnDragTrickle(ragdoll.headCenter(), latestHappiness, latestEnergy)
                        }
                    } else {
                        dragTrickleFrames = 0
                    }
                }
                emotionSystem.step(dtSec)
                if (sprayParticles.isNotEmpty()) {
                    val iter = sprayParticles.iterator()
                    while (iter.hasNext()) {
                        val p = iter.next()
                        p.lifeSec -= dtSec
                        if (p.lifeSec <= 0f) {
                            iter.remove()
                        } else {
                            p.x += p.vx * dtSec
                            p.y += p.vy * dtSec
                        }
                    }
                }
                if (viewW > 0f && ragdoll.nodes.isNotEmpty()) {
                    val worldW = computeApartmentWorldWidth(viewW)
                    val maxScroll = (worldW - viewW).coerceAtLeast(0f)
                    val focusX = if (latestPoliceEvasion.mode == PoliceEvasionMode.FLEEING_FIRE_ESCAPE) {
                        when (localPursuitState.fireEscapeStage) {
                            FireEscapeStage.EXITING_APT -> ragdoll.pelvisCenter().x
                            FireEscapeStage.DESCENDING_ESCAPE -> PolicePursuitEngine.FIRE_ESCAPE_CENTER_X
                            FireEscapeStage.RUNNING_OUTSIDE_STREET,
                            FireEscapeStage.CAUGHT_OUTSIDE -> worldW * localPursuitState.outsideRunnerXNorm
                            FireEscapeStage.RETURNING_INSIDE_DOOR -> ragdoll.pelvisCenter().x
                        }
                    } else {
                        ragdoll.pelvisCenter().x
                    }
                    val targetScrollX = (focusX - viewW * 0.5f).coerceIn(0f, maxScroll)
                    if (!isPanningCamera) {
                        val followRate = if (latestPoliceEvasion.mode == PoliceEvasionMode.FLEEING_FIRE_ESCAPE) 0.18f else 0.12f
                        cameraScrollX = (cameraScrollX + (targetScrollX - cameraScrollX) * followRate).coerceIn(0f, maxScroll)
                    }
                }
                frameTick = nanos
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                canvasWidth = sz.width.toLong()
                canvasHeight = sz.height.toLong()
            }
            .testTag("krappy_ragdoll_arena")
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val viewW = size.width.toFloat()
                        val worldW = computeApartmentWorldWidth(viewW)
                        val floorY = size.height * 0.85f
                        val worldDown = Offset(down.position.x + cameraScrollX, down.position.y)

                        val hitWallArtPiece = latestWallArtSpots.firstOrNull { piece ->
                            if (!piece.isInteractiveForSpray) return@firstOrNull false
                            val cx = worldW * piece.xFrac
                            val cy = floorY * piece.yFrac
                            val tol = if (latestIsTagModeActive) 34f else 18f
                            Rect(
                                cx - piece.widthPx * 0.65f - tol,
                                cy - piece.heightPx * 0.65f - tol,
                                cx + piece.widthPx * 0.65f + tol,
                                cy + piece.heightPx * 0.65f + tol,
                            ).contains(worldDown)
                        }
                        val onWallArt = hitWallArtPiece != null

                        val isTaggingPress = onWallArt || latestIsTagModeActive
                        if (isTaggingPress) {
                            isPressSprayingActive = true
                            activePressSprayPos = down.position
                            krappySprayVisualTimerSec = 0.55f
                            hitWallArtPiece?.let { krappySprayColorHex = it.primaryHex }
                            currentOnSprayPressHaptic()
                            val downNowMs = System.currentTimeMillis()
                            if (downNowMs - lastSprayClackAtMs >= 160L) {
                                lastSprayClackAtMs = downNowMs
                                currentOnSprayCanClack()
                            }
                            if (onWallArt && downNowMs - lastSprayHissAtMs >= 155L) {
                                lastSprayHissAtMs = downNowMs
                                currentOnSpraySound()
                            }
                        }

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val activePointer = event.changes.firstOrNull { it.pressed } ?: break
                                if (isPressSprayingActive) {
                                    activePressSprayPos = activePointer.position
                                    val holdNowMs = System.currentTimeMillis()
                                    if (onWallArt && holdNowMs - lastSprayHissAtMs >= 165L) {
                                        lastSprayHissAtMs = holdNowMs
                                        currentOnSpraySound()
                                    }
                                }
                            }
                        } finally {
                            if (isPressSprayingActive) {
                                isPressSprayingActive = false
                                activePressSprayPos = null
                                currentOnSprayReleaseHaptic()
                            }
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val viewW = size.width.toFloat()
                    val worldW = computeApartmentWorldWidth(viewW)
                    val floorY = size.height * 0.85f
                    val worldPos = Offset(pos.x + cameraScrollX, pos.y)

                    if (latestPoliceEvasion.mode == PoliceEvasionMode.FLEEING_FIRE_ESCAPE &&
                        localPursuitState.fireEscapeStage == FireEscapeStage.RUNNING_OUTSIDE_STREET
                    ) {
                        currentOnSprintBoostTapped()
                        return@detectTapGestures
                    }

                    // 0. Tap a physical food/drink object on the floor -> Krappy walks over and eats it!
                    val tappedFood = foodObjects.firstOrNull {
                        it.state == FoodObjState.ON_FLOOR &&
                            hypot(it.x - worldPos.x, it.y - worldPos.y) < 38f
                    }
                    if (tappedFood != null) {
                        krappyTargetFoodId = tappedFood.id
                        ragdoll.commandKrappyWalkTo(tappedFood.x)
                        return@detectTapGestures
                    }

                    // 1. Tap a loose brick -> command Krappy to walk over, pick it up, and throw/trash it!
                    val tappedBrick = bricks.firstOrNull {
                        it.state == BrickFlightState.ON_FLOOR &&
                            hypot(it.x - worldPos.x, it.y - worldPos.y) < 38f
                    }
                    if (tappedBrick != null) {
                        krappyTargetBrickId = tappedBrick.id
                        ragdoll.commandKrappyWalkTo(tappedBrick.x)
                        return@detectTapGestures
                    }

                    // 1b. Tap the Left-Side Fire Escape hatch/ladder to flee cops or check exit!
                    if (PolicePursuitEngine.fireEscapeRect(floorY).inflate(14f).contains(worldPos)) {
                        currentOnSelectFurniture(null)
                        if (latestPoliceVisit != null && !latestPoliceVisit!!.resolved) {
                            emotionSystem.spawnDamageNumber(
                                origin = Offset(PolicePursuitEngine.FIRE_ESCAPE_CENTER_X, floorY * 0.25f),
                                amountText = "FIRE ESCAPE!",
                                color = Color(0xFF00E676),
                            )
                        }
                        currentOnFireEscapeTapped()
                        return@detectTapGestures
                    }

                    // 2. Poke Krappy or live NPC ragdolls
                    if (ragdoll.pokeAt(worldPos.x, worldPos.y)) {
                        currentOnSelectFurniture(null)
                        emotionSystem.spawnPokeBurst(ragdoll.headTop(), latestHappiness, latestEnergy)
                        currentOnPoke()
                        return@detectTapGestures
                    }
                    val pokedNpcRagdoll = liveNpcs.firstOrNull { it.ragdoll.pokeAt(worldPos.x, worldPos.y) }?.ragdoll
                        ?: visitorRagdolls.values.firstOrNull { it.pokeAt(worldPos.x, worldPos.y) }
                    if (pokedNpcRagdoll != null) {
                        currentOnSelectFurniture(null)
                        emotionSystem.spawnPokeBurst(pokedNpcRagdoll.headTop(), latestHappiness, latestEnergy)
                        return@detectTapGestures
                    }

                    // 3. Door interaction
                    val doorW = (worldW * 0.08f).coerceIn(72f, 96f)
                    val doorH = (floorY * 0.78f).coerceIn(225f, 295f)
                    val doorX = worldW - doorW - 14f
                    val doorY = floorY - doorH
                    val doorRect = Rect(doorX - 10f, doorY, worldW, floorY)
                    if (doorRect.contains(worldPos)) {
                        currentOnSelectFurniture(null)
                        currentOnDoorTapped()
                        return@detectTapGestures
                    }

                    // 4. Furniture & Electronics interactive tap (foreground in front of walls & windows)
                    val objKind = ragdoll.findObjectAt(
                        worldPos.x,
                        worldPos.y,
                        worldW,
                        floorY,
                        latestOwnedFurnitureIds,
                        latestStoredFurnitureIds,
                    )
                    if (objKind != null) {
                        currentOnSelectFurniture(objKind.itemId)
                        if (latestEditAptMode) {
                            val wasLocked = objKind.itemId in latestLockedFurnitureIds || ragdoll.isObjectLocked(objKind)
                            currentOnToggleLockFurniture(objKind.itemId)
                            ragdoll.objectState(objKind)?.let { st ->
                                st.bounceY = 6f
                                emotionSystem.spawnDamageNumber(
                                    origin = Offset(st.centerX, st.topY - 8f),
                                    amountText = if (wasLocked) "UNLOCKED" else "LOCKED",
                                    color = if (wasLocked) Color(0xFF4ADE80) else Color(0xFF00E5FF),
                                )
                            }
                            return@detectTapGestures
                        }
                        if (latestPoliceEvasion.mode == PoliceEvasionMode.HIDING_IN_APT &&
                            PolicePursuitEngine.isConcealingCover(objKind)
                        ) {
                            ragdoll.commandStealthHideBehind(objKind)
                            ragdoll.objectState(objKind)?.let { st ->
                                st.bounceY = 4f
                                emotionSystem.spawnDamageNumber(
                                    origin = Offset(st.centerX, st.topY - 10f),
                                    amountText = "HIDE HERE",
                                    color = Color(0xFF4ADE80),
                                )
                            }
                            return@detectTapGestures
                        }
                        when (objKind) {
                            HomeObjectKind.CHAIR -> currentOnSit(!latestSitting)
                            HomeObjectKind.MINI_FRIDGE -> {
                                ragdoll.objectState(objKind)?.let { it.bounceY = 5f }
                                currentOnFridgeTapped()
                            }
                            HomeObjectKind.BOOMBOX -> {
                                ragdoll.objectState(objKind)?.let { it.bounceY = 6f }
                                currentOnBoomboxTapped()
                            }
                            HomeObjectKind.FLOOR_LAMP,
                            HomeObjectKind.CRATE_LAMP,
                            HomeObjectKind.LAVA_LAMP,
                            HomeObjectKind.NEON_SIGN,
                            HomeObjectKind.NEON_CLOCK -> {
                                val nextLit = !(lightToggles[objKind] ?: true)
                                lightToggles[objKind] = nextLit
                                currentOnItemInteracted(objKind.itemId, null)
                            }
                            else -> {
                                ragdoll.objectState(objKind)?.let { it.bounceY = 5f }
                                currentOnItemInteracted(objKind.itemId, null)
                            }
                        }
                        return@detectTapGestures
                    }

                    // 5. Tap an untagged, rival-painted, or fading procedural street art spot on the apartment wall
                    val tappedWallArt = latestWallArtSpots.firstOrNull { piece ->
                        if (!piece.isInteractiveForSpray) return@firstOrNull false
                        val cx = worldW * piece.xFrac
                        val cy = floorY * piece.yFrac
                        val hitRect = Rect(
                            left = cx - piece.widthPx * 0.65f,
                            top = cy - piece.heightPx * 0.65f,
                            right = cx + piece.widthPx * 0.65f,
                            bottom = cy + piece.heightPx * 0.65f,
                        )
                        hitRect.contains(worldPos)
                    }
                    if (tappedWallArt != null) {
                        currentOnSelectFurniture(null)
                        val pColor = parseHexColor(tappedWallArt.primaryHex)
                        val sColor = parseHexColor(tappedWallArt.secondaryHex)
                        repeat(14) { idx ->
                            val ang = (idx / 14f) * (2f * PI.toFloat())
                            val spd = 22f + (idx % 4) * 14f
                            sprayParticles += SprayPaintParticle(
                                x = worldPos.x,
                                y = worldPos.y,
                                vx = cos(ang) * spd,
                                vy = sin(ang) * spd + 8f,
                                lifeSec = 0.42f,
                                maxLifeSec = 0.42f,
                                color = if (idx % 2 == 0) pColor else sColor,
                                radius = 2.6f + (idx % 3) * 1.3f,
                            )
                        }
                        krappySprayVisualTimerSec = 0.65f
                        krappySprayColorHex = tappedWallArt.primaryHex
                        currentOnSprayCanClack()
                        currentOnSpraySound()
                        currentOnWallTagStroke(tappedWallArt.id, 0.22f)
                        return@detectTapGestures
                    }

                    // 6. Direct tap on any of the 3 apartment windows (only when pressing window itself)
                    val winHit = computeApartmentWindows(worldW, floorY).any { it.rect.contains(worldPos) }
                    if (winHit) {
                        currentOnSelectFurniture(null)
                        currentOnWindowTapped()
                    } else {
                        currentOnSelectFurniture(null)
                    }
                }
            }
            .pointerInput(Unit) {
                val velocityTracker = VelocityTracker()
                detectDragGestures(
                    onDragStart = { startOffset ->
                        velocityTracker.resetTracking()
                        isPanningCamera = false
                        val viewW = size.width.toFloat()
                        val worldW = computeApartmentWorldWidth(viewW)
                        val floorY = size.height * 0.85f
                        val worldStart = Offset(startOffset.x + cameraScrollX, startOffset.y)

                        // Priority 0: Grab physical food/drink object to feed Krappy or stow in Fridge
                        val nearFood = foodObjects.firstOrNull {
                            (it.state == FoodObjState.ON_FLOOR || it.state == FoodObjState.FLYING) &&
                                hypot(it.x - worldStart.x, it.y - worldStart.y) < 42f
                        }
                        if (nearFood != null) {
                            nearFood.state = FoodObjState.HELD_BY_PLAYER
                            grabbedFoodId = nearFood.id
                            grabFoodTarget = worldStart
                            velocityTracker.addPosition(0L, startOffset)
                            return@detectDragGestures
                        }

                        // Priority 1: Grab loose brick to flick out window / trash
                        val nearBrick = bricks.firstOrNull {
                            (it.state == BrickFlightState.ON_FLOOR || it.state == BrickFlightState.FLYING_IN) &&
                                hypot(it.x - worldStart.x, it.y - worldStart.y) < 42f
                        }
                        if (nearBrick != null) {
                            nearBrick.state = BrickFlightState.HELD_BY_PLAYER
                            grabbedBrickId = nearBrick.id
                            grabBrickTarget = worldStart
                            velocityTracker.addPosition(0L, startOffset)
                            return@detectDragGestures
                        }

                        // Priority 2: Grab unlocked apartment object or Krappy
                        val objKind = ragdoll.findObjectAt(
                            worldStart.x,
                            worldStart.y,
                            worldW,
                            floorY,
                            latestOwnedFurnitureIds,
                            latestStoredFurnitureIds,
                        )
                        val objLocked = objKind != null && ragdoll.isObjectLocked(objKind)
                        val objDist = objKind?.let { ragdoll.distanceToObject(it, worldStart.x, worldStart.y) } ?: Float.MAX_VALUE
                        val krappyDist = ragdoll.distanceToKrappyTorso(worldStart.x, worldStart.y)

                        val shouldGrabObject = objKind != null && !objLocked && (
                            (objKind == HomeObjectKind.CHAIR && (
                                (!latestSitting && (objDist < krappyDist || krappyDist > 66f)) ||
                                    (latestSitting && worldStart.y > ragdoll.pelvisCenter().y + 8f && krappyDist > 50f)
                                )) ||
                                (objKind != HomeObjectKind.CHAIR && objDist < krappyDist)
                            )

                        if (shouldGrabObject && ragdoll.grabObjectAt(
                                worldStart.x,
                                worldStart.y,
                                worldW,
                                floorY,
                                latestOwnedFurnitureIds,
                                latestStoredFurnitureIds,
                            ) != null
                        ) {
                            currentOnSelectFurniture(objKind.itemId)
                            velocityTracker.addPosition(0L, startOffset)
                            currentOnChairPickup()
                        } else if (ragdoll.grabNearest(worldStart.x, worldStart.y, maxDist = 105f)) {
                            ragdoll.clearStealthHide()
                            velocityTracker.addPosition(0L, startOffset)
                            emotionSystem.spawnDragTrickle(ragdoll.headCenter(), latestHappiness, latestEnergy)
                        } else {
                            val hitNpc = liveNpcs.firstOrNull { it.ragdoll.grabNearest(worldStart.x, worldStart.y, maxDist = 105f) }?.ragdoll
                                ?: visitorRagdolls.values.firstOrNull { it.grabNearest(worldStart.x, worldStart.y, maxDist = 105f) }
                            if (hitNpc != null) {
                                grabbedNpcRagdoll = hitNpc
                                velocityTracker.addPosition(0L, startOffset)
                                emotionSystem.spawnDragTrickle(hitNpc.headCenter(), latestHappiness, latestEnergy)
                            } else {
                                val wallArtHit = latestWallArtSpots.firstOrNull { piece ->
                                    if (!piece.isInteractiveForSpray) return@firstOrNull false
                                    val cx = worldW * piece.xFrac
                                    val cy = floorY * piece.yFrac
                                    val tol = if (latestIsTagModeActive) 34f else 18f
                                    Rect(
                                        cx - piece.widthPx * 0.55f - tol,
                                        cy - piece.heightPx * 0.55f - tol,
                                        cx + piece.widthPx * 0.55f + tol,
                                        cy + piece.heightPx * 0.55f + tol,
                                    ).contains(worldStart)
                                }
                                if (wallArtHit != null) {
                                    sprayingWallSpotId = wallArtHit.id
                                    activeSprayWorldPos = worldStart
                                    sprayDragDistanceAccum = 0f
                                    val nowMs = System.currentTimeMillis()
                                    lastSprayClackAtMs = nowMs
                                    lastSprayHissAtMs = nowMs
                                    currentOnSprayCanClack()
                                    currentOnSpraySound()
                                    currentOnWallTagStroke(wallArtHit.id, 0.12f)
                                } else {
                                    if (objLocked && objKind != null) {
                                        currentOnSelectFurniture(objKind.itemId)
                                    }
                                    // Priority 3: Horizontal room pan
                                    isPanningCamera = true
                                }
                            }
                        }
                    },
                    onDrag = { change, dragAmount ->
                        val viewW = size.width.toFloat()
                        val worldW = computeApartmentWorldWidth(viewW)
                        val floorY = size.height * 0.85f
                        val maxScroll = (worldW - viewW).coerceAtLeast(0f)

                        if (isPanningCamera) {
                            change.consume()
                            cameraScrollX = (cameraScrollX - dragAmount.x).coerceIn(0f, maxScroll)
                            return@detectDragGestures
                        }

                        // Edge auto-scroll while dragging Krappy, furniture, or a brick across the wide studio
                        val edgePad = 56f
                        if (change.position.x < edgePad) {
                            cameraScrollX = (cameraScrollX - 11f).coerceIn(0f, maxScroll)
                        } else if (change.position.x > viewW - edgePad) {
                            cameraScrollX = (cameraScrollX + 11f).coerceIn(0f, maxScroll)
                        }
                        val worldPos = Offset(change.position.x + cameraScrollX, change.position.y)

                        when {
                            sprayingWallSpotId != null -> {
                                change.consume()
                                val spotId = sprayingWallSpotId!!
                                activeSprayWorldPos = worldPos
                                val spot = latestWallArtSpots.firstOrNull { it.id == spotId }
                                if (spot != null && spot.isInteractiveForSpray) {
                                    val pColor = parseHexColor(spot.primaryHex)
                                    val sColor = parseHexColor(spot.secondaryHex)
                                    repeat(3) { i ->
                                        val jx = ((sprayParticles.size + i) % 5 - 2) * 5.5f
                                        val jy = ((sprayParticles.size * 3 + i) % 5 - 2) * 5.5f
                                        sprayParticles += SprayPaintParticle(
                                            x = worldPos.x + jx * 0.4f,
                                            y = worldPos.y + jy * 0.4f,
                                            vx = jx * 4.5f,
                                            vy = jy * 4.5f + 12f,
                                            lifeSec = 0.36f,
                                            maxLifeSec = 0.36f,
                                            color = if (i % 2 == 0) pColor else sColor,
                                            radius = 2.4f + (i % 2) * 1.4f,
                                        )
                                    }
                                    val nowMs = System.currentTimeMillis()
                                    if (nowMs - lastSprayHissAtMs >= 155L) {
                                        lastSprayHissAtMs = nowMs
                                        currentOnSpraySound()
                                    }
                                    if (nowMs - lastSprayClackAtMs >= 320L) {
                                        lastSprayClackAtMs = nowMs
                                        currentOnSprayCanClack()
                                    }
                                    sprayDragDistanceAccum += hypot(dragAmount.x, dragAmount.y)
                                    if (sprayDragDistanceAccum >= 16f) {
                                        sprayDragDistanceAccum = 0f
                                        currentOnWallTagStroke(spotId, 0.14f)
                                    }
                                }
                            }
                            grabbedFoodId != null -> {
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                grabFoodTarget = worldPos
                            }
                            grabbedBrickId != null -> {
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                grabBrickTarget = worldPos
                            }
                            ragdoll.grabbedObjectKind != null -> {
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                if (ragdoll.grabbedObjectKind == HomeObjectKind.TRASH_CAN &&
                                    hypot(dragAmount.x, dragAmount.y) > 0.5f
                                ) {
                                    currentOnTrashCanDragged()
                                }
                                ragdoll.moveObjectGrab(worldPos.x, worldPos.y, worldW, floorY)
                            }
                            ragdoll.isGrabbed() -> {
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                ragdoll.moveGrab(worldPos.x, worldPos.y)
                            }
                            grabbedNpcRagdoll != null -> {
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                grabbedNpcRagdoll?.moveGrab(worldPos.x, worldPos.y)
                            }
                        }
                    },
                    onDragEnd = {
                        if (sprayingWallSpotId != null) {
                            sprayingWallSpotId = null
                            activeSprayWorldPos = null
                            sprayDragDistanceAccum = 0f
                            currentOnSprayReleaseHaptic()
                            return@detectDragGestures
                        }
                        if (isPanningCamera) {
                            isPanningCamera = false
                            return@detectDragGestures
                        }
                        val viewW = size.width.toFloat()
                        val worldW = computeApartmentWorldWidth(viewW)
                        val floorY = size.height * 0.85f

                        if (grabbedFoodId != null) {
                            val fId = grabbedFoodId
                            val food = foodObjects.firstOrNull { it.id == fId }
                            val vel = velocityTracker.calculateVelocity()
                            grabbedFoodId = null
                            grabFoodTarget = null
                            if (food != null) {
                                val fridgeSt = ragdoll.objectState(HomeObjectKind.MINI_FRIDGE)
                                val nearFridge = fridgeSt != null &&
                                    abs(food.x - fridgeSt.centerX) < (HomeObjectKind.MINI_FRIDGE.halfW + 24f) &&
                                    food.y >= fridgeSt.topY - 12f
                                if (nearFridge) {
                                    foodObjects.removeAll { it.id == fId }
                                    currentOnStoreFoodObject(food.itemId)
                                } else {
                                    food.state = FoodObjState.FLYING
                                    food.vx = (vel.x * 0.42f).coerceIn(-400f, 400f)
                                    food.vy = (vel.y * 0.42f).coerceIn(-400f, 400f)
                                }
                            }
                        } else if (grabbedBrickId != null) {
                            val bId = grabbedBrickId
                            val b = bricks.firstOrNull { it.id == bId }
                            val vel = velocityTracker.calculateVelocity()
                            grabbedBrickId = null
                            grabBrickTarget = null
                            if (b != null) {
                                val trashSt = ragdoll.objectState(HomeObjectKind.TRASH_CAN)
                                val nearTrash = trashSt != null && hypot(b.x - trashSt.centerX, b.y - trashSt.topY) < 75f
                                val nearWindow = computeApartmentWindows(worldW, floorY).any { it.rect.inflate(28f).contains(Offset(b.x, b.y)) }
                                val flickedOut = vel.y < -360f || nearTrash || nearWindow
                                if (flickedOut) {
                                    b.state = BrickFlightState.TOSSING_OUT
                                    b.disposeToTrash = nearTrash
                                    b.floorRestSec = 0f
                                    b.vx = (vel.x * 0.45f).coerceIn(-450f, 450f)
                                    b.vy = if (nearTrash) -180f else -520f
                                    b.spinVel = 440f
                                } else {
                                    b.state = BrickFlightState.FLYING_IN
                                    b.vx = (vel.x * 0.45f).coerceIn(-450f, 450f)
                                    b.vy = (vel.y * 0.45f).coerceIn(-450f, 450f)
                                    b.spinVel = b.vx * 0.8f
                                }
                            }
                        } else if (ragdoll.grabbedObjectKind != null) {
                            val kind = ragdoll.grabbedObjectKind!!
                            val vel = velocityTracker.calculateVelocity()
                            ragdoll.releaseObjectGrab(vel.x, vel.y)
                            ragdoll.objectState(kind)?.let { st ->
                                val savedTopY = if (kind.wallMounted) {
                                    st.topY
                                } else {
                                    floorY - kind.height
                                }
                                currentOnFurnitureMoved(
                                    kind.itemId,
                                    (st.centerX / worldW).coerceIn(0.01f, 0.99f),
                                    (savedTopY / floorY).coerceIn(0.02f, 0.99f),
                                )
                            }
                        } else if (ragdoll.isGrabbed()) {
                            val vel = velocityTracker.calculateVelocity()
                            ragdoll.releaseGrab(vel.x, vel.y)
                            val chairRect = ragdoll.currentChairSeatRect(worldW, floorY)
                            val pelvis = ragdoll.pelvisCenter()
                            val krappyFloorY = ragdoll.foregroundFloorY(size.height.toFloat(), floorY)
                            val speed = hypot(vel.x, vel.y)
                            if (latestPoliceEvasion.mode == PoliceEvasionMode.HIDING_IN_APT) {
                                val cover = PolicePursuitEngine.findCoveringObject(
                                    krappyX = pelvis.x,
                                    krappyPelvisY = pelvis.y,
                                    floorY = krappyFloorY,
                                    homeObjects = ragdoll.homeObjects.values,
                                )
                                if (cover != null) {
                                    ragdoll.commandStealthHideBehind(cover.kind)
                                }
                            }
                            if (chairRect.inflate(48f).contains(pelvis) && speed < 650f) {
                                currentOnSit(true)
                            } else if (speed > 450f) {
                                val highSpeed = speed > 1350f
                                emotionSystem.spawnThrowBurst(
                                    origin = ragdoll.headTop(),
                                    happiness = latestHappiness,
                                    energy = latestEnergy,
                                    highSpeed = highSpeed,
                                )
                                currentOnThrow(highSpeed)
                            }
                        } else if (grabbedNpcRagdoll != null) {
                            val vel = velocityTracker.calculateVelocity()
                            grabbedNpcRagdoll?.releaseGrab(vel.x, vel.y)
                            grabbedNpcRagdoll = null
                        }
                    },
                    onDragCancel = {
                        val wasSprayingWall = sprayingWallSpotId != null
                        sprayingWallSpotId = null
                        activeSprayWorldPos = null
                        sprayDragDistanceAccum = 0f
                        if (wasSprayingWall) {
                            currentOnSprayReleaseHaptic()
                        }
                        isPanningCamera = false
                        grabbedFoodId?.let { id ->
                            foodObjects.firstOrNull { it.id == id }?.state = FoodObjState.FLYING
                        }
                        grabbedFoodId = null
                        grabFoodTarget = null
                        grabbedBrickId?.let { id ->
                            bricks.firstOrNull { it.id == id }?.state = BrickFlightState.FLYING_IN
                        }
                        grabbedBrickId = null
                        grabBrickTarget = null
                        if (ragdoll.grabbedObjectKind != null) {
                            ragdoll.releaseObjectGrab(0f, 0f)
                        }
                        if (ragdoll.isGrabbed()) {
                            ragdoll.releaseGrab(0f, 0f)
                        }
                        if (grabbedNpcRagdoll != null) {
                            grabbedNpcRagdoll?.releaseGrab(0f, 0f)
                            grabbedNpcRagdoll = null
                        }
                    },
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val timeSec = (frameTick / 1_000_000_000.0).toFloat()

            val viewW = size.width
            val h = size.height
            val worldW = computeApartmentWorldWidth(viewW)
            val floorY = h * 0.72f
            val krappyGroundY = ragdoll.foregroundFloorY(h, floorY)
            val weather = WeatherType.fromRaw(save.weather)
            val globalLight = DayNightCycleEngine.computeLightProperties(
                progress = smoothDayProgress,
                weather = weather,
            )

            val isShaking = (policeVisit != null && policeVisit.doorOpened) || ragdoll.currentSpeed() > 15f
            val shakeX = if (isShaking) (sin(timeSec * 58f) * 5.5f) else 0f
            val shakeY = if (isShaking) (cos(timeSec * 49f) * 5.5f) else 0f
            val visitorWaitingClosed = (policeVisit != null && !policeVisit.doorOpened) ||
                (doorDashVisit != null && !doorDashVisit.doorOpened) ||
                (neighborVisit != null && !neighborVisit.doorOpened)

            val nowWallMs = System.currentTimeMillis()
            val doorBreachedRecently = (nowWallMs - doorBreachAtMs) in 0L..1200L
            val maxScroll = (worldW - viewW).coerceAtLeast(0f)
            val activeScroll = cameraScrollX.coerceIn(0f, maxScroll)
            val visibleLeft = activeScroll
            val visibleRight = activeScroll + viewW

            translate(left = shakeX - activeScroll, top = shakeY) {
                val hat = itemMap[save.equippedHatId]
                val shirt = itemMap[save.equippedShirtId]
                val pants = itemMap[save.equippedPantsId]
                val shoes = itemMap[save.equippedShoesId]
                val accessory = itemMap[save.equippedAccessoryId]
                val hatColor = parseHexColor(hat?.primaryColorHex ?: "#1B1D24")
                val shirtColor = parseHexColor(shirt?.primaryColorHex ?: "#181A20")
                val pantsColor = parseHexColor(pants?.primaryColorHex ?: "#1F2633")
                val activeEvasion = if (policeEvasion.mode == PoliceEvasionMode.FLEEING_FIRE_ESCAPE) {
                    localPursuitState
                } else {
                    policeEvasion
                }

                // 1. Wide Scrollable Studio Brick Wall & Perspective Plank Floor
                drawApartmentBackdrop(
                    w = worldW,
                    h = h,
                    floorY = floorY,
                    weather = weather,
                    globalLight = globalLight,
                    timeSec = timeSec,
                    sprayedGraffitiIds = save.sprayedGraffitiIds,
                    wallArtSpots = wallArtSpots,
                    isTagModeActive = isTagModeActive,
                    activeTaggingSpotId = sprayingWallSpotId ?: activeTaggingSpotId,
                    textMeasurer = textMeasurer,
                    textCache = textCache,
                    visibleLeft = visibleLeft,
                    visibleRight = visibleRight,
                )

                // 2. Three Room-Height Double-Hung E 6th St Windows w/ Street Chase + Left Fire Escape
                drawMultiApartmentWindows(
                    worldW = worldW,
                    floorY = floorY,
                    weather = weather,
                    timeSec = timeSec,
                    windowCondition = save.windowCondition,
                    doorCondition = save.doorCondition,
                    windowHitAtMs = windowHitAtMs,
                    nowMs = nowWallMs,
                    windowCrackSpots = windowCrackSpots,
                    policeVisit = policeVisit,
                    doorDashVisit = doorDashVisit,
                    scannerState = scannerState,
                    textMeasurer = textMeasurer,
                    windowBarsInstalled = save.windowBarsInstalled,
                    windowReinforcedGlass = save.windowReinforcedGlass,
                    visibleLeft = visibleLeft,
                    visibleRight = visibleRight,
                    textCache = textCache,
                    globalLight = globalLight,
                    policeEvasion = activeEvasion,
                    runnerShirtColor = shirtColor,
                    runnerPantsColor = pantsColor,
                    runnerHatColor = hatColor,
                    lakersWinActive = lakersWinActive,
                )

                drawLeftFireEscape(
                    floorY = floorY,
                    timeSec = timeSec,
                    policeActive = policeVisit != null && !policeVisit.resolved,
                    evasionState = activeEvasion,
                    globalLight = globalLight,
                    textMeasurer = textMeasurer,
                    textCache = textCache,
                    runnerShirtColor = shirtColor,
                    runnerPantsColor = pantsColor,
                    runnerHatColor = hatColor,
                )

                // 2b. Directional Sunrise / Midday / Sunset / Moonlit Light Shafts pouring across wall & floor
                drawWindowLightShafts(
                    worldW = worldW,
                    h = h,
                    floorY = floorY,
                    globalLight = globalLight,
                    timeSec = timeSec,
                    visibleLeft = visibleLeft,
                    visibleRight = visibleRight,
                )

                // 3. Entry Door at right wing of wide studio
                drawApartmentDoor(
                    w = worldW,
                    floorY = floorY,
                    doorOpenProgress = doorOpenProgress,
                    doorSlamFxSec = doorSlamFxSec,
                    hasPoliceOutside = policeVisit != null,
                    hasDeliveryOutside = doorDashVisit != null,
                    hasNeighborOutside = neighborVisit != null,
                    visitorWaitingClosed = visitorWaitingClosed,
                    knockActive = doorKnockingActive,
                    timeSec = timeSec,
                    textMeasurer = textMeasurer,
                    doorCondition = save.doorCondition,
                    doorBreachedRecently = doorBreachedRecently,
                    textCache = textCache,
                )

                val skipIndoorKrappy = activeEvasion.mode == PoliceEvasionMode.FLEEING_FIRE_ESCAPE && (
                    activeEvasion.fireEscapeStage == FireEscapeStage.DESCENDING_ESCAPE ||
                        activeEvasion.fireEscapeStage == FireEscapeStage.RUNNING_OUTSIDE_STREET ||
                        activeEvasion.fireEscapeStage == FireEscapeStage.CAUGHT_OUTSIDE
                    )
                val drawKrappyBehindFurniture = !skipIndoorKrappy &&
                    activeEvasion.mode == PoliceEvasionMode.HIDING_IN_APT &&
                    ragdoll.isActivelyCrouchedInStealth &&
                    !ragdoll.isGrabbed()

                val isHoldingSprayCanNow = !isSleeping && !SurvivalEngine.isKnockedOut(save) && (
                    isTagModeActive || sprayingWallSpotId != null || isPressSprayingActive || krappySprayVisualTimerSec > 0f
                    )
                val isActivelySprayingNow = !isSleeping && !SurvivalEngine.isKnockedOut(save) && (
                    sprayingWallSpotId != null || krappySprayVisualTimerSec > 0f ||
                        (isPressSprayingActive && activePressSprayPos != null && isTagModeActive)
                    )
                val activeCanHex = sprayingWallSpotId?.let { id ->
                    wallArtSpots.firstOrNull { it.id == id }?.primaryHex
                } ?: wallArtSpots.firstOrNull { it.isInteractiveForSpray }?.primaryHex
                    ?: krappySprayColorHex
                val activeSprayCanColor = parseHexColor(activeCanHex, Color(0xFFFF1744))

                if (drawKrappyBehindFurniture && ragdoll.nodes.size == 15) {
                    drawKrappyRagdoll3D(
                        ragdoll = ragdoll,
                        floorY = krappyGroundY,
                        hatColor = hatColor,
                        hatAccent = parseHexColor(hat?.secondaryColorHex ?: "#B0B7C3"),
                        hatId = save.equippedHatId,
                        shirtColor = shirtColor,
                        shirtAccent = parseHexColor(shirt?.secondaryColorHex ?: "#8C93A0"),
                        shirtId = save.equippedShirtId,
                        pantsColor = pantsColor,
                        pantsAccent = parseHexColor(pants?.secondaryColorHex ?: "#3B4659"),
                        pantsId = save.equippedPantsId,
                        shoeColor = parseHexColor(shoes?.primaryColorHex ?: "#CFD4DC"),
                        shoeAccent = parseHexColor(shoes?.secondaryColorHex ?: "#4E545E"),
                        shoeId = save.equippedShoesId,
                        accessoryId = save.equippedAccessoryId,
                        accessoryColor = parseHexColor(accessory?.primaryColorHex ?: "#E6B422"),
                        save = save,
                        isSleeping = isSleeping,
                        isKnockedOut = SurvivalEngine.isKnockedOut(save),
                        isFlailing = ragdoll.isGrabbed() || ragdoll.currentSpeed() > 7.5f,
                        isEating = ragdoll.isEatingAnimationActive() || krappyEatingTimerSec > 0f,
                        isHoldingSprayCan = isHoldingSprayCanNow,
                        isActivelySpraying = isActivelySprayingNow,
                        sprayCanColor = activeSprayCanColor,
                        timeSec = timeSec,
                    )
                }

                // 4. All 23 Proportional Live-Simulation Apartment Items & Electronics
                drawAllApartmentFurnishings(
                    ragdoll = ragdoll,
                    worldW = worldW,
                    floorY = floorY,
                    timeSec = timeSec,
                    isSleeping = isSleeping,
                    isSittingOnChair = isSittingOnChair,
                    boomboxPlaying = boomboxPlaying,
                    boomboxStation = boomboxStation,
                    lightToggles = lightToggles,
                    textMeasurer = textMeasurer,
                    selectedFurnitureId = selectedFurnitureId,
                    isEditAptMode = isEditAptMode,
                    fridgeStockCount = fridgeStockCount,
                    fridgeDoorPeekSec = fridgeDoorPeekSec,
                    visibleLeft = visibleLeft,
                    visibleRight = visibleRight,
                    textCache = textCache,
                    lightBoost = globalLight.indoorLampBoost,
                )
                drawBrokenFurnitureOverlaysFromStates(
                    homeObjects = ragdoll.homeObjects,
                    furnitureCondition = save.furnitureCondition,
                    timeSec = timeSec,
                )

                // 5. Floor / Tossed Bricks & Physical Food/Drink Objects
                drawApartmentBricks(bricks = bricks, floorY = krappyGroundY - 6f)
                drawApartmentFoodObjects(foods = foodObjects, floorY = krappyGroundY - 6f)

                // 6. Visiting & Indoor Live NPC Ragdolls + Officer Stealth Search Cones
                liveNpcs.forEach { actor ->
                    if (activeEvasion.mode == PoliceEvasionMode.HIDING_IN_APT &&
                        (actor.role == NpcActorRole.POLICE || actor.role == NpcActorRole.SWAT) &&
                        policeVisit?.resolved == false
                    ) {
                        val coneRange = PolicePursuitEngine.coverDetectionRadiusPx(
                            ragdoll.stealthHideTargetKind.takeIf { drawKrappyBehindFurniture },
                        )
                        drawOfficerSearchCone(
                            actorX = actor.x,
                            facingDir = actor.facingDir,
                            floorY = krappyGroundY,
                            rangePx = coneRange.coerceAtLeast(110f),
                            isSwat = actor.role == NpcActorRole.SWAT,
                            timeSec = timeSec,
                        )
                    }
                    drawNpcLiveActor3D(
                        actor = actor,
                        floorY = krappyGroundY,
                        timeSec = timeSec,
                        textMeasurer = textMeasurer,
                        textCache = textCache,
                    )
                }
                if (liveNpcs.isEmpty() && doorOpenProgress > 0.25f) {
                    when {
                        policeVisit != null -> {
                            visitorRagdolls["door_police_${policeVisit.visitId}"]?.let { vRagdoll ->
                                val isSwat = policeVisit.isSwatRaid
                                val isAluotto = policeVisit.officerName.contains("ALUOTTO", ignoreCase = true)
                                drawNpcRagdoll3D(
                                    ragdoll = vRagdoll,
                                    floorY = krappyGroundY,
                                    role = if (isSwat) NpcActorRole.SWAT else NpcActorRole.POLICE,
                                    displayName = if (isSwat) "SWAT" else policeVisit.officerName,
                                    primaryColor = if (isSwat) Color(0xFF1A1E26) else Color(0xFF142138),
                                    accentColor = if (isSwat) Color(0xFF00B0FF) else Color(0xFFFFD54F),
                                    skinToneIdx = (policeVisit.visitId % 4L).toInt(),
                                    hatStyle = if (isSwat) "SWAT_HELMET" else "POLICE_CAP",
                                    isAluotto = isAluotto,
                                    seedId = policeVisit.visitId,
                                    timeSec = timeSec,
                                    textMeasurer = textMeasurer,
                                    showNamePill = true,
                                    textCache = textCache,
                                )
                            }
                        }
                        doorDashVisit != null -> {
                            visitorRagdolls["door_dasher_${doorDashVisit.deliveryId}"]?.let { vRagdoll ->
                                drawNpcRagdoll3D(
                                    ragdoll = vRagdoll,
                                    floorY = krappyGroundY,
                                    role = NpcActorRole.DASHER,
                                    displayName = doorDashVisit.dasherName,
                                    primaryColor = Color(0xFFFF3D00),
                                    accentColor = Color.White,
                                    skinToneIdx = (doorDashVisit.deliveryId % 4L).toInt(),
                                    hatStyle = "CAP",
                                    seedId = doorDashVisit.deliveryId,
                                    deliveryBagAccentHex = doorDashVisit.food.bagAccentHex,
                                    timeSec = timeSec,
                                    textMeasurer = textMeasurer,
                                    showNamePill = true,
                                    textCache = textCache,
                                )
                            }
                        }
                        neighborVisit != null -> {
                            visitorRagdolls["door_neighbor_${neighborVisit.visitId}"]?.let { vRagdoll ->
                                drawNpcRagdoll3D(
                                    ragdoll = vRagdoll,
                                    floorY = krappyGroundY,
                                    role = NpcActorRole.NEIGHBOR,
                                    displayName = neighborVisit.profile.name,
                                    primaryColor = parseHexColor(neighborVisit.profile.hoodieHex),
                                    accentColor = parseHexColor(neighborVisit.profile.accentHex),
                                    skinToneIdx = neighborVisit.profile.skinToneIdx,
                                    hatStyle = neighborVisit.profile.hatStyle,
                                    seedId = neighborVisit.visitId,
                                    timeSec = timeSec,
                                    textMeasurer = textMeasurer,
                                    showNamePill = true,
                                    textCache = textCache,
                                )
                            }
                        }
                    }
                }

                // 7. Foreground-Lane Articulated 3D Krappy Ragdoll (skipped while outside or crouched behind furniture)
                if (!skipIndoorKrappy && !drawKrappyBehindFurniture && ragdoll.nodes.size == 15) {
                    drawKrappyRagdoll3D(
                        ragdoll = ragdoll,
                        floorY = krappyGroundY,
                        hatColor = hatColor,
                        hatAccent = parseHexColor(hat?.secondaryColorHex ?: "#B0B7C3"),
                        hatId = save.equippedHatId,
                        shirtColor = shirtColor,
                        shirtAccent = parseHexColor(shirt?.secondaryColorHex ?: "#8C93A0"),
                        shirtId = save.equippedShirtId,
                        pantsColor = pantsColor,
                        pantsAccent = parseHexColor(pants?.secondaryColorHex ?: "#3B4659"),
                        pantsId = save.equippedPantsId,
                        shoeColor = parseHexColor(shoes?.primaryColorHex ?: "#CFD4DC"),
                        shoeAccent = parseHexColor(shoes?.secondaryColorHex ?: "#4E545E"),
                        shoeId = save.equippedShoesId,
                        accessoryId = save.equippedAccessoryId,
                        accessoryColor = parseHexColor(accessory?.primaryColorHex ?: "#E6B422"),
                        save = save,
                        isSleeping = isSleeping,
                        isKnockedOut = SurvivalEngine.isKnockedOut(save),
                        isFlailing = ragdoll.isGrabbed() || ragdoll.currentSpeed() > 7.5f,
                        isEating = ragdoll.isEatingAnimationActive() || krappyEatingTimerSec > 0f,
                        isHoldingSprayCan = isHoldingSprayCanNow,
                        isActivelySpraying = isActivelySprayingNow,
                        sprayCanColor = activeSprayCanColor,
                        timeSec = timeSec,
                    )
                    // Draw food/drink item held in Krappy's right hand while chewing + flying bite crumbs
                    val munchId = krappyEatingItemId
                    if (munchId != null && krappyEatingTimerSec > 0f) {
                        val rHand = ragdoll.nodes[RagdollPhysics.R_HAND]
                        val head = ragdoll.nodes[RagdollPhysics.HEAD]
                        val munchScale = (krappyEatingTimerSec / 0.55f).coerceIn(0.45f, 1.0f)
                        val liftBob = sin(timeSec * 14f) * 3.5f
                        val foodAnchor = Offset(rHand.x - 4f, rHand.y - 6f + liftBob)
                        drawConsumablePixelSprite(
                            itemId = munchId,
                            center = foodAnchor,
                            sizePx = 30f * munchScale,
                        )
                        // Flying bite crumbs around Krappy's mouth during chew cycles
                        for (cIdx in 0..3) {
                            val cyc = ((timeSec * 2.8f + cIdx * 0.25f) % 1f)
                            val cx = head.x + (cIdx - 1.5f) * 9f + sin(timeSec * 9f + cIdx) * 4f
                            val cy = head.y + 12f - cyc * 14f + cyc * cyc * 24f
                            val cColor = if (cIdx % 2 == 0) Color(0xFFFFCA28) else Color(0xFF4ADE80)
                            drawRect(
                                color = cColor.copy(alpha = (1f - cyc).coerceIn(0f, 1f)),
                                topLeft = Offset(cx, cy),
                                size = Size(4.5f, 4.5f),
                            )
                        }
                    }
                }

                // 7b. Stealth Hiding Status Tag drawn cleanly in front of furniture & Krappy
                if (!skipIndoorKrappy && activeEvasion.mode == PoliceEvasionMode.HIDING_IN_APT && ragdoll.nodes.size == 15) {
                    val cover = PolicePursuitEngine.findCoveringObject(
                        krappyX = ragdoll.pelvisCenter().x,
                        krappyPelvisY = ragdoll.pelvisCenter().y,
                        floorY = krappyGroundY,
                        homeObjects = ragdoll.homeObjects.values,
                    )
                    val concealed = cover != null && ragdoll.isActivelyCrouchedInStealth
                    val pillText = if (concealed) "HIDDEN" else "EXPOSED!"
                    val pillColor = if (concealed) Color(0xFF4ADE80) else Color(0xFFFF2A3C)
                    textCache.measure(textMeasurer, pillText, 8f, true, pillColor).let { pill ->
                        val headPt = ragdoll.headTop()
                        val px = headPt.x - pill.size.width * 0.5f
                        val py = (headPt.y - 26f).coerceAtLeast(16f)
                        drawRoundRect(
                            Color(0xFF0A0D12).copy(alpha = 0.88f),
                            Offset(px - 5f, py - 2.5f),
                            Size(pill.size.width + 10f, pill.size.height + 5f),
                            CornerRadius(4f, 4f),
                        )
                        drawRoundRect(
                            pillColor,
                            Offset(px - 5f, py - 2.5f),
                            Size(pill.size.width + 10f, pill.size.height + 5f),
                            CornerRadius(4f, 4f),
                            style = Stroke(1.4f),
                        )
                        drawText(pill, color = pillColor, topLeft = Offset(px, py))
                    }
                }

                // 8. Status Particles & Floating Damage Numbers (world-space above Krappy & NPCs)
                if (!skipIndoorKrappy) {
                    drawStatusParticles(
                        ragdoll = ragdoll,
                        hygiene = save.hygiene,
                        isSleeping = isSleeping,
                        washBurstActive = washBurstActive,
                        feedBurstActive = feedBurstActive,
                        timeSec = timeSec,
                        textMeasurer = textMeasurer,
                        textCache = textCache,
                    )
                }
                emotionSystem.draw(this, textMeasurer, textCache)
                if (sprayParticles.isNotEmpty() || activeSprayWorldPos != null) {
                    sprayParticles.forEach { sp ->
                        val alpha = (sp.lifeSec / sp.maxLifeSec).coerceIn(0f, 1f)
                        drawCircle(
                            color = sp.color.copy(alpha = alpha * 0.85f),
                            radius = sp.radius,
                            center = Offset(sp.x, sp.y),
                        )
                    }
                    activeSprayWorldPos?.let { nozzlePos ->
                        drawCircle(
                            color = Color(0xFFFFD54F).copy(alpha = 0.72f),
                            radius = 14f,
                            center = nozzlePos,
                            style = Stroke(width = 2f),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.45f),
                            radius = 4f,
                            center = nozzlePos,
                        )
                    }
                }

                // 8a. Global Scene Day-Night Ambient Lighting & Shadow Pass + Lit Indoor Lamp Pools
                drawGlobalSceneLightingOverlay(
                    worldW = worldW,
                    h = h,
                    floorY = floorY,
                    globalLight = globalLight,
                    isSleeping = isSleeping,
                    visibleLeft = visibleLeft,
                    visibleRight = visibleRight,
                )
                drawNightEmissiveLightPools(
                    ragdoll = ragdoll,
                    lightToggles = lightToggles,
                    globalLight = globalLight,
                    timeSec = timeSec,
                    isSleeping = isSleeping,
                    visibleLeft = visibleLeft,
                    visibleRight = visibleRight,
                )

                // 8b. Raid & Police Patrol Sweeping Red/Blue Police Lights across upper windows, brick interior & floor
                if (policeVisit != null && !policeVisit.resolved) {
                    drawRaidLightSweepEffect(
                        worldW = worldW,
                        h = h,
                        floorY = floorY,
                        timeSec = timeSec,
                        isSwatRaid = policeVisit.isSwatRaid,
                        visibleLeft = visibleLeft,
                        visibleRight = visibleRight,
                    )
                }
            }

            // 9. Screen-Space Police Scanner Threat Blips
            if (scannerState.isPowerOn && scannerState.threatBlips.isNotEmpty()) {
                drawScannerEdgeBlips(
                    w = viewW,
                    h = h,
                    floorY = floorY,
                    blips = scannerState.threatBlips,
                    timeSec = timeSec,
                    textMeasurer = textMeasurer,
                    textCache = textCache,
                )
            }
        }


    }
}

private fun DrawScope.drawRaidLightSweepEffect(
    worldW: Float,
    h: Float,
    floorY: Float,
    timeSec: Float,
    isSwatRaid: Boolean,
    visibleLeft: Float = 0f,
    visibleRight: Float = worldW,
) {
    val windows = computeApartmentWindows(worldW, floorY)
    val freq = if (isSwatRaid) 9.5f else 6.8f
    val redPulse = 0.5f + 0.5f * sin(timeSec * freq)
    val bluePulse = 0.5f + 0.5f * sin(timeSec * freq + PI.toFloat())
    val redCol = Color(0xFFFF1744)
    val blueCol = Color(0xFF2979FF)
    val sweepOffsetX = sin(timeSec * if (isSwatRaid) 3.4f else 2.2f) * 210f

    // Upper-window flashing police red/blue light wash across the top area of the gameplay window
    val washAlpha = (if (isSwatRaid) 0.28f else 0.19f) * (0.35f + 0.65f * max(redPulse, bluePulse))
    val visW = (visibleRight - visibleLeft).coerceAtLeast(1f)
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                redCol.copy(alpha = (if (isSwatRaid) 0.34f else 0.24f) * redPulse),
                blueCol.copy(alpha = (if (isSwatRaid) 0.22f else 0.14f) * bluePulse),
                Color.Transparent,
            ),
            startY = 0f,
            endY = h * 0.45f,
        ),
        topLeft = Offset(visibleLeft, 0f),
        size = Size(visW, h * 0.45f),
    )

    // Alternating left-red / right-blue upper-corner radial strobe beacons
    drawCircle(
        brush = Brush.radialGradient(
            listOf(redCol.copy(alpha = washAlpha * 1.15f), Color.Transparent),
            center = Offset(visibleLeft + visW * 0.22f, 12f),
            radius = visW * 0.42f,
        ),
        radius = visW * 0.42f,
        center = Offset(visibleLeft + visW * 0.22f, 12f),
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(blueCol.copy(alpha = (if (isSwatRaid) 0.30f else 0.21f) * bluePulse), Color.Transparent),
            center = Offset(visibleLeft + visW * 0.78f, 12f),
            radius = visW * 0.42f,
        ),
        radius = visW * 0.42f,
        center = Offset(visibleLeft + visW * 0.78f, 12f),
    )

    // Sweeping light beams shooting diagonally from visible windows across upper glass & interior floor
    windows.forEachIndexed { idx, slot ->
        val r = slot.rect
        if (r.right < visibleLeft - 140f || r.left > visibleRight + 140f) return@forEachIndexed
        val useRed = (idx % 2 == 0 && redPulse >= bluePulse * 0.7f) || (isSwatRaid && redPulse >= bluePulse)
        val beamColor = if (useRed) redCol else blueCol
        val pulse = if (useRed) redPulse else bluePulse
        val beamAlpha = (if (isSwatRaid) 0.34f else 0.24f) * (0.30f + 0.70f * pulse)

        // Bright flashing red/blue beacon flare across the upper window pane
        drawRect(
            brush = Brush.verticalGradient(
                listOf(beamColor.copy(alpha = beamAlpha * 1.55f), beamColor.copy(alpha = beamAlpha * 0.45f)),
                startY = r.top,
                endY = r.bottom,
            ),
            topLeft = r.topLeft,
            size = r.size,
        )

        // Sweeping interior cone from window down to hardwood floor
        val targetBottomX = r.center.x + sweepOffsetX + (idx - 1) * 40f
        val beamPath = Path().apply {
            moveTo(r.left + 8f, r.bottom - 4f)
            lineTo(r.right - 8f, r.bottom - 4f)
            lineTo(targetBottomX + 165f, h)
            lineTo(targetBottomX - 165f, h)
            close()
        }
        drawPath(
            path = beamPath,
            brush = Brush.verticalGradient(
                listOf(
                    beamColor.copy(alpha = beamAlpha),
                    beamColor.copy(alpha = beamAlpha * 0.45f),
                    Color.Transparent,
                ),
                startY = r.bottom,
                endY = h,
            ),
        )

        // Reflected floor puddle of red/blue strobe light
        drawOval(
            brush = Brush.radialGradient(
                listOf(beamColor.copy(alpha = beamAlpha * 0.9f), Color.Transparent),
                center = Offset(targetBottomX, floorY + (h - floorY) * 0.48f),
                radius = 150f,
            ),
            topLeft = Offset(targetBottomX - 150f, floorY - 6f),
            size = Size(300f, (h - floorY) + 12f),
        )
    }
}

private fun DrawScope.drawScannerEdgeBlips(
    w: Float,
    h: Float,
    floorY: Float,
    blips: List<ScannerThreatBlip>,
    timeSec: Float,
    textMeasurer: TextMeasurer,
    textCache: CanvasTextCache? = null,
) {
    val pulse = 0.55f + 0.45f * sin(timeSec * 8.5f)
    val strobeRed = ((timeSec * 6f).toInt() % 2 == 0)
    blips.forEachIndexed { idx, blip ->
        val baseColor = when {
            blip.isHostile && strobeRed -> Color(0xFFFF1744)
            blip.isHostile -> Color(0xFF00B0FF)
            else -> Color(0xFFFFB300)
        }
        val pos = when {
            blip.bearingSide > 0 -> Offset(w - 24f, floorY * 0.48f + idx * 34f)
            blip.bearingSide < 0 -> Offset(24f, floorY * 0.42f + idx * 34f)
            else -> Offset(w * 0.5f, 26f + idx * 28f)
        }
        val radius = 18f + (1f - blip.distanceNorm) * 14f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(baseColor.copy(alpha = 0.55f * pulse), Color.Transparent),
                center = pos,
                radius = radius,
            ),
            radius = radius,
            center = pos,
        )
        drawCircle(baseColor, 6.5f, pos)
        drawCircle(Color.White.copy(alpha = 0.85f), 2.5f, pos)

        val measured = textCache?.measure(textMeasurer, blip.label, 9f, true, Color.White)
            ?: textMeasurer.measure(
                text = blip.label,
                style = TextStyle(
                    color = baseColor,
                    fontSize = 9.sp,
                    fontFamily = SilkscreenFamily,
                    fontWeight = FontWeight.Bold,
                ),
            )
        val labelX = when {
            blip.bearingSide > 0 -> (pos.x - measured.size.width - 12f).coerceAtLeast(8f)
            blip.bearingSide < 0 -> pos.x + 12f
            else -> pos.x - measured.size.width * 0.5f
        }
        val labelY = (pos.y - measured.size.height * 0.5f).coerceIn(8f, h - 24f)
        drawRoundRect(
            color = Color(0xFF0B0E14).copy(alpha = 0.85f),
            topLeft = Offset(labelX - 4f, labelY - 2f),
            size = Size(measured.size.width + 8f, measured.size.height + 4f),
            cornerRadius = CornerRadius(3f, 3f),
        )
        drawText(measured, color = baseColor, topLeft = Offset(labelX, labelY))
    }
}



private fun DrawScope.drawApartmentBackdrop(
    w: Float,
    h: Float,
    floorY: Float,
    weather: WeatherType,
    globalLight: GlobalLightProperties,
    timeSec: Float,
    sprayedGraffitiIds: List<String> = emptyList(),
    wallArtSpots: List<ProceduralStreetArtPiece> = emptyList(),
    isTagModeActive: Boolean = false,
    activeTaggingSpotId: String? = null,
    textMeasurer: TextMeasurer? = null,
    textCache: CanvasTextCache? = null,
    visibleLeft: Float = 0f,
    visibleRight: Float = w,
) {
    val wallTop = Color(globalLight.wallTopArgb)
    val wallMid = Color(globalLight.wallMidArgb)
    val wallBot = Color(globalLight.wallBotArgb)
    drawRect(
        brush = Brush.verticalGradient(listOf(wallTop, wallMid, wallBot), startY = 0f, endY = floorY),
        size = Size(w, floorY),
    )

    // Subtle weathered brick & plaster courses with horizontal viewport culling
    val mortarDark = Color(0xFF0E1016).copy(alpha = 0.60f)
    val brickHighlight = Color(0xFF343A4D).copy(alpha = 0.25f)
    val cullLeft = (visibleLeft - 90f).coerceAtLeast(0f)
    val cullRight = (visibleRight + 90f).coerceAtMost(w)
    var row = 0
    var y = 24f
    while (y < floorY - 12f) {
        drawLine(mortarDark, Offset(cullLeft, y), Offset(cullRight, y), strokeWidth = 2f)
        drawLine(brickHighlight, Offset(cullLeft, y + 2f), Offset(cullRight, y + 2f), strokeWidth = 1f)
        val offset = if (row % 2 == 0) 0f else 38f
        var x = offset
        while (x < cullRight) {
            if (x >= cullLeft) {
                drawLine(mortarDark, Offset(x, y), Offset(x, (y + 26f).coerceAtMost(floorY - 12f)), strokeWidth = 2f)
                if ((row + (x / 76f).toInt()) % 5 == 0) {
                    drawRect(
                        Color(0xFF2B2F3E).copy(alpha = 0.22f),
                        Offset(x + 2f, y + 2f),
                        Size(72f, 22f),
                    )
                }
            }
            x += 76f
        }
        y += 26f
        row++
    }

    // Exposed vertical steel conduit pipe & junction box clear of the left-wall Fire Escape
    val pipeX = 104f
    drawRect(Color(0xFF2B313D), Offset(pipeX, 0f), Size(7f, floorY - 12f))
    drawRect(Color(0xFF4B5568), Offset(pipeX + 1.5f, 0f), Size(2f, floorY - 12f))
    drawRoundRect(Color(0xFF333947), Offset(pipeX - 4f, floorY * 0.42f), Size(15f, 22f), CornerRadius(2f, 2f))
    drawCircle(Color(0xFF151820), 3.5f, Offset(pipeX + 3.5f, floorY * 0.42f + 11f))

    // Cracked plaster & peeling corner patch
    drawLine(Color(0xFF0A0C11), Offset(w * 0.16f, 44f), Offset(w * 0.20f, 88f), strokeWidth = 3f)
    drawLine(Color(0xFF0A0C11), Offset(w * 0.20f, 88f), Offset(w * 0.17f, 132f), strokeWidth = 2f)
    drawLine(Color(0xFF0A0C11), Offset(w * 0.20f, 88f), Offset(w * 0.22f, 114f), strokeWidth = 1.6f)

    // Sprayed Graffiti Tags & Collectible Vinyl Stickers on apartment brick wall piers & below sills
    val graffitiWallSpots = listOf(
        0.112f to 0.78f,
        0.350f to 0.84f,
        0.590f to 0.84f,
        0.855f to 0.78f,
        0.230f to 0.87f,
        0.470f to 0.87f,
    )
    val baseTags = sprayedGraffitiIds.filter { !GraffitiStickerCatalog.isStickerId(it) }
    val appliedStickers = sprayedGraffitiIds.filter { GraffitiStickerCatalog.isStickerId(it) }
    baseTags.forEachIndexed { index, tagId ->
        val (xFrac, yFrac) = graffitiWallSpots[index % graffitiWallSpots.size]
        val extraOffset = (index / graffitiWallSpots.size) * 26f
        drawSprayedGraffitiTag(w * xFrac + extraOffset, floorY * yFrac, tagId)
    }
    appliedStickers.forEachIndexed { index, stickerId ->
        val (xFrac, yFrac) = graffitiWallSpots[index % graffitiWallSpots.size]
        val extraX = 14f + (index / graffitiWallSpots.size) * 22f
        val extraY = if (index % 2 == 0) -10f else 8f
        drawAppliedGraffitiSticker(w * xFrac + extraX, floorY * yFrac + extraY, stickerId, timeSec)
    }

    // Procedurally generated interactive Street Art stencils & completed murals
    wallArtSpots.forEach { piece ->
        val cx = w * piece.xFrac
        if (cx + piece.widthPx >= cullLeft && cx - piece.widthPx <= cullRight) {
            drawProceduralStreetArtPiece(
                piece = piece,
                centerX = cx,
                centerY = floorY * piece.yFrac,
                timeSec = timeSec,
                isTagModeActive = isTagModeActive,
                isActiveTarget = piece.id == activeTaggingSpotId,
                textMeasurer = textMeasurer,
                textCache = textCache,
            )
        }
    }

    // Beveled oak baseboard trim with wall ambient occlusion
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent),
            startY = floorY - 26f,
            endY = floorY - 12f,
        ),
        topLeft = Offset(0f, floorY - 26f),
        size = Size(w, 14f),
    )
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF42362C), Color(0xFF28201B)), startY = floorY - 14f, endY = floorY),
        topLeft = Offset(0f, floorY - 14f),
        size = Size(w, 14f),
    )
    drawLine(Color(0xFF5D4C3E), Offset(0f, floorY - 14f), Offset(w, floorY - 14f), strokeWidth = 1.5f)

    // Perspective Hardwood Plank Floor tinted by GlobalLightProperties
    val floorH = h - floorY
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color(globalLight.floorTopArgb),
                Color(globalLight.floorMidArgb),
                Color(globalLight.floorBotArgb),
            ),
            startY = floorY,
            endY = h,
        ),
        topLeft = Offset(0f, floorY),
        size = Size(w, floorH),
    )
    // Horizontal plank seams + wood grain streaks
    val rows = 4
    for (r in 1..rows) {
        val py = floorY + (floorH * r / (rows + 0.3f))
        drawLine(Color(0xFF17110C), Offset(0f, py), Offset(w, py), strokeWidth = 2f)
        drawLine(Color(0xFF503D2E).copy(alpha = 0.35f), Offset(0f, py + 1.5f), Offset(w, py + 1.5f), strokeWidth = 1f)
    }
    // Perspective plank dividers
    val numCols = 9
    for (c in 0..numCols) {
        val topX = (w / numCols) * c
        val botX = w * 0.5f + (topX - w * 0.5f) * 1.24f
        drawLine(Color(0xFF17110C).copy(alpha = 0.8f), Offset(topX, floorY), Offset(botX, h), strokeWidth = 1.8f)
    }
    // Dynamic specular floor reflection from window light matching current phase
    drawOval(
        brush = Brush.radialGradient(
            listOf(
                Color(globalLight.floorSheenColorArgb).copy(alpha = globalLight.floorSheenAlpha),
                Color.Transparent,
            ),
            center = Offset(w * 0.48f + globalLight.windowShaftSkewX * 45f, floorY + floorH * 0.35f),
            radius = w * 0.28f,
        ),
        topLeft = Offset(w * 0.20f + globalLight.windowShaftSkewX * 35f, floorY + 2f),
        size = Size(w * 0.54f, floorH * 0.85f),
    )
    // Wall-floor ambient occlusion crease
    drawLine(Color.Black.copy(alpha = 0.6f), Offset(0f, floorY), Offset(w, floorY), strokeWidth = 3f)
}

private fun DrawScope.drawWindowLightShafts(
    worldW: Float,
    h: Float,
    floorY: Float,
    globalLight: GlobalLightProperties,
    timeSec: Float,
    visibleLeft: Float,
    visibleRight: Float,
) {
    if (globalLight.windowShaftAlpha <= 0.02f) return
    val windows = computeApartmentWindows(worldW, floorY)
    val shaftColor = Color(globalLight.windowShaftColorArgb)
    val skewShift = globalLight.windowShaftSkewX * 145f
    val beamBottomY = (floorY + (h - floorY) * 0.72f).coerceAtMost(h)

    windows.forEachIndexed { idx, slot ->
        val r = slot.rect
        if (r.right + abs(skewShift) < visibleLeft - 40f || r.left - abs(skewShift) > visibleRight + 40f) {
            return@forEachIndexed
        }
        val beamPath = Path().apply {
            moveTo(r.left + 8f, r.top + 8f)
            lineTo(r.right - 8f, r.top + 8f)
            lineTo(r.right + skewShift + 26f, beamBottomY)
            lineTo(r.left + skewShift - 26f, beamBottomY)
            close()
        }
        drawPath(
            path = beamPath,
            brush = Brush.verticalGradient(
                listOf(
                    shaftColor.copy(alpha = globalLight.windowShaftAlpha),
                    shaftColor.copy(alpha = globalLight.windowShaftAlpha * 0.45f),
                    Color.Transparent,
                ),
                startY = r.top,
                endY = beamBottomY,
            ),
        )

        // Subtle sun-lit dust motes floating inside warm daytime/sunset shafts
        if (globalLight.sunAlpha > 0.25f) {
            for (m in 0..4) {
                val tFrac = ((m * 0.23f + timeSec * 0.07f + idx * 0.17f) % 1f)
                val mx = (r.center.x + sin(timeSec * 0.9f + m + idx) * (r.width * 0.34f)) + skewShift * tFrac * 0.6f
                val my = r.top + 24f + tFrac * (floorY - r.top - 10f)
                val moteAlpha = (globalLight.windowShaftAlpha * 1.4f * (1f - tFrac)).coerceIn(0f, 0.38f)
                drawCircle(shaftColor.copy(alpha = moteAlpha), 1.6f, Offset(mx, my))
            }
        }
    }
}

private fun DrawScope.drawGlobalSceneLightingOverlay(
    worldW: Float,
    h: Float,
    floorY: Float,
    globalLight: GlobalLightProperties,
    isSleeping: Boolean,
    visibleLeft: Float,
    visibleRight: Float,
) {
    val visW = (visibleRight - visibleLeft).coerceAtLeast(1f)
    // Global ambient color-temperature wash across walls, furnishings, and characters
    if (globalLight.ambientTintAlpha > 0.01f) {
        val tintCol = Color(globalLight.ambientTintArgb)
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    tintCol.copy(alpha = globalLight.ambientTintAlpha),
                    tintCol.copy(alpha = globalLight.ambientTintAlpha * 0.72f),
                    tintCol.copy(alpha = globalLight.ambientTintAlpha * 0.88f),
                ),
                startY = 0f,
                endY = h,
            ),
            topLeft = Offset(visibleLeft, 0f),
            size = Size(visW, h),
        )
    }

    // Global night / sleep darkness envelope with slightly brighter horizon around the windows
    val nightDark = globalLight.darknessOverlayAlpha
    val sleepExtra = if (isSleeping) 0.30f else 0f
    val totalDark = (nightDark + sleepExtra).coerceIn(0f, 0.64f)
    if (totalDark > 0.01f) {
        val shadowCol = Color(0xFF030612)
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    shadowCol.copy(alpha = (totalDark * 1.05f).coerceAtMost(0.66f)),
                    shadowCol.copy(alpha = totalDark * 0.85f),
                    shadowCol.copy(alpha = (totalDark * 1.12f).coerceAtMost(0.68f)),
                ),
                startY = 0f,
                endY = h,
            ),
            topLeft = Offset(visibleLeft, 0f),
            size = Size(visW, h),
        )
        // Edge atmospheric shadow vignette on deep city night / sleep for depth
        if (totalDark > 0.22f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(
                        shadowCol.copy(alpha = totalDark * 0.35f),
                        Color.Transparent,
                        Color.Transparent,
                        shadowCol.copy(alpha = totalDark * 0.35f),
                    ),
                    startX = visibleLeft,
                    endX = visibleRight,
                ),
                topLeft = Offset(visibleLeft, 0f),
                size = Size(visW, floorY + (h - floorY)),
            )
        }
    }
}



private fun DrawScope.drawApartmentDoor(
    w: Float,
    floorY: Float,
    doorOpenProgress: Float,
    doorSlamFxSec: Float,
    hasPoliceOutside: Boolean,
    hasDeliveryOutside: Boolean,
    hasNeighborOutside: Boolean,
    visitorWaitingClosed: Boolean,
    knockActive: Boolean,
    timeSec: Float,
    textMeasurer: TextMeasurer,
    doorCondition: Double = 100.0,
    doorBreachedRecently: Boolean = false,
    textCache: CanvasTextCache? = null,
) {
    val doorW = (w * 0.08f).coerceIn(72f, 96f)
    val doorH = (floorY * 0.78f).coerceIn(225f, 295f)
    val doorX = w - doorW - 14f
    val doorY = floorY - doorH
    val anyVisitor = hasPoliceOutside || hasDeliveryOutside || hasNeighborOutside

    // Slam recoil vibration when door finishes shutting
    val slamRattle = if (doorSlamFxSec > 0f && doorOpenProgress < 0.16f) {
        sin(timeSec * 65f) * (doorSlamFxSec / 0.50f) * 3.5f
    } else {
        0f
    }

    // Door frame trim + threshold step
    drawRect(Color(0xFF1F232C), Offset(doorX - 6f + slamRattle * 0.3f, doorY - 6f), Size(doorW + 12f, doorH + 6f))
    drawRect(Color(0xFF42382E), Offset(doorX - 4f, floorY - 3f), Size(doorW + 8f, 5f))

    // Hallway interior + floor light beam revealed when door opens
    if (doorOpenProgress > 0.02f) {
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF1E2534), Color(0xFF333D52))),
            topLeft = Offset(doorX, doorY),
            size = Size(doorW, doorH),
        )
        // Warm overhead hallway bulb & cone
        drawCircle(
            color = Color(0xFFFFE082).copy(alpha = 0.72f * doorOpenProgress),
            radius = 5f,
            center = Offset(doorX + doorW * 0.5f, doorY + 12f),
        )
        val spillTint = when {
            hasPoliceOutside -> {
                val strobe = if (sin(timeSec * 9f) >= 0f) Color(0xFF2979FF) else Color(0xFFFF1744)
                strobe
            }
            hasDeliveryOutside -> Color(0xFFFF8F00)
            else -> Color(0xFFFFD54F)
        }
        val beamAlpha = (if (hasPoliceOutside) 0.24f else 0.20f) * doorOpenProgress
        val floorBeam = Path().apply {
            moveTo(doorX + 4f, floorY)
            lineTo(doorX + doorW - 2f, floorY)
            lineTo(doorX + doorW + 10f, floorY + 26f)
            lineTo(doorX - (70f + 55f * doorOpenProgress), floorY + 26f)
            close()
        }
        drawPath(
            path = floorBeam,
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, spillTint.copy(alpha = beamAlpha)),
                startX = doorX - 110f,
                endX = doorX + doorW,
            ),
        )
        // Floating dust motes in hallway beam
        for (m in 0..4) {
            val drift = (timeSec * (14f + m * 5f) + m * 23f) % 1f
            val mx = doorX + 10f - drift * 42f
            val my = doorY + 28f + m * 36f + sin(timeSec * 2.5f + m) * 5f
            drawCircle(
                color = spillTint.copy(alpha = 0.35f * doorOpenProgress * (1f - drift)),
                radius = 1.6f,
                center = Offset(mx, my),
            )
        }
        if (hasPoliceOutside) {
            val strobePhase = sin(timeSec * 9f)
            val strobeColor = if (strobePhase >= 0f) Color(0xFF2979FF) else Color(0xFFFF1744)
            drawRect(
                color = strobeColor.copy(alpha = 0.22f * abs(strobePhase)),
                topLeft = Offset(doorX, doorY),
                size = Size(doorW, doorH),
            )
        } else if (hasDeliveryOutside) {
            drawRect(
                color = Color(0xFFFF6D00).copy(alpha = 0.14f),
                topLeft = Offset(doorX, doorY),
                size = Size(doorW, doorH),
            )
        }
    } else if (anyVisitor) {
        // Under-door hallway light crack flickering as someone stands outside
        val crackColor = when {
            hasPoliceOutside -> if (sin(timeSec * 9f) >= 0f) Color(0xFF2979FF) else Color(0xFFFF1744)
            hasDeliveryOutside -> Color(0xFFFF8F00)
            else -> Color(0xFFFFE082)
        }
        val footShadow = 0.55f + 0.35f * sin(timeSec * 4.5f)
        drawRect(
            color = crackColor.copy(alpha = 0.65f * footShadow),
            topLeft = Offset(doorX + 2f, floorY - 3f),
            size = Size(doorW - 4f, 3f),
        )
    }

    // Swinging door leaf (plus knock rattle & slam vibration!)
    val rattleX = if (slamRattle != 0f) {
        slamRattle
    } else if (!visitorWaitingClosed || doorOpenProgress > 0.15f) {
        0f
    } else if (knockActive) {
        sin(timeSec * 42f) * 3.6f
    } else {
        sin(timeSec * 18f) * 1.1f
    }
    val leafWidth = (doorW * (1f - doorOpenProgress * 0.82f)).coerceAtLeast(10f)
    drawRect(
        brush = Brush.horizontalGradient(
            listOf(Color(0xFF3E4552), Color(0xFF2E3440), Color(0xFF242833)),
            startX = doorX + rattleX,
            endX = doorX + rattleX + leafWidth,
        ),
        topLeft = Offset(doorX + rattleX, doorY),
        size = Size(leafWidth, doorH),
    )
    // 3D beveled swing edge highlight when door opens
    if (doorOpenProgress > 0.08f) {
        val edgeW = (5.5f * doorOpenProgress).coerceAtLeast(1.5f)
        drawRect(
            color = Color(0xFF545E6E),
            topLeft = Offset(doorX + rattleX + leafWidth - edgeW, doorY),
            size = Size(edgeW, doorH),
        )
    }
    if (leafWidth > 26f) {
        drawRect(
            Color(0xFF232833),
            Offset(doorX + rattleX + leafWidth * 0.16f, doorY + 18f),
            Size(leafWidth * 0.68f, doorH * 0.32f),
            style = Stroke(width = 2f),
        )
        drawRect(
            Color(0xFF232833),
            Offset(doorX + rattleX + leafWidth * 0.16f, doorY + doorH * 0.54f),
            Size(leafWidth * 0.68f, doorH * 0.34f),
            style = Stroke(width = 2f),
        )
        // Brass peephole (darkens / glints when a visitor is right outside)
        val peepCenter = Offset(doorX + rattleX + leafWidth * 0.5f, doorY + doorH * 0.25f)
        drawCircle(Color(0xFFD4AF37), 3.2f, peepCenter)
        drawCircle(
            color = if (anyVisitor) Color(0xFF0A0D14) else Color(0xFF90A4AE),
            radius = 1.6f,
            center = peepCenter,
        )
        // Brass doorknob + deadbolt lock above handle
        val boltY = doorY + doorH * 0.44f
        drawCircle(Color(0xFFD4AF37), 3.0f, Offset(doorX + rattleX + leafWidth * 0.82f, boltY))
        drawCircle(Color(0xFFD4AF37), 4.8f, Offset(doorX + rattleX + leafWidth * 0.82f, doorY + doorH * 0.52f))
    }
    drawRect(Color(0xFF0C0E13), Offset(doorX + rattleX, doorY), Size(leafWidth, doorH), style = Stroke(width = 2.5f))

    // Kicked-in / Splintered door frame & breach FX
    if (doorCondition < 65.0) {
        val lockX = doorX + rattleX + leafWidth * 0.78f
        val lockY = doorY + doorH * 0.48f
        drawLine(Color(0xFF8D6E63), Offset(lockX, lockY - 24f), Offset(lockX - 24f, lockY - 8f), strokeWidth = 3f)
        drawLine(Color(0xFF8D6E63), Offset(lockX, lockY + 6f), Offset(lockX - 28f, lockY + 22f), strokeWidth = 3.2f)
        drawLine(Color(0xFF12151C), Offset(doorX + rattleX + leafWidth * 0.18f, lockY - 14f), Offset(lockX, lockY + 12f), strokeWidth = 3.5f)
        // Bent hanging deadbolt plate & duct tape
        drawRect(Color(0xFFB0BEC5), Offset(lockX - 8f, lockY - 30f), Size(14f, 6f))
        if (doorCondition < 35.0) {
            // Splintered hole right around kicked-in lock
            val breachHole = Path().apply {
                moveTo(lockX - 18f, lockY - 14f)
                lineTo(lockX + 2f, lockY - 18f)
                lineTo(lockX + 2f, lockY + 18f)
                lineTo(lockX - 16f, lockY + 10f)
                close()
            }
            drawPath(breachHole, Color(0xFF090B10))
            drawPath(breachHole, Color(0xFFA1887F), style = Stroke(width = 2f))
        }
    }
    if (doorBreachedRecently) {
        val burstCenter = Offset(doorX + doorW * 0.4f, doorY + doorH * 0.48f)
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFFF59D).copy(alpha = 0.72f), Color(0xFFFF5722).copy(alpha = 0.35f), Color.Transparent), burstCenter, 60f),
            radius = 60f,
            center = burstCenter,
        )
        for (s in 0..5) {
            val sy = burstCenter.y - 30f + s * 12f
            drawLine(Color(0xFFD7CCC8), burstCenter, Offset(burstCenter.x - 42f - s * 4f, sy), strokeWidth = 3.2f, cap = StrokeCap.Round)
        }
    }

    // Concentric knock impact shockwave FX when knocking!
    if (knockActive && visitorWaitingClosed && doorOpenProgress < 0.2f) {
        val knockCenter = Offset(doorX + rattleX + leafWidth * 0.5f, doorY + doorH * 0.39f)
        for (ring in 0..1) {
            val phase = ((timeSec * 2.8f + ring * 0.5f) % 1f)
            val ringRadius = 8f + phase * 34f
            val ringAlpha = (1f - phase) * 0.78f
            drawCircle(
                color = Color(0xFFFFD54F).copy(alpha = ringAlpha),
                radius = ringRadius,
                center = knockCenter,
                style = Stroke(width = 2.2f * (1f - phase * 0.5f)),
            )
        }
    }

    // Door slam impact dust puff FX when door shuts
    if (doorSlamFxSec > 0f) {
        val p = 1f - (doorSlamFxSec / 0.50f)
        val dustAlpha = (1f - p) * 0.48f
        for (d in 0..3) {
            val spread = (d - 1.5f) * 18f * p
            val dx = doorX + doorW * 0.45f + spread - p * 14f
            val dy = floorY - p * (6f + d * 3f)
            drawCircle(
                color = Color(0xFFD7CCC8).copy(alpha = dustAlpha),
                radius = 5f + p * 11f,
                center = Offset(dx, dy),
            )
        }
    }

    // Visual *KNOCK!* prompt when someone is outside waiting for the door to open
    if (visitorWaitingClosed && doorOpenProgress < 0.2f) {
        val pulse = 0.72f + 0.28f * sin(timeSec * 10f)
        val badgeText = if (knockActive) "*KNOCK KNOCK!*" else "TAP DOOR"
        val measured = textCache?.measure(textMeasurer, badgeText, 8.5f, true, Color(0xFFFFD54F))
            ?: textMeasurer.measure(
                text = badgeText,
                style = TextStyle(
                    color = Color(0xFFFFD54F).copy(alpha = pulse),
                    fontSize = 8.5.sp,
                    fontFamily = SilkscreenFamily,
                    fontWeight = FontWeight.Bold,
                ),
            )
        val bx = (doorX + doorW * 0.5f - measured.size.width * 0.5f).coerceAtMost(w - measured.size.width - 8f)
        val by = (doorY + doorH * 0.36f).coerceAtLeast(16f)
        drawRoundRect(
            Color(0xFF0B0E14).copy(alpha = 0.90f),
            Offset(bx - 4f, by - 3f),
            Size(measured.size.width + 8f, measured.size.height + 6f),
            CornerRadius(3f, 3f),
        )
        drawRoundRect(
            Color(0xFFFFB300),
            Offset(bx - 4f, by - 3f),
            Size(measured.size.width + 8f, measured.size.height + 6f),
            CornerRadius(3f, 3f),
            style = Stroke(width = 1.5f),
        )
        drawText(measured, color = Color(0xFFFFD54F).copy(alpha = pulse), topLeft = Offset(bx, by))
    }

    // Welcome mat on floor in front of door
    drawOval(Color(0xFF3E3229), Offset(doorX + 6f, floorY + 2f), Size(doorW - 12f, 10f))
}

internal fun DrawScope.drawKrappyRagdoll3D(
    ragdoll: RagdollPhysics,
    floorY: Float,
    hatColor: Color,
    hatAccent: Color,
    hatId: String,
    shirtColor: Color,
    shirtAccent: Color,
    shirtId: String,
    pantsColor: Color,
    pantsAccent: Color,
    pantsId: String = "pants_dark_jeans",
    shoeColor: Color,
    shoeAccent: Color,
    shoeId: String,
    accessoryId: String,
    accessoryColor: Color,
    save: KrappySave,
    isSleeping: Boolean,
    isKnockedOut: Boolean,
    isFlailing: Boolean,
    isEating: Boolean = false,
    hasOpenMoneyBag: Boolean = false,
    hasPaperPlate: Boolean = false,
    holdingBunOnPlate: Boolean = false,
    hasDiceCup: Boolean = false,
    diceCupCallHigh: Boolean = true,
    isHoldingMic: Boolean = false,
    hasGarbageBag: Boolean = false,
    garbageBagFillCount: Int = 0,
    isHoldingSprayCan: Boolean = false,
    isActivelySpraying: Boolean = false,
    sprayCanColor: Color = Color(0xFFFF1744),
    timeSec: Float,
) {
    val n = ragdoll.nodes
    val head = Offset(n[RagdollPhysics.HEAD].x, n[RagdollPhysics.HEAD].y)
    val neck = Offset(n[RagdollPhysics.NECK].x, n[RagdollPhysics.NECK].y)
    val pelvis = Offset(n[RagdollPhysics.PELVIS].x, n[RagdollPhysics.PELVIS].y)
    val lSh = Offset(n[RagdollPhysics.L_SHOULDER].x, n[RagdollPhysics.L_SHOULDER].y)
    val lEl = Offset(n[RagdollPhysics.L_ELBOW].x, n[RagdollPhysics.L_ELBOW].y)
    val lHa = Offset(n[RagdollPhysics.L_HAND].x, n[RagdollPhysics.L_HAND].y)
    val rSh = Offset(n[RagdollPhysics.R_SHOULDER].x, n[RagdollPhysics.R_SHOULDER].y)
    val rEl = Offset(n[RagdollPhysics.R_ELBOW].x, n[RagdollPhysics.R_ELBOW].y)
    val rHa = Offset(n[RagdollPhysics.R_HAND].x, n[RagdollPhysics.R_HAND].y)
    val lHip = Offset(n[RagdollPhysics.L_HIP].x, n[RagdollPhysics.L_HIP].y)
    val lKn = Offset(n[RagdollPhysics.L_KNEE].x, n[RagdollPhysics.L_KNEE].y)
    val lFt = Offset(n[RagdollPhysics.L_FOOT].x, n[RagdollPhysics.L_FOOT].y)
    val rHip = Offset(n[RagdollPhysics.R_HIP].x, n[RagdollPhysics.R_HIP].y)
    val rKn = Offset(n[RagdollPhysics.R_KNEE].x, n[RagdollPhysics.R_KNEE].y)
    val rFt = Offset(n[RagdollPhysics.R_FOOT].x, n[RagdollPhysics.R_FOOT].y)

    val skinColor = Color(0xFFDAB390)
    val skinShade = Color(0xFFA97F5D)
    val beardColor = Color(0xFF969CA6)
    val beardHighlight = Color(0xFFD2D8E0)
    val beardDark = Color(0xFF696F78)
    val outlineColor = Color(0xFF0A0C10)

    val shadowScale = (1f - ((floorY - pelvis.y) / 360f)).coerceIn(0.3f, 1.1f)
    drawOval(
        brush = Brush.radialGradient(
            listOf(Color.Black.copy(alpha = 0.50f * shadowScale), Color.Transparent),
            center = Offset(pelvis.x, floorY),
            radius = 52f * shadowScale,
        ),
        topLeft = Offset(pelvis.x - 50f * shadowScale, floorY - 9f),
        size = Size(100f * shadowScale, 18f),
    )

    // Legs (with wide baggy or track-stripe details)
    val legThickness = if (pantsId == "pants_baggy_ripped") 27f else 24f
    val lowerThickness = if (pantsId == "pants_baggy_ripped") 25f else 22f
    draw3DLimb(lHip, lKn, legThickness, pantsColor, pantsAccent, outlineColor)
    draw3DLimb(lKn, lFt, lowerThickness, pantsColor, pantsAccent, outlineColor)
    draw3DLimb(rHip, rKn, legThickness, pantsColor, pantsAccent, outlineColor)
    draw3DLimb(rKn, rFt, lowerThickness, pantsColor, pantsAccent, outlineColor)
    if (pantsId == "pants_red_track") {
        drawLine(pantsAccent, lHip, lFt, strokeWidth = 3.5f)
        drawLine(pantsAccent, rHip, rFt, strokeWidth = 3.5f)
    } else if (pantsId == "pants_baggy_ripped") {
        drawRect(skinShade, Offset(lKn.x - 5f, lKn.y - 4f), Size(10f, 5f))
        drawRect(skinShade, Offset(rKn.x - 5f, rKn.y - 4f), Size(10f, 5f))
    }

    // Detailed Multi-Panel 3D Sneakers (Air-Max bubble + Steel-Toe or Gold-Trim)
    val hasSteelToe = shoeId == "shoes_chrome_stompers"
    val hasGoldTrim = shoeId == "shoes_gold_highs"
    draw3DSneaker(lFt, lKn, shoeColor, shoeAccent, outlineColor, steelToe = hasSteelToe, goldTrim = hasGoldTrim)
    draw3DSneaker(rFt, rKn, shoeColor, shoeAccent, outlineColor, steelToe = hasSteelToe, goldTrim = hasGoldTrim)

    // Left arm
    val isSleeveless = shirtId == "shirt_basketball_99"
    if (isSleeveless) {
        drawTattooedForearm(lSh, lEl, skinColor, skinShade, outlineColor)
    } else {
        draw3DLimb(lSh, lEl, 19f, shirtColor, shirtAccent, outlineColor)
    }
    drawTattooedForearm(lEl, lHa, skinColor, skinShade, outlineColor)

    // Torso
    val torsoAngle = atan2(pelvis.y - neck.y, pelvis.x - neck.x) * 180f / PI.toFloat() - 90f
    val torsoMid = Offset((neck.x + pelvis.x) * 0.5f, (neck.y + pelvis.y) * 0.5f)
    rotate(degrees = torsoAngle, pivot = torsoMid) {
        val tw = if (shirtId == "shirt_puffer_vest") 68f else 64f
        val th = hypot(pelvis.x - neck.x, pelvis.y - neck.y).coerceIn(55f, 92f)
        val topLeft = Offset(torsoMid.x - tw * 0.5f, torsoMid.y - th * 0.5f)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(shirtColor, shirtColor.copy(alpha = 0.92f), Color(0xFF0A0B0F)),
                startX = topLeft.x,
                endX = topLeft.x + tw,
            ),
            topLeft = topLeft,
            size = Size(tw, th),
            cornerRadius = CornerRadius(9f, 9f),
        )
        drawRect(
            color = Color.White.copy(alpha = 0.14f),
            topLeft = Offset(topLeft.x + 5f, topLeft.y + 4f),
            size = Size(13f, th - 8f),
        )
        when (shirtId) {
            "shirt_basketball_99" -> {
                drawRect(shirtAccent, Offset(topLeft.x + 12f, topLeft.y + 2f), Size(tw - 24f, 5f))
                drawRoundRect(shirtAccent, Offset(torsoMid.x - 12f, topLeft.y + th * 0.34f), Size(24f, 16f), CornerRadius(3f, 3f), style = Stroke(width = 3f))
            }
            "shirt_puffer_vest" -> {
                for (q in 1..3) {
                    val qy = topLeft.y + th * (q / 4.2f)
                    drawLine(outlineColor.copy(alpha = 0.55f), Offset(topLeft.x + 3f, qy), Offset(topLeft.x + tw - 3f, qy), strokeWidth = 2.5f)
                }
                drawLine(Color(0xFFE0E0E0), Offset(torsoMid.x, topLeft.y + 4f), Offset(torsoMid.x, topLeft.y + th - 6f), strokeWidth = 2.5f)
            }
            "shirt_graffiti_bomber" -> {
                drawRect(shirtAccent, Offset(topLeft.x + 2f, topLeft.y + th * 0.30f), Size(tw - 4f, 6f))
                drawLine(Color(0xFF29B6F6), Offset(topLeft.x + 12f, topLeft.y + th * 0.65f), Offset(topLeft.x + tw - 12f, topLeft.y + th * 0.48f), strokeWidth = 4f, cap = StrokeCap.Round)
                drawLine(Color(0xFFFFB300), Offset(topLeft.x + 18f, topLeft.y + th * 0.76f), Offset(topLeft.x + tw - 16f, topLeft.y + th * 0.62f), strokeWidth = 3f, cap = StrokeCap.Round)
            }
            "shirt_raiders_jersey" -> {
                drawRect(shirtAccent, Offset(topLeft.x + 2f, topLeft.y + th * 0.30f), Size(tw - 4f, 6f))
                drawRect(shirtAccent.copy(alpha = 0.65f), Offset(topLeft.x + 2f, topLeft.y + th * 0.42f), Size(tw - 4f, 4f))
                drawCircle(Color(0xFFB8C0CC), 7f, Offset(topLeft.x + tw * 0.72f, topLeft.y + th * 0.35f))
            }
            else -> {
                drawRect(shirtAccent, Offset(topLeft.x + 2f, topLeft.y + th * 0.30f), Size(tw - 4f, 6f))
            }
        }

        // Chains & Dog Tags
        when (accessoryId) {
            "acc_brass_dogtags" -> {
                drawLine(Color(0xFFB0BEC5), Offset(torsoMid.x - 14f, topLeft.y + 4f), Offset(torsoMid.x, topLeft.y + 22f), strokeWidth = 2.5f)
                drawLine(Color(0xFFB0BEC5), Offset(torsoMid.x + 14f, topLeft.y + 4f), Offset(torsoMid.x, topLeft.y + 22f), strokeWidth = 2.5f)
                drawRoundRect(accessoryColor, Offset(torsoMid.x - 8f, topLeft.y + 22f), Size(10f, 15f), CornerRadius(2f, 2f))
                drawRoundRect(Color(0xFFCFD8DC), Offset(torsoMid.x - 3f, topLeft.y + 25f), Size(10f, 15f), CornerRadius(2f, 2f))
            }
            "acc_rope_chain" -> {
                drawLine(Color(0xFFFFB300), Offset(torsoMid.x - 18f, topLeft.y + 4f), Offset(torsoMid.x, topLeft.y + 26f), strokeWidth = 5f)
                drawLine(Color(0xFFFFB300), Offset(torsoMid.x + 18f, topLeft.y + 4f), Offset(torsoMid.x, topLeft.y + 26f), strokeWidth = 5f)
                drawCircle(Color(0xFFFFD54F), 8.5f, Offset(torsoMid.x, topLeft.y + 33f))
                drawCircle(outlineColor, 8.5f, Offset(torsoMid.x, topLeft.y + 33f), style = Stroke(width = 1.8f))
            }
            "acc_cuban_link" -> {
                drawLine(Color(0xFFFFD54F), Offset(torsoMid.x - 20f, topLeft.y + 4f), Offset(torsoMid.x, topLeft.y + 25f), strokeWidth = 6.5f)
                drawLine(Color(0xFFFFD54F), Offset(torsoMid.x + 20f, topLeft.y + 4f), Offset(torsoMid.x, topLeft.y + 25f), strokeWidth = 6.5f)
                for (g in -2..2) {
                    drawCircle(Color(0xFFE0F7FA), 1.8f, Offset(torsoMid.x + g * 5f, topLeft.y + 21f - abs(g) * 4f))
                }
            }
            "acc_dollar_chain" -> {
                drawLine(Color(0xFFFFCA28), Offset(torsoMid.x - 19f, topLeft.y + 4f), Offset(torsoMid.x, topLeft.y + 26f), strokeWidth = 5.5f)
                drawLine(Color(0xFFFFCA28), Offset(torsoMid.x + 19f, topLeft.y + 4f), Offset(torsoMid.x, topLeft.y + 26f), strokeWidth = 5.5f)
                drawRoundRect(Color(0xFFFFD54F), Offset(torsoMid.x - 9f, topLeft.y + 26f), Size(18f, 18f), CornerRadius(3f, 3f))
                drawLine(Color(0xFF1A1C22), Offset(torsoMid.x, topLeft.y + 28f), Offset(torsoMid.x, topLeft.y + 42f), strokeWidth = 2.5f)
                drawLine(Color(0xFF1A1C22), Offset(torsoMid.x - 5f, topLeft.y + 32f), Offset(torsoMid.x + 5f, topLeft.y + 32f), strokeWidth = 2.5f)
                drawLine(Color(0xFF1A1C22), Offset(torsoMid.x - 5f, topLeft.y + 38f), Offset(torsoMid.x + 5f, topLeft.y + 38f), strokeWidth = 2.5f)
            }
            else -> {
                drawLine(Color(0xFFE6B422), Offset(torsoMid.x - 16f, topLeft.y + 4f), Offset(torsoMid.x, topLeft.y + 24f), strokeWidth = 3.5f)
                drawLine(Color(0xFFE6B422), Offset(torsoMid.x + 16f, topLeft.y + 4f), Offset(torsoMid.x, topLeft.y + 24f), strokeWidth = 3.5f)
                drawLine(Color(0xFFFFD54F), Offset(torsoMid.x, topLeft.y + 24f), Offset(torsoMid.x, topLeft.y + 40f), strokeWidth = 4f)
                drawLine(Color(0xFFFFD54F), Offset(torsoMid.x - 6f, topLeft.y + 30f), Offset(torsoMid.x + 6f, topLeft.y + 30f), strokeWidth = 3.5f)
            }
        }

        drawLine(Color(0xFF5C6B82), Offset(topLeft.x + 5f, topLeft.y + th - 6f), Offset(topLeft.x + tw - 5f, topLeft.y + th - 6f), strokeWidth = 2f)

        if (accessoryId == "acc_police_scanner") {
            val sx = topLeft.x + tw - 10f
            val sy = topLeft.y + th - 20f
            drawLine(Color(0xFF101318), Offset(sx + 10f, sy), Offset(sx + 10f, sy - 11f), strokeWidth = 3f, cap = StrokeCap.Round)
            drawRoundRect(Color(0xFF1F242D), Offset(sx, sy), Size(14f, 20f), CornerRadius(3f, 3f))
            drawRect(Color(0xFF76FF03).copy(alpha = 0.85f), Offset(sx + 2.5f, sy + 3f), Size(9f, 6f))
            val ledCol = if ((timeSec * 4f).toInt() % 2 == 0) Color(0xFFFF1744) else Color(0xFF00B0FF)
            drawCircle(ledCol, 2f, Offset(sx + 4f, sy + 14f))
            drawRoundRect(outlineColor, Offset(sx, sy), Size(14f, 20f), CornerRadius(3f, 3f), style = Stroke(width = 2f))
        }

        drawRoundRect(
            color = outlineColor,
            topLeft = topLeft,
            size = Size(tw, th),
            cornerRadius = CornerRadius(9f, 9f),
            style = Stroke(width = 3f),
        )
    }

    // Right arm
    if (isSleeveless) {
        drawTattooedForearm(rSh, rEl, skinColor, skinShade, outlineColor)
    } else {
        draw3DLimb(rSh, rEl, 19f, shirtColor, shirtAccent, outlineColor)
    }
    drawTattooedForearm(rEl, rHa, skinColor, skinShade, outlineColor)


    // 3D Head with Realistic Facial Shading, Glasses Glint, Layered Grey Beard & Hat
    val headAngle = atan2(neck.y - head.y, neck.x - head.x) * 180f / PI.toFloat() - 90f
    rotate(degrees = headAngle, pivot = head) {
        val hw = 112f
        val hh = 108f
        val hTop = Offset(head.x - hw * 0.5f, head.y - hh * 0.5f)

        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(skinColor, skinColor, skinShade),
                startX = hTop.x,
                endX = hTop.x + hw,
            ),
            topLeft = hTop,
            size = Size(hw, hh),
            cornerRadius = CornerRadius(12f, 12f),
        )
        // Subtle brow/cheekbone warm highlight
        drawOval(Color.White.copy(alpha = 0.14f), Offset(hTop.x + 8f, hTop.y + 10f), Size(18f, 10f))
        drawRoundRect(outlineColor, hTop, Size(hw, hh), CornerRadius(12f, 12f), style = Stroke(width = 3f))

        // Eyes (with natural blinking + directional gaze when roaming/watching)
        val eyeY = head.y - 4f
        val lx = head.x - 11f
        val rx = head.x + 11f
        val isLowMood = save.happiness < 40.0
        val isBlinking = !isSleeping && !isKnockedOut && !isFlailing && (timeSec % 4.3f) < 0.13f
        val pupilGazeX = ragdoll.lookDirectionBias * 2.4f
        val pupilGazeY = if (ragdoll.currentLifeActivity == RagdollPhysics.LifeActivity.LOOK_OUT_WINDOW) -1.0f else 0f
        if (isSleeping || isBlinking) {
            drawLine(outlineColor, Offset(lx - 5f, eyeY), Offset(lx + 5f, eyeY), strokeWidth = 3f)
            drawLine(outlineColor, Offset(rx - 5f, eyeY), Offset(rx + 5f, eyeY), strokeWidth = 3f)
        } else if (isKnockedOut) {
            drawLine(outlineColor, Offset(lx - 4f, eyeY - 4f), Offset(lx + 4f, eyeY + 4f), strokeWidth = 2.5f)
            drawLine(outlineColor, Offset(lx + 4f, eyeY - 4f), Offset(lx - 4f, eyeY + 4f), strokeWidth = 2.5f)
            drawLine(outlineColor, Offset(rx - 4f, eyeY - 4f), Offset(rx + 4f, eyeY + 4f), strokeWidth = 2.5f)
            drawLine(outlineColor, Offset(rx + 4f, eyeY - 4f), Offset(rx - 4f, eyeY + 4f), strokeWidth = 2.5f)
        } else if (isFlailing && isLowMood) {
            drawLine(outlineColor, Offset(lx - 5f, eyeY - 4f), Offset(lx + 3f, eyeY), strokeWidth = 2.6f)
            drawLine(outlineColor, Offset(lx + 3f, eyeY), Offset(lx - 5f, eyeY + 4f), strokeWidth = 2.6f)
            drawLine(outlineColor, Offset(rx + 5f, eyeY - 4f), Offset(rx - 3f, eyeY), strokeWidth = 2.6f)
            drawLine(outlineColor, Offset(rx - 3f, eyeY), Offset(rx + 5f, eyeY + 4f), strokeWidth = 2.6f)
            drawRect(Color(0xFF4FC3F7), Offset(lx - 8f, eyeY + 3f), Size(3f, 4f))
            drawRect(Color(0xFF4FC3F7), Offset(rx + 5f, eyeY + 3f), Size(3f, 4f))
        } else {
            drawCircle(Color.White, 5.5f, Offset(lx, eyeY))
            drawCircle(Color.White, 5.5f, Offset(rx, eyeY))
            drawCircle(outlineColor, 3f, Offset(lx + pupilGazeX, eyeY + pupilGazeY))
            drawCircle(outlineColor, 3f, Offset(rx + pupilGazeX, eyeY + pupilGazeY))
            drawCircle(Color.White, 1.1f, Offset(lx + pupilGazeX - 1f, eyeY + pupilGazeY - 1f))
            drawCircle(Color.White, 1.1f, Offset(rx + pupilGazeX - 1f, eyeY + pupilGazeY - 1f))
            if (isLowMood) {
                drawRect(Color(0xFF4FC3F7).copy(alpha = 0.8f), Offset(lx - 5f, eyeY + 5f), Size(3f, 3f))
            }
        }

        // Eyebrows
        val browTilt = when {
            isLowMood && isFlailing -> 4.8f
            isLowMood || save.hunger < 30.0 -> 3.2f
            else -> 0f
        }
        drawLine(Color(0xFF4A4E58), Offset(lx - 7f, eyeY - 10f - browTilt), Offset(lx + 6f, eyeY - 10f + browTilt), strokeWidth = 3.5f)
        drawLine(Color(0xFF4A4E58), Offset(rx - 6f, eyeY - 10f + browTilt), Offset(rx + 7f, eyeY - 10f - browTilt), strokeWidth = 3.5f)

        // Glasses with lens glint
        val isShades = accessoryId == "acc_shades"
        val lensColor = if (isShades) Color(0xFF141824).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.08f)
        val frameColor = if (isShades) accessoryColor else Color(0xFF12141A)
        drawRect(lensColor, Offset(lx - 9f, eyeY - 7f), Size(18f, 13f))
        drawRect(lensColor, Offset(rx - 9f, eyeY - 7f), Size(18f, 13f))
        drawLine(Color.White.copy(alpha = 0.28f), Offset(lx - 6f, eyeY - 5f), Offset(lx - 2f, eyeY + 4f), strokeWidth = 1.5f)
        drawLine(Color.White.copy(alpha = 0.28f), Offset(rx - 6f, eyeY - 5f), Offset(rx - 2f, eyeY + 4f), strokeWidth = 1.5f)
        drawRect(frameColor, Offset(lx - 9f, eyeY - 7f), Size(18f, 13f), style = Stroke(width = 3f))
        drawRect(frameColor, Offset(rx - 9f, eyeY - 7f), Size(18f, 13f), style = Stroke(width = 3f))
        drawLine(frameColor, Offset(lx + 9f, eyeY - 2f), Offset(rx - 9f, eyeY - 2f), strokeWidth = 3f)

        // Textured multi-layered grey beard
        val beardPath = Path().apply {
            moveTo(head.x - 28f, head.y + 4f)
            lineTo(head.x + 28f, head.y + 4f)
            lineTo(head.x + 25f, head.y + 34f)
            lineTo(head.x + 10f, head.y + 46f)
            lineTo(head.x, head.y + 49f)
            lineTo(head.x - 10f, head.y + 46f)
            lineTo(head.x - 25f, head.y + 34f)
            close()
        }
        drawPath(beardPath, Brush.verticalGradient(listOf(beardColor, beardDark), startY = head.y + 4f, endY = head.y + 49f))
        drawLine(beardHighlight, Offset(head.x - 18f, head.y + 16f), Offset(head.x - 13f, head.y + 38f), strokeWidth = 3.5f, cap = StrokeCap.Round)
        drawLine(beardHighlight, Offset(head.x - 4f, head.y + 22f), Offset(head.x - 2f, head.y + 43f), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(beardHighlight, Offset(head.x + 10f, head.y + 18f), Offset(head.x + 7f, head.y + 40f), strokeWidth = 3.5f, cap = StrokeCap.Round)
        drawPath(beardPath, outlineColor, style = Stroke(width = 2.8f))

        // Mouth
        if (isEating) {
            val chomp = 0.5f + 0.5f * sin(timeSec * 15f)
            val mouthH = 4f + chomp * 9f
            drawOval(Color(0xFF2B1712), Offset(head.x - 7f, head.y + 8f), Size(14f, mouthH))
            if (chomp > 0.45f) {
                drawRect(Color(0xFFF5F5F5), Offset(head.x - 4.5f, head.y + 8.5f), Size(9f, 2.5f))
            }
        } else if (isFlailing) {
            drawOval(Color(0xFF3A2C24), Offset(head.x - 5f, head.y + 10f), Size(10f, 8f))
        } else if (isLowMood) {
            drawLine(Color(0xFF3A2C24), Offset(head.x - 7f, head.y + 15f), Offset(head.x, head.y + 11f), strokeWidth = 3f)
            drawLine(Color(0xFF3A2C24), Offset(head.x, head.y + 11f), Offset(head.x + 7f, head.y + 15f), strokeWidth = 3f)
        } else {
            drawLine(Color(0xFF3A2C24), Offset(head.x - 7f, head.y + 13f), Offset(head.x + 7f, head.y + 13f), strokeWidth = 3f)
        }

        // Equipped Hat
        drawEquippedHat(head, hw, hatId, hatColor, hatAccent, outlineColor)

        // Headphones accessory
        if (accessoryId == "acc_headphones") {
            drawArc(
                color = accessoryColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(head.x - 34f, head.y - 38f),
                size = Size(68f, 54f),
                style = Stroke(width = 6f),
            )
            drawRoundRect(accessoryColor, Offset(head.x - 36f, head.y - 12f), Size(11f, 22f), CornerRadius(4f, 4f))
            drawRoundRect(accessoryColor, Offset(head.x + 25f, head.y - 12f), Size(11f, 22f), CornerRadius(4f, 4f))
        }

        // Bubblegum or Herbal Incense
        if (accessoryId == "acc_bubblegum") {
            val bubbleR = 7f + 4f * sin(timeSec * 3.5f)
            drawCircle(Color(0xFFFF4081).copy(alpha = 0.85f), bubbleR, Offset(head.x + 10f, head.y + 14f))
            drawCircle(Color.White.copy(alpha = 0.6f), bubbleR * 0.3f, Offset(head.x + 8f, head.y + 11f))
        } else if (accessoryId == "acc_herbal_incense") {
            drawLine(Color(0xFF8D6E63), Offset(head.x + 6f, head.y + 14f), Offset(head.x + 22f, head.y + 19f), strokeWidth = 3f)
            drawCircle(Color(0xFF26A69A), 3f, Offset(head.x + 22f, head.y + 19f))
            val drift = sin(timeSec * 4f) * 5f
            drawCircle(Color(0xFFB2DFDB).copy(alpha = 0.45f), 5f, Offset(head.x + 24f + drift, head.y + 4f))
            drawCircle(Color(0xFFB2DFDB).copy(alpha = 0.25f), 7f, Offset(head.x + 26f - drift, head.y - 12f))
        }
    }

    // Foreground Collectible / Arcade Props held cleanly in Krappy's hands below his beard
    val propAnchorX = (lHa.x + rHa.x) * 0.5f
    val propAnchorY = maxOf((lHa.y + rHa.y) * 0.5f + 8f, neck.y + 38f)

    if (hasPaperPlate) {
        val plateX = propAnchorX
        val plateY = propAnchorY + 2f
        val plateW = 94f
        val plateH = 26f
        // Drop shadow under paper plate
        drawOval(
            color = Color.Black.copy(alpha = 0.28f),
            topLeft = Offset(plateX - plateW * 0.48f, plateY - plateH * 0.3f + 5f),
            size = Size(plateW * 0.96f, plateH * 0.85f),
        )
        // Outer white disposable paper plate body
        drawOval(
            brush = Brush.verticalGradient(
                listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9), Color(0xFFE2E8F0)),
                startY = plateY - plateH * 0.5f,
                endY = plateY + plateH * 0.5f,
            ),
            topLeft = Offset(plateX - plateW * 0.5f, plateY - plateH * 0.5f),
            size = Size(plateW, plateH),
        )
        // Fluted/pleated rim ridges around paper plate edge
        for (i in 0..13) {
            val angle = (i / 14f) * (2f * PI.toFloat())
            val rx1 = plateX + cos(angle) * (plateW * 0.40f)
            val ry1 = plateY + sin(angle) * (plateH * 0.36f)
            val rx2 = plateX + cos(angle) * (plateW * 0.49f)
            val ry2 = plateY + sin(angle) * (plateH * 0.48f)
            drawLine(Color(0xFFCBD5E1), Offset(rx1, ry1), Offset(rx2, ry2), strokeWidth = 1.6f)
        }
        // Inner circular plate pressing groove
        drawOval(
            color = Color(0xFFCBD5E1),
            topLeft = Offset(plateX - plateW * 0.34f, plateY - plateH * 0.31f),
            size = Size(plateW * 0.68f, plateH * 0.62f),
            style = Stroke(width = 1.8f),
        )
        drawOval(
            color = outlineColor,
            topLeft = Offset(plateX - plateW * 0.5f, plateY - plateH * 0.5f),
            size = Size(plateW, plateH),
            style = Stroke(width = 2.4f),
        )
        if (holdingBunOnPlate) {
            drawRoundRect(
                color = Color(0xFFE0A96D),
                topLeft = Offset(plateX - 24f, plateY - 16f),
                size = Size(48f, 18f),
                cornerRadius = CornerRadius(8f, 8f),
            )
            drawLine(Color(0xFFC68B50), Offset(plateX - 18f, plateY - 7f), Offset(plateX + 18f, plateY - 7f), strokeWidth = 3.5f)
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(plateX - 24f, plateY - 16f),
                size = Size(48f, 18f),
                cornerRadius = CornerRadius(8f, 8f),
                style = Stroke(2.2f),
            )
        }
        // Gripping thumbs on left/right rim of plate
        drawCircle(skinColor, 6.5f, Offset(plateX - plateW * 0.45f, plateY))
        drawCircle(outlineColor, 6.5f, Offset(plateX - plateW * 0.45f, plateY), style = Stroke(2f))
        drawCircle(skinColor, 6.5f, Offset(plateX + plateW * 0.45f, plateY))
        drawCircle(outlineColor, 6.5f, Offset(plateX + plateW * 0.45f, plateY), style = Stroke(2f))
    }

    if (hasOpenMoneyBag) {
        val bagX = if (hasDiceCup) lHa.x else propAnchorX
        val bagY = if (hasDiceCup) maxOf(lHa.y + 8f, neck.y + 38f) else propAnchorY
        val bagW = if (hasDiceCup) 46f else 62f
        val bagH = if (hasDiceCup) 42f else 50f

        // Open flared burlap sack body
        val sackPath = Path().apply {
            moveTo(bagX - bagW * 0.36f, bagY - bagH * 0.34f)
            lineTo(bagX + bagW * 0.36f, bagY - bagH * 0.34f)
            lineTo(bagX + bagW * 0.50f, bagY + bagH * 0.34f)
            lineTo(bagX + bagW * 0.36f, bagY + bagH * 0.52f)
            lineTo(bagX - bagW * 0.36f, bagY + bagH * 0.52f)
            lineTo(bagX - bagW * 0.50f, bagY + bagH * 0.34f)
            close()
        }
        drawPath(
            path = sackPath,
            brush = Brush.verticalGradient(
                listOf(Color(0xFFE09F3E), Color(0xFFD97706), Color(0xFF92400E)),
                startY = bagY - bagH * 0.4f,
                endY = bagY + bagH * 0.52f,
            ),
        )
        drawPath(sackPath, outlineColor, style = Stroke(2.6f))

        // Open mouth oval facing up to catch bills & loot
        val mouthW = bagW * 0.86f
        val mouthH = 18f
        val mouthTop = bagY - bagH * 0.46f
        drawOval(
            color = Color(0xFFF59E0B),
            topLeft = Offset(bagX - mouthW * 0.54f, mouthTop - 2f),
            size = Size(mouthW * 1.08f, mouthH + 4f),
        )
        drawOval(
            color = Color(0xFF0F172A),
            topLeft = Offset(bagX - mouthW * 0.46f, mouthTop + 1f),
            size = Size(mouthW * 0.92f, mouthH - 2f),
        )
        drawOval(
            color = outlineColor,
            topLeft = Offset(bagX - mouthW * 0.54f, mouthTop - 2f),
            size = Size(mouthW * 1.08f, mouthH + 4f),
            style = Stroke(2.2f),
        )

        // Dollar bills & gold coins peeking inside open sack mouth
        drawRect(Color(0xFF4ADE80), Offset(bagX - 15f, mouthTop - 7f), Size(18f, 11f))
        drawRect(Color(0xFF166534), Offset(bagX - 15f, mouthTop - 7f), Size(18f, 11f), style = Stroke(1.6f))
        drawCircle(Color(0xFFFDE047), 5.5f, Offset(bagX + 9f, mouthTop - 1f))
        drawCircle(Color(0xFFB45309), 5.5f, Offset(bagX + 9f, mouthTop - 1f), style = Stroke(1.5f))

        // Tie cord collar just below open mouth
        drawLine(
            color = Color(0xFF78350F),
            start = Offset(bagX - bagW * 0.34f, mouthTop + mouthH + 1f),
            end = Offset(bagX + bagW * 0.34f, mouthTop + mouthH + 1f),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round,
        )

        // Gold "$" badge on front of burlap money bag
        val emblemY = bagY + bagH * 0.16f
        drawCircle(Color(0xFFFEF08A), 10.5f, Offset(bagX, emblemY))
        drawCircle(Color(0xFFB45309), 10.5f, Offset(bagX, emblemY), style = Stroke(2f))
        drawLine(Color(0xFF166534), Offset(bagX, emblemY - 7f), Offset(bagX, emblemY + 7f), strokeWidth = 2.4f)
        drawLine(Color(0xFF166534), Offset(bagX - 4f, emblemY - 3f), Offset(bagX + 4f, emblemY - 3f), strokeWidth = 2.2f)
        drawLine(Color(0xFF166534), Offset(bagX - 4f, emblemY + 3f), Offset(bagX + 4f, emblemY + 3f), strokeWidth = 2.2f)

        // Hands gripping open sack rim
        if (!hasDiceCup) {
            drawCircle(skinColor, 6.5f, Offset(bagX - mouthW * 0.52f, mouthTop + mouthH * 0.5f))
            drawCircle(outlineColor, 6.5f, Offset(bagX - mouthW * 0.52f, mouthTop + mouthH * 0.5f), style = Stroke(2f))
            drawCircle(skinColor, 6.5f, Offset(bagX + mouthW * 0.52f, mouthTop + mouthH * 0.5f))
            drawCircle(outlineColor, 6.5f, Offset(bagX + mouthW * 0.52f, mouthTop + mouthH * 0.5f), style = Stroke(2f))
        }
    }

    if (hasDiceCup) {
        val cupX = rHa.x + 6f
        val cupY = maxOf(rHa.y, neck.y + 34f)
        val cupColor = if (diceCupCallHigh) Color(0xFFB45309) else Color(0xFF0369A1)
        val cupPath = Path().apply {
            moveTo(cupX - 24f, cupY - 22f)
            lineTo(cupX + 24f, cupY - 22f)
            lineTo(cupX + 16f, cupY + 20f)
            lineTo(cupX - 16f, cupY + 20f)
            close()
        }
        drawPath(cupPath, cupColor)
        drawPath(cupPath, outlineColor, style = Stroke(2.6f))
        drawOval(Color(0xFF0F172A), Offset(cupX - 22f, cupY - 26f), Size(44f, 10f))
        drawOval(outlineColor, Offset(cupX - 22f, cupY - 26f), Size(44f, 10f), style = Stroke(2f))
        drawCircle(skinColor, 6.5f, Offset(cupX - 18f, cupY + 2f))
        drawCircle(outlineColor, 6.5f, Offset(cupX - 18f, cupY + 2f), style = Stroke(2f))
    }

    if (isHoldingMic) {
        // Dynamic hand-held vocal performance microphone
        val micX = rHa.x + 8f
        val micY = minOf(rHa.y - 12f, head.y + 16f)

        // Dynamic mic cable dropping from handle base down to floor
        val cablePath = Path().apply {
            moveTo(micX - 2f, micY + 30f)
            cubicTo(
                micX - 18f, micY + 54f,
                micX + 16f, floorY - 18f,
                micX - 8f, floorY,
            )
        }
        drawPath(cablePath, Color(0xFF1E293B), style = Stroke(width = 3.2f, cap = StrokeCap.Round))
        drawPath(cablePath, outlineColor, style = Stroke(width = 1.4f, cap = StrokeCap.Round))

        // Mic handle (tapered matte black & chrome body)
        val handlePath = Path().apply {
            moveTo(micX - 4.5f, micY + 6f)
            lineTo(micX + 4.5f, micY + 6f)
            lineTo(micX + 3f, micY + 30f)
            lineTo(micX - 3f, micY + 30f)
            close()
        }
        drawPath(handlePath, Brush.horizontalGradient(listOf(Color(0xFF1E293B), Color(0xFF475569), Color(0xFF0F172A)), micX - 5f, micX + 5f))
        drawPath(handlePath, outlineColor, style = Stroke(1.8f))

        // Chrome collar ring
        drawRect(Color(0xFFE2E8F0), Offset(micX - 4.5f, micY + 3f), Size(9f, 4f))
        drawRect(outlineColor, Offset(micX - 4.5f, micY + 3f), Size(9f, 4f), style = Stroke(1.2f))

        // Spherical mesh wire dome grill
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color.White, Color(0xFFCBD5E1), Color(0xFF64748B), Color(0xFF1E293B)),
                center = Offset(micX - 2f, micY - 5f),
                radius = 11f,
            ),
            topLeft = Offset(micX - 9f, micY - 12f),
            size = Size(18f, 17f),
        )
        // Mesh wire grill texture
        drawLine(Color(0xFF475569), Offset(micX - 7f, micY - 4f), Offset(micX + 7f, micY - 4f), strokeWidth = 1.2f)
        drawLine(Color(0xFF475569), Offset(micX, micY - 11f), Offset(micX, micY + 3f), strokeWidth = 1.2f)
        drawOval(outlineColor, Offset(micX - 9f, micY - 12f), Size(18f, 17f), style = Stroke(2f))

        // Golden acoustic singing pulse wave radiating from mic
        val pulseR = 12f + (timeSec * 24f % 18f)
        val pulseAlpha = (1f - (pulseR - 12f) / 18f).coerceIn(0f, 0.75f)
        drawCircle(Color(0xFFFBBF24).copy(alpha = pulseAlpha), pulseR, Offset(micX, micY - 4f), style = Stroke(1.8f))

        // Fingers curled tightly around mic handle
        drawCircle(skinColor, 6f, Offset(micX - 2f, micY + 12f))
        drawCircle(outlineColor, 6f, Offset(micX - 2f, micY + 12f), style = Stroke(1.8f))
        drawCircle(skinColor, 5.5f, Offset(micX + 1f, micY + 19f))
        drawCircle(outlineColor, 5.5f, Offset(micX + 1f, micY + 19f), style = Stroke(1.8f))
    }

    if (isHoldingSprayCan && !hasOpenMoneyBag && !hasPaperPlate && !hasDiceCup && !isHoldingMic && !hasGarbageBag) {
        val dir = if (rHa.x >= head.x - 4f) 1f else -1f
        val canCenterX = rHa.x + dir * 4f
        val canCenterY = rHa.y - 4f
        val canW = 13f
        val canH = 26f

        // Cylinder body with vertical metallic + colored paint label
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF1F2937), sprayCanColor, sprayCanColor.copy(alpha = 0.82f), Color(0xFF111827)),
                startX = canCenterX - canW * 0.5f,
                endX = canCenterX + canW * 0.5f,
            ),
            topLeft = Offset(canCenterX - canW * 0.5f, canCenterY - canH * 0.45f),
            size = Size(canW, canH),
            cornerRadius = CornerRadius(3f, 3f),
        )
        // Label accent band & tag drip stripe
        drawRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(canCenterX - canW * 0.48f, canCenterY - 2f),
            size = Size(canW * 0.96f, 6.5f),
        )
        drawRect(
            color = Color(0xFFFDE047),
            topLeft = Offset(canCenterX - canW * 0.36f, canCenterY - 0.5f),
            size = Size(canW * 0.72f, 3f),
        )
        // Brushed aluminum shoulder dome
        drawArc(
            color = Color(0xFFE2E8F0),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(canCenterX - canW * 0.46f, canCenterY - canH * 0.62f),
            size = Size(canW * 0.92f, 10f),
        )
        // Pressurized plastic spray nozzle cap & orifice dot
        val nozzleLeft = canCenterX - 3.6f
        val nozzleTop = canCenterY - canH * 0.78f
        drawRect(
            color = Color.White,
            topLeft = Offset(nozzleLeft, nozzleTop),
            size = Size(7.2f, 6f),
        )
        drawRect(
            color = Color(0xFF111827),
            topLeft = Offset(if (dir > 0f) nozzleLeft + 4.4f else nozzleLeft + 0.6f, nozzleTop + 1.5f),
            size = Size(2.4f, 2.4f),
        )
        // Metallic cylinder outline
        drawRoundRect(
            color = outlineColor,
            topLeft = Offset(canCenterX - canW * 0.5f, canCenterY - canH * 0.45f),
            size = Size(canW, canH),
            cornerRadius = CornerRadius(3f, 3f),
            style = Stroke(1.8f),
        )
        // Grip fingers holding cylinder
        drawCircle(skinColor, 5.2f, Offset(canCenterX - dir * 1.5f, canCenterY + 3f))
        drawCircle(outlineColor, 5.2f, Offset(canCenterX - dir * 1.5f, canCenterY + 3f), style = Stroke(1.6f))

        // Active aerosol spray fan & floating droplets bursting out of the nozzle
        if (isActivelySpraying) {
            val nozzleX = if (dir > 0f) nozzleLeft + 7.5f else nozzleLeft - 0.5f
            val nozzleY = nozzleTop + 2.5f
            val pulse = 0.65f + 0.35f * sin(timeSec * 36f)
            val fanPath = Path().apply {
                moveTo(nozzleX, nozzleY)
                lineTo(nozzleX + dir * (28f + pulse * 10f), nozzleY - 14f)
                lineTo(nozzleX + dir * (32f + pulse * 12f), nozzleY + 12f)
                close()
            }
            drawPath(
                path = fanPath,
                brush = Brush.horizontalGradient(
                    if (dir > 0f) {
                        listOf(sprayCanColor.copy(alpha = 0.72f), sprayCanColor.copy(alpha = 0.08f))
                    } else {
                        listOf(sprayCanColor.copy(alpha = 0.08f), sprayCanColor.copy(alpha = 0.72f))
                    },
                ),
            )
            for (dIdx in 0..4) {
                val frac = ((timeSec * 5.2f + dIdx * 0.21f) % 1f)
                val mx = nozzleX + dir * (8f + frac * 28f)
                val my = nozzleY + (dIdx - 2) * (3.8f * frac)
                drawCircle(
                    color = sprayCanColor.copy(alpha = (1f - frac).coerceIn(0f, 0.85f)),
                    radius = 1.8f + (dIdx % 2) * 0.9f,
                    center = Offset(mx, my),
                )
            }
        }
    }

    if (hasGarbageBag) {
        val bagX = propAnchorX
        val bagY = propAnchorY + 4f
        val fillBonusW = minOf(garbageBagFillCount * 3.5f, 24f)
        val fillBonusH = minOf(garbageBagFillCount * 2.8f, 20f)
        val bagW = 54f + fillBonusW
        val bagH = 58f + fillBonusH

        // Heavy-duty black contractor garbage bag body with bulges
        val bagPath = Path().apply {
            moveTo(bagX - bagW * 0.28f, bagY - bagH * 0.44f) // gathered neck left
            // bulge out top left
            cubicTo(
                bagX - bagW * 0.48f, bagY - bagH * 0.25f,
                bagX - bagW * 0.55f, bagY + bagH * 0.15f,
                bagX - bagW * 0.42f, bagY + bagH * 0.45f,
            )
            // bottom curve
            cubicTo(
                bagX - bagW * 0.25f, bagY + bagH * 0.54f,
                bagX + bagW * 0.25f, bagY + bagH * 0.54f,
                bagX + bagW * 0.42f, bagY + bagH * 0.45f,
            )
            // bulge out top right
            cubicTo(
                bagX + bagW * 0.55f, bagY + bagH * 0.15f,
                bagX + bagW * 0.48f, bagY - bagH * 0.25f,
                bagX + bagW * 0.28f, bagY - bagH * 0.44f, // gathered neck right
            )
            close()
        }

        // Heavy contractor poly-sheen gradient
        drawPath(
            path = bagPath,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF334155), Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF020617)),
                startY = bagY - bagH * 0.5f,
                endY = bagY + bagH * 0.55f,
            ),
        )
        drawPath(bagPath, outlineColor, style = Stroke(2.4f))

        // Plastic sheen highlight creases
        val creasePath = Path().apply {
            moveTo(bagX - bagW * 0.24f, bagY - bagH * 0.30f)
            cubicTo(
                bagX - bagW * 0.32f, bagY,
                bagX - bagW * 0.12f, bagY + bagH * 0.26f,
                bagX - bagW * 0.22f, bagY + bagH * 0.42f,
            )
            moveTo(bagX + bagW * 0.15f, bagY - bagH * 0.26f)
            cubicTo(
                bagX + bagW * 0.32f, bagY - 4f,
                bagX + bagW * 0.22f, bagY + bagH * 0.22f,
                bagX + bagW * 0.34f, bagY + bagH * 0.38f,
            )
        }
        drawPath(creasePath, Color(0xFF64748B).copy(alpha = 0.55f), style = Stroke(2.0f, cap = StrokeCap.Round))

        // Gathered neck with cinch pleats
        val neckTop = bagY - bagH * 0.44f
        drawOval(
            brush = Brush.horizontalGradient(listOf(Color(0xFF1E293B), Color(0xFF475569), Color(0xFF0F172A))),
            topLeft = Offset(bagX - 16f, neckTop - 8f),
            size = Size(32f, 14f),
        )
        drawOval(outlineColor, Offset(bagX - 16f, neckTop - 8f), Size(32f, 14f), style = Stroke(1.8f))

        // Bright yellow drawstring ribbon / tie cord cinch hanging down
        val tiePath = Path().apply {
            moveTo(bagX - 6f, neckTop)
            cubicTo(bagX - 12f, neckTop + 8f, bagX - 4f, neckTop + 18f, bagX - 10f, neckTop + 24f)
            moveTo(bagX + 4f, neckTop)
            cubicTo(bagX + 10f, neckTop + 9f, bagX + 5f, neckTop + 16f, bagX + 8f, neckTop + 22f)
        }
        drawPath(tiePath, Color(0xFFFACC15), style = Stroke(2.8f, cap = StrokeCap.Round))
        drawPath(tiePath, Color(0xFFCA8A04), style = Stroke(1.2f, cap = StrokeCap.Round))

        // Items lump / trash peeking if filled
        if (garbageBagFillCount > 0) {
            // Fill badge in center of bag
            drawCircle(Color(0xFF0F172A).copy(alpha = 0.85f), 10.5f, Offset(bagX, bagY + bagH * 0.05f))
            drawCircle(Color(0xFF38BDF8), 10.5f, Offset(bagX, bagY + bagH * 0.05f), style = Stroke(1.5f))
            // Small salvage icon or text dot
            drawCircle(Color(0xFFFBBF24), 3.5f, Offset(bagX, bagY + bagH * 0.05f))
        }

        // Krappy's hands gripping the neck / bag side
        drawCircle(skinColor, 6f, Offset(bagX - 14f, neckTop + 4f))
        drawCircle(outlineColor, 6f, Offset(bagX - 14f, neckTop + 4f), style = Stroke(1.8f))
        drawCircle(skinColor, 6f, Offset(bagX + 14f, neckTop + 4f))
        drawCircle(outlineColor, 6f, Offset(bagX + 14f, neckTop + 4f), style = Stroke(1.8f))
    }
}

private fun DrawScope.drawStatusParticles(
    ragdoll: RagdollPhysics,
    hygiene: Double,
    isSleeping: Boolean,
    washBurstActive: Boolean,
    feedBurstActive: Boolean,
    timeSec: Float,
    textMeasurer: TextMeasurer,
    textCache: CanvasTextCache? = null,
) {
    if (ragdoll.nodes.isEmpty()) return
    val head = ragdoll.nodes[RagdollPhysics.HEAD]

    if (hygiene < 28.0) {
        for (i in 0..2) {
            val sx = head.x - 22f + i * 22f
            val sy = head.y - 48f - ((timeSec * 24f + i * 11f) % 28f)
            drawRect(Color(0xFF7CB342).copy(alpha = 0.85f), Offset(sx, sy), Size(5f, 5f))
        }
    }

    if (isSleeping) {
        val zOff = (timeSec * 22f) % 30f
        val zzzMeasured = textCache?.measure(
            textMeasurer = textMeasurer,
            text = "Zzz",
            fontSizeSp = 14f,
            bold = true,
            color = Color(0xFF81D4FA),
            maxWidthPx = size.width.coerceAtLeast(100f).toInt(),
        ) ?: textMeasurer.measure(
            text = "Zzz",
            style = TextStyle(
                color = Color(0xFF81D4FA),
                fontSize = 14.sp,
                fontFamily = SilkscreenFamily,
                fontWeight = FontWeight.Bold,
            ),
            constraints = Constraints(maxWidth = size.width.coerceAtLeast(100f).toInt()),
        )
        drawText(
            textLayoutResult = zzzMeasured,
            color = Color(0xFF81D4FA),
            topLeft = Offset(head.x + 24f, head.y - 48f - zOff),
        )
    }

    if (washBurstActive) {
        for (i in 0..7) {
            val angle = i * (PI / 4.0) + timeSec * 3.0
            val r = 38f + (i % 3) * 14f
            val bx = head.x + (cos(angle) * r).toFloat()
            val by = head.y + 30f + (sin(angle) * r).toFloat()
            drawCircle(Color(0xFF80DEEA).copy(alpha = 0.75f), 7f, Offset(bx, by))
            drawCircle(Color.White, 7f, Offset(bx, by), style = Stroke(width = 1.5f))
        }
    }

    if (feedBurstActive) {
        for (i in 0..5) {
            val fx = head.x - 24f + i * 10f
            val fy = head.y + 20f - ((timeSec * 45f + i * 7f) % 26f)
            drawRect(Color(0xFFFFB300), Offset(fx, fy), Size(6f, 6f))
        }
    }
}

private fun DrawScope.drawProceduralStreetArtPiece(
    piece: ProceduralStreetArtPiece,
    centerX: Float,
    centerY: Float,
    timeSec: Float,
    isTagModeActive: Boolean,
    isActiveTarget: Boolean,
    textMeasurer: TextMeasurer?,
    textCache: CanvasTextCache?,
) {
    val halfW = piece.widthPx * 0.5f
    val halfH = piece.heightPx * 0.5f
    val topLeft = Offset(centerX - halfW, centerY - halfH)
    val boxSize = Size(piece.widthPx, piece.heightPx)

    val primary = parseHexColor(piece.primaryHex)
    val secondary = parseHexColor(piece.secondaryHex)
    val accent = parseHexColor(piece.accentHex)
    val rival = piece.rivalGang
    val rivalPrimary = rival?.let { parseHexColor(it.primaryHex) }
    val rivalSecondary = rival?.let { parseHexColor(it.secondaryHex) }
    val freshness = if (piece.isTagged) piece.paintFreshness.coerceIn(0f, 1f) else 1f
    val fadeAlphaMult = if (piece.isTagged) (0.22f + 0.78f * freshness) else 1f

    val riskColor = when {
        rivalPrimary != null -> rivalPrimary
        piece.isFading -> Color(0xFFFFB300)
        piece.riskZone.isBusyArea -> Color(0xFFFF3D57)
        piece.riskZone.riskMultiplier > 0.8f -> Color(0xFFFFB300)
        else -> Color(0xFF4ADE80)
    }

    val pulse = 0.55f + 0.45f * sin(timeSec * 5.2f)
    if (!piece.isTagged) {
        val frameAlpha = if (isActiveTarget) {
            0.94f
        } else if (rival != null) {
            0.60f + 0.35f * pulse
        } else if (isTagModeActive) {
            0.45f + 0.35f * pulse
        } else {
            0.32f
        }
        val frameColor = if (isActiveTarget) Color(0xFFFFEA00) else riskColor
        drawRoundRect(
            color = (rivalPrimary ?: Color(0xFF0A0D13)).copy(alpha = if (rival != null) 0.24f else 0.34f),
            topLeft = topLeft,
            size = boxSize,
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = frameColor.copy(alpha = frameAlpha),
            topLeft = topLeft,
            size = boxSize,
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = if (isActiveTarget || rival != null) 2.3f else 1.5f),
        )
    } else {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    primary.copy(alpha = 0.32f * freshness),
                    primary.copy(alpha = 0.06f * freshness),
                    Color.Transparent,
                ),
                center = Offset(centerX, centerY),
                radius = halfW * 1.25f,
            ),
            radius = halfW * 1.25f,
            center = Offset(centerX, centerY),
        )
        if (piece.isFading) {
            drawRoundRect(
                color = Color(0xFFFFB300).copy(alpha = 0.30f + 0.35f * pulse),
                topLeft = topLeft,
                size = boxSize,
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 1.6f),
            )
        }
    }

    // Rival gang overpaint tag underneath player's reclaim spray strokes
    if (rival != null && !piece.isTagged && rivalPrimary != null && rivalSecondary != null) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(rivalPrimary.copy(alpha = 0.40f), rivalSecondary.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(centerX, centerY),
                radius = halfW * 1.15f,
            ),
            radius = halfW * 1.15f,
            center = Offset(centerX, centerY),
        )
        // Bold gang X-slash & emblem streaks over the brick surface
        drawLine(
            color = rivalPrimary.copy(alpha = 0.88f),
            start = Offset(centerX - halfW * 0.70f, centerY - halfH * 0.62f),
            end = Offset(centerX + halfW * 0.70f, centerY + halfH * 0.62f),
            strokeWidth = 6.5f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = rivalSecondary.copy(alpha = 0.88f),
            start = Offset(centerX + halfW * 0.70f, centerY - halfH * 0.62f),
            end = Offset(centerX - halfW * 0.70f, centerY + halfH * 0.62f),
            strokeWidth = 6.5f,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = rivalPrimary.copy(alpha = 0.76f),
            radius = minOf(halfW, halfH) * 0.42f,
            center = Offset(centerX, centerY),
            style = Stroke(width = 3.2f),
        )
        // Rival paint drips
        for (i in -1..1) {
            val dx = centerX + i * halfW * 0.36f
            drawLine(
                color = rivalPrimary.copy(alpha = 0.78f),
                start = Offset(dx, centerY + halfH * 0.2f),
                end = Offset(dx, centerY + halfH * 0.74f),
                strokeWidth = 2.8f,
                cap = StrokeCap.Round,
            )
        }
    }

    // Draw procedural elements: faint blueprint guide before revealed, full vivid paint once revealed, fading with freshness
    val progress = if (piece.isTagged) 1f else piece.completionProgress
    if (progress > 0.03f) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    primary.copy(alpha = 0.28f * progress * fadeAlphaMult),
                    secondary.copy(alpha = 0.14f * progress * fadeAlphaMult),
                    Color.Transparent,
                ),
                center = Offset(centerX, centerY),
                radius = halfW * (0.55f + 0.55f * progress),
            ),
            radius = halfW * (0.55f + 0.55f * progress),
            center = Offset(centerX, centerY),
        )
    }

    piece.elements.forEach { el ->
        val isRevealed = progress >= el.revealThreshold
        if (!isRevealed && (piece.isTagged || rival != null)) return@forEach
        val col = when (el.colorSlot) {
            0 -> primary
            1 -> secondary
            else -> accent
        }
        val paintColor = if (isRevealed) {
            col.copy(alpha = 0.94f * fadeAlphaMult)
        } else {
            Color(0xFFCFD8DC).copy(alpha = 0.20f)
        }
        val x1 = centerX + el.x1Norm * piece.widthPx
        val y1 = centerY + el.y1Norm * piece.heightPx
        val x2 = centerX + el.x2Norm * piece.widthPx
        val y2 = centerY + el.y2Norm * piece.heightPx
        val rad = el.radiusNorm * minOf(piece.widthPx, piece.heightPx)

        when (el.kind) {
            ProceduralStrokeKind.SPLAT -> {
                if (isRevealed) {
                    drawCircle(paintColor, rad, Offset(x1, y1))
                }
            }
            ProceduralStrokeKind.LINE -> {
                drawLine(
                    color = paintColor,
                    start = Offset(x1, y1),
                    end = Offset(x2, y2),
                    strokeWidth = if (isRevealed) el.strokeWidth else 1.5f,
                    cap = StrokeCap.Round,
                )
            }
            ProceduralStrokeKind.RING -> {
                drawCircle(
                    color = paintColor,
                    radius = rad,
                    center = Offset(x1, y1),
                    style = Stroke(width = if (isRevealed) el.strokeWidth else 1.4f),
                )
            }
            ProceduralStrokeKind.DIAMOND -> {
                val path = Path().apply {
                    moveTo(x1, y1 - rad)
                    lineTo(x1 + rad, y1)
                    lineTo(x1, y1 + rad)
                    lineTo(x1 - rad, y1)
                    close()
                }
                if (isRevealed) {
                    drawPath(path, paintColor.copy(alpha = 0.35f * fadeAlphaMult))
                }
                drawPath(path, paintColor, style = Stroke(width = if (isRevealed) el.strokeWidth else 1.4f))
            }
            ProceduralStrokeKind.CROWN_SPIKE -> {
                val path = Path().apply {
                    moveTo(x1 - rad * 0.9f, y1 + rad * 0.55f)
                    lineTo(x1 - rad, y1 - rad * 0.45f)
                    lineTo(x1 - rad * 0.42f, y1 + rad * 0.05f)
                    lineTo(x1, y1 - rad * 0.72f)
                    lineTo(x1 + rad * 0.42f, y1 + rad * 0.05f)
                    lineTo(x1 + rad, y1 - rad * 0.45f)
                    lineTo(x1 + rad * 0.9f, y1 + rad * 0.55f)
                    close()
                }
                if (isRevealed) {
                    drawPath(path, paintColor.copy(alpha = 0.45f * fadeAlphaMult))
                }
                drawPath(path, paintColor, style = Stroke(width = if (isRevealed) el.strokeWidth else 1.5f))
            }
            ProceduralStrokeKind.DRIP -> {
                if (isRevealed) {
                    drawLine(
                        color = paintColor,
                        start = Offset(x1, y1),
                        end = Offset(x2, y2),
                        strokeWidth = el.strokeWidth,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(paintColor, el.strokeWidth * 0.65f, Offset(x2, y2))
                }
            }
        }
    }

    // Subtle weathering & peeling brick streaks as claimed tags fade over time
    if (piece.isTagged && freshness < 0.72f) {
        val wearAlpha = ((0.72f - freshness) / 0.72f).coerceIn(0.15f, 0.75f)
        val mortarColor = Color(0xFF1A1E29).copy(alpha = wearAlpha)
        drawLine(
            color = mortarColor,
            start = Offset(centerX - halfW * 0.7f, centerY - halfH * 0.25f),
            end = Offset(centerX + halfW * 0.65f, centerY - halfH * 0.25f),
            strokeWidth = 3f,
        )
        drawLine(
            color = mortarColor,
            start = Offset(centerX - halfW * 0.6f, centerY + halfH * 0.28f),
            end = Offset(centerX + halfW * 0.7f, centerY + halfH * 0.28f),
            strokeWidth = 3.2f,
        )
    }

    // Progress/Freshness bars & zone/reclaim/fade badges
    val barW = piece.widthPx - 12f
    val barLeft = centerX - barW * 0.5f
    val barTop = centerY + halfH + 4f
    if (!piece.isTagged) {
        if (piece.completionProgress > 0.01f) {
            drawRect(Color(0xFF0A0C12).copy(alpha = 0.88f), Offset(barLeft, barTop), Size(barW, 5f))
            drawRect(primary, Offset(barLeft, barTop), Size(barW * piece.completionProgress.coerceIn(0f, 1f), 5f))
        }
        if (textMeasurer != null) {
            val badgeText = when {
                rival != null && piece.completionProgress > 0.01f ->
                    "RECLAIM ${(piece.completionProgress * 100).toInt()}% • ${rival.tagSignature}"
                rival != null ->
                    "${rival.tagSignature} • RECLAIM +${piece.effectiveReclaimCred}"
                piece.completionProgress > 0.01f ->
                    "${(piece.completionProgress * 100).toInt()}% • ${piece.riskZone.shortBadge}"
                else ->
                    "TAG +${piece.streetCredReward} • ${piece.riskZone.shortBadge}"
            }
            val measured = textCache?.measure(textMeasurer, badgeText, 7.5f, true, riskColor)
                ?: textMeasurer.measure(
                    text = badgeText,
                    style = TextStyle(
                        color = riskColor,
                        fontSize = 7.5.sp,
                        fontFamily = SilkscreenFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            val lx = centerX - measured.size.width * 0.5f
            val ly = (centerY - halfH - measured.size.height - 4f).coerceAtLeast(4f)
            drawRoundRect(
                color = Color(0xFF0A0D13).copy(alpha = 0.88f),
                topLeft = Offset(lx - 4f, ly - 1.5f),
                size = Size(measured.size.width + 8f, measured.size.height + 3f),
                cornerRadius = CornerRadius(3f, 3f),
            )
            drawText(measured, color = riskColor, topLeft = Offset(lx, ly))
        }
    } else if (freshness < 0.92f) {
        val freshColor = when {
            freshness < 0.35f -> Color(0xFFFF3D57)
            freshness < 0.65f -> Color(0xFFFFB300)
            else -> Color(0xFF4ADE80)
        }
        drawRect(Color(0xFF0A0C12).copy(alpha = 0.86f), Offset(barLeft, barTop), Size(barW, 4.5f))
        drawRect(freshColor, Offset(barLeft, barTop), Size(barW * freshness, 4.5f))

        if (textMeasurer != null && (freshness < 0.72f || isTagModeActive)) {
            val badgeText = "FADING ${(freshness * 100).toInt()}% • RE-TAG"
            val measured = textCache?.measure(textMeasurer, badgeText, 7.5f, true, freshColor)
                ?: textMeasurer.measure(
                    text = badgeText,
                    style = TextStyle(
                        color = freshColor,
                        fontSize = 7.5.sp,
                        fontFamily = SilkscreenFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            val lx = centerX - measured.size.width * 0.5f
            val ly = (centerY - halfH - measured.size.height - 4f).coerceAtLeast(4f)
            drawRoundRect(
                color = Color(0xFF0A0D13).copy(alpha = 0.88f),
                topLeft = Offset(lx - 4f, ly - 1.5f),
                size = Size(measured.size.width + 8f, measured.size.height + 3f),
                cornerRadius = CornerRadius(3f, 3f),
            )
            drawText(measured, color = freshColor, topLeft = Offset(lx, ly))
        }
    }
}

private fun DrawScope.drawCustomPixelArtGraffitiTag(centerX: Float, centerY: Float, tagId: String) {
    val design = com.example.model.CustomGraffitiStore.getDesign(tagId) ?: return
    val primaryColor = parseHexColor(design.primaryColorHex)
    val secondaryColor = parseHexColor(design.secondaryColorHex)

    // Aerosol overspray glow behind the pixel art
    if (design.aerosolMist) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    primaryColor.copy(alpha = 0.48f),
                    secondaryColor.copy(alpha = 0.22f),
                    primaryColor.copy(alpha = 0.06f),
                    Color.Transparent,
                ),
                center = Offset(centerX, centerY),
                radius = 42f,
            ),
            radius = 42f,
            center = Offset(centerX, centerY),
        )
    }

    val pixelSize = 3.6f
    val gridWidth = 12 * pixelSize
    val startX = centerX - gridWidth / 2f
    val startY = centerY - gridWidth / 2f

    // Soft drop shadow on urban brick
    for (y in 0 until 12) {
        for (x in 0 until 12) {
            val colorIdx = design.getPixel(x, y)
            if (colorIdx > 0) {
                drawRect(
                    color = Color.Black.copy(alpha = 0.48f),
                    topLeft = Offset(startX + x * pixelSize + 1.2f, startY + y * pixelSize + 1.2f),
                    size = Size(pixelSize, pixelSize),
                )
            }
        }
    }

    // Render 12x12 pixel art with chunky graffiti bevels
    for (y in 0 until 12) {
        for (x in 0 until 12) {
            val colorIdx = design.getPixel(x, y)
            if (colorIdx > 0) {
                val col = com.example.model.CustomGraffitiPalette.getColor(colorIdx)
                val px = startX + x * pixelSize
                val py = startY + y * pixelSize

                drawRect(
                    color = col,
                    topLeft = Offset(px, py),
                    size = Size(pixelSize, pixelSize),
                )
                drawRect(
                    color = Color.White.copy(alpha = 0.26f),
                    topLeft = Offset(px, py),
                    size = Size(pixelSize, pixelSize * 0.28f),
                )
                drawRect(
                    color = Color.Black.copy(alpha = 0.32f),
                    topLeft = Offset(px, py + pixelSize * 0.72f),
                    size = Size(pixelSize, pixelSize * 0.28f),
                )
            }
        }
    }

    // Paint drips running down the brick wall
    if (design.hasDrips) {
        val dripCol = primaryColor.copy(alpha = 0.88f)
        val dripOffsets = listOf(
            (-12f to 10f),
            (-2f to 16f),
            (8f to 12f),
        )
        for ((dx, len) in dripOffsets) {
            val dripX = centerX + dx
            val dripStartY = centerY + gridWidth / 2f - 2f
            drawLine(
                color = dripCol,
                start = Offset(dripX, dripStartY),
                end = Offset(dripX, dripStartY + len),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = dripCol,
                radius = 1.8f,
                center = Offset(dripX, dripStartY + len),
            )
        }
    }
}

private fun DrawScope.drawSprayedGraffitiTag(centerX: Float, centerY: Float, tagId: String) {
    val def = GraffitiCatalog.getDefinition(tagId) ?: return
    if (def.symbolType == "CUSTOM" || tagId.startsWith(com.example.model.CustomGraffitiDesign.ID_PREFIX)) {
        drawCustomPixelArtGraffitiTag(centerX, centerY, tagId)
        return
    }

    val primary = parseHexColor(def.primaryColorHex)
    val secondary = parseHexColor(def.secondaryColorHex)

    drawCircle(
        brush = Brush.radialGradient(
            listOf(primary.copy(alpha = 0.42f), primary.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(centerX, centerY),
            radius = 38f,
        ),
        radius = 38f,
        center = Offset(centerX, centerY),
    )

    when (def.symbolType) {
        "SKULL" -> {
            drawCircle(primary, 14f, Offset(centerX, centerY - 4f))
            drawRoundRect(primary, Offset(centerX - 9f, centerY + 2f), Size(18f, 12f), CornerRadius(3f, 3f))
            drawCircle(Color.Black, 3.5f, Offset(centerX - 4.5f, centerY - 4f))
            drawCircle(Color.Black, 3.5f, Offset(centerX + 4.5f, centerY - 4f))
        }
        "CROWN" -> {
            val path = Path().apply {
                moveTo(centerX - 14f, centerY + 10f)
                lineTo(centerX - 16f, centerY - 8f)
                lineTo(centerX - 7f, centerY - 2f)
                lineTo(centerX, centerY - 14f)
                lineTo(centerX + 7f, centerY - 2f)
                lineTo(centerX + 16f, centerY - 8f)
                lineTo(centerX + 14f, centerY + 10f)
                close()
            }
            drawPath(path, primary)
            drawPath(path, secondary, style = Stroke(width = 2f))
        }
        "GHOST" -> {
            drawRoundRect(primary, Offset(centerX - 12f, centerY - 14f), Size(24f, 28f), CornerRadius(12f, 12f))
            drawCircle(Color.Black, 3.5f, Offset(centerX - 5f, centerY - 4f))
            drawCircle(Color.Black, 3.5f, Offset(centerX + 5f, centerY - 4f))
        }
        "ANARCHY" -> {
            drawCircle(primary, 16f, Offset(centerX, centerY), style = Stroke(width = 4f))
            drawLine(primary, Offset(centerX - 10f, centerY + 12f), Offset(centerX, centerY - 12f), strokeWidth = 3.5f)
            drawLine(primary, Offset(centerX + 10f, centerY + 12f), Offset(centerX, centerY - 12f), strokeWidth = 3.5f)
        }
        "METRO" -> {
            drawRoundRect(primary, Offset(centerX - 16f, centerY - 9f), Size(32f, 18f), CornerRadius(4f, 4f))
            drawRect(secondary, Offset(centerX - 12f, centerY - 5f), Size(24f, 10f))
        }
        else -> { // KING
            drawRoundRect(primary, Offset(centerX - 14f, centerY - 11f), Size(28f, 22f), CornerRadius(4f, 4f))
            drawRect(secondary, Offset(centerX - 9f, centerY - 7f), Size(18f, 14f))
        }
    }
}

private fun DrawScope.drawAppliedGraffitiSticker(
    centerX: Float,
    centerY: Float,
    stickerId: String,
    timeSec: Float,
) {
    val def = GraffitiStickerCatalog.getSticker(stickerId) ?: return
    val primary = parseHexColor(def.primaryColorHex)
    val secondary = parseHexColor(def.secondaryColorHex)
    val trim = parseHexColor(def.trimHex)
    val outline = Color(0xFF0A0C10)
    val shimmer = if (def.rarity == "HOLO" || def.rarity == "LEGEND") {
        0.16f + 0.12f * sin(timeSec * 3.5f + centerX * 0.05f)
    } else {
        0.08f
    }

    rotate(degrees = def.tiltDeg, pivot = Offset(centerX, centerY)) {
        // Drop shadow & thick glossy die-cut vinyl backing border
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.42f),
            topLeft = Offset(centerX - 17f, centerY - 13f),
            size = Size(36f, 28f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = trim,
            topLeft = Offset(centerX - 18f, centerY - 15f),
            size = Size(36f, 28f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(centerX - 18f, centerY - 15f),
            size = Size(36f, 28f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 1.6f),
        )
        drawRoundRect(
            color = primary,
            topLeft = Offset(centerX - 15f, centerY - 12f),
            size = Size(30f, 22f),
            cornerRadius = CornerRadius(4f, 4f),
        )

        when (def.motif) {
            "MAMBA" -> {
                drawCircle(secondary, 8.5f, Offset(centerX, centerY - 1f))
                drawCircle(primary, 6f, Offset(centerX, centerY - 1f), style = Stroke(width = 1.6f))
                drawLine(primary, Offset(centerX - 6f, centerY - 1f), Offset(centerX + 6f, centerY - 1f), strokeWidth = 1.5f)
                drawLine(primary, Offset(centerX, centerY - 7f), Offset(centerX, centerY + 5f), strokeWidth = 1.5f)
            }
            "DODGERS" -> {
                drawLine(trim, Offset(centerX - 7f, centerY - 7f), Offset(centerX - 7f, centerY + 5f), strokeWidth = 2.4f)
                drawLine(trim, Offset(centerX - 7f, centerY + 5f), Offset(centerX + 1f, centerY + 5f), strokeWidth = 2.4f)
                drawLine(trim, Offset(centerX + 2f, centerY + 6f), Offset(centerX + 6f, centerY - 6f), strokeWidth = 2.4f)
                drawLine(trim, Offset(centerX + 6f, centerY - 6f), Offset(centerX + 10f, centerY + 6f), strokeWidth = 2.4f)
                drawLine(secondary, Offset(centerX - 10f, centerY + 8f), Offset(centerX + 10f, centerY + 8f), strokeWidth = 2f)
            }
            "CROWN" -> {
                val p = Path().apply {
                    moveTo(centerX - 9f, centerY + 6f)
                    lineTo(centerX - 10f, centerY - 5f)
                    lineTo(centerX - 4f, centerY)
                    lineTo(centerX, centerY - 8f)
                    lineTo(centerX + 4f, centerY)
                    lineTo(centerX + 10f, centerY - 5f)
                    lineTo(centerX + 9f, centerY + 6f)
                    close()
                }
                drawPath(p, secondary)
                drawCircle(trim, 2f, Offset(centerX, centerY - 8f))
            }
            "LOWRIDER" -> {
                drawRoundRect(secondary, Offset(centerX - 11f, centerY - 3f), Size(22f, 7f), CornerRadius(3f, 3f))
                drawRect(trim, Offset(centerX - 6f, centerY - 7f), Size(12f, 4f))
                drawCircle(outline, 3.5f, Offset(centerX - 7f, centerY + 5f))
                drawCircle(trim, 1.5f, Offset(centerX - 7f, centerY + 5f))
                drawCircle(outline, 3.5f, Offset(centerX + 7f, centerY + 5f))
                drawCircle(trim, 1.5f, Offset(centerX + 7f, centerY + 5f))
            }
            "SKULL" -> {
                drawCircle(trim, 6.5f, Offset(centerX, centerY - 2f))
                drawRect(trim, Offset(centerX - 4f, centerY + 2f), Size(8f, 4f))
                drawCircle(outline, 1.8f, Offset(centerX - 2.5f, centerY - 2f))
                drawCircle(outline, 1.8f, Offset(centerX + 2.5f, centerY - 2f))
                drawLine(secondary, Offset(centerX - 9f, centerY - 9f), Offset(centerX + 9f, centerY + 7f), strokeWidth = 1.4f)
            }
            "BOOMBOX" -> {
                drawRoundRect(outline, Offset(centerX - 11f, centerY - 5f), Size(22f, 12f), CornerRadius(2f, 2f))
                drawCircle(secondary, 3.2f, Offset(centerX - 5.5f, centerY + 1f))
                drawCircle(secondary, 3.2f, Offset(centerX + 5.5f, centerY + 1f))
                drawLine(trim, Offset(centerX - 6f, centerY - 8f), Offset(centerX + 6f, centerY - 8f), strokeWidth = 1.8f)
            }
            "TACO" -> {
                drawArc(
                    color = secondary,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(centerX - 10f, centerY - 6f),
                    size = Size(20f, 16f),
                )
                drawLine(trim, Offset(centerX - 8f, centerY + 2f), Offset(centerX + 8f, centerY + 2f), strokeWidth = 2.2f)
            }
            else -> { // CHOPPER
                drawLine(secondary, Offset(centerX - 12f, centerY - 6f), Offset(centerX + 12f, centerY - 6f), strokeWidth = 2f)
                drawRoundRect(trim, Offset(centerX - 6f, centerY - 3f), Size(12f, 6f), CornerRadius(3f, 3f))
                drawLine(secondary.copy(alpha = 0.7f), Offset(centerX, centerY + 3f), Offset(centerX - 6f, centerY + 9f), strokeWidth = 2.5f)
            }
        }

        // Glossy diagonal sticker sheen
        drawLine(
            color = Color.White.copy(alpha = shimmer),
            start = Offset(centerX - 13f, centerY - 11f),
            end = Offset(centerX + 8f, centerY + 9f),
            strokeWidth = 3f,
        )
    }
}

private fun DrawScope.drawOfficerSearchCone(
    actorX: Float,
    facingDir: Float,
    floorY: Float,
    rangePx: Float,
    isSwat: Boolean,
    timeSec: Float,
) {
    val dir = if (facingDir >= 0f) 1f else -1f
    val origin = Offset(actorX + dir * 14f, floorY - 118f)
    val farX = (actorX + dir * rangePx).coerceIn(10f, 3000f)
    val coneColor = if (isSwat) Color(0xFF38BDF8) else Color(0xFFFFEE58)
    val pulse = 0.20f + 0.08f * sin(timeSec * 6f)
    val conePath = Path().apply {
        moveTo(origin.x, origin.y)
        lineTo(farX, (floorY - 185f).coerceAtLeast(18f))
        lineTo(farX, floorY + 6f)
        close()
    }
    drawPath(
        path = conePath,
        brush = Brush.horizontalGradient(
            colors = if (dir > 0f) {
                listOf(coneColor.copy(alpha = pulse), Color.Transparent)
            } else {
                listOf(Color.Transparent, coneColor.copy(alpha = pulse))
            },
            startX = minOf(origin.x, farX),
            endX = maxOf(origin.x, farX),
        ),
    )
}




