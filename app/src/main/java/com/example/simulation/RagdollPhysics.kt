package com.example.simulation

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class RagdollNode(
    var x: Float,
    var y: Float,
    var oldX: Float = x,
    var oldY: Float = y,
    val radius: Float = 16f,
    val mass: Float = 1f,
)

class RagdollStick(
    val a: Int,
    val b: Int,
    val length: Float,
    val stiffness: Float = 0.85f,
)

enum class HomeObjectKind(
    val itemId: String,
    val label: String,
    val halfW: Float,
    val height: Float,
    val wallMounted: Boolean = false,
    val portable: Boolean = true,
) {
    CHAIR("furn_broken_chair", "CHAIR", halfW = 54f, height = 78f),
    BOOMBOX("furn_boombox", "BOOMBOX", halfW = 42f, height = 54f),
    CRATE_LAMP("furn_crate_lamp", "CRATE LAMP", halfW = 26f, height = 132f),
    FLOOR_LAMP("furn_floor_lamp", "FLOOR LAMP", halfW = 28f, height = 204f),
    LAVA_LAMP("furn_lava_lamp", "LAVA LAMP", halfW = 20f, height = 84f),
    POTTED_PLANT("furn_potted_plant", "PLANT", halfW = 28f, height = 116f),
    ARCADE_TV("furn_arcade_tv", "ARCADE TV", halfW = 46f, height = 126f, portable = false),
    SMART_TV("furn_smart_tv", "SMART TV", halfW = 72f, height = 138f, portable = false),
    FUTON("furn_futon", "FUTON", halfW = 116f, height = 68f, portable = false),
    AIR_MATTRESS("furn_air_mattress", "AIR BED", halfW = 108f, height = 46f),
    IRON_FRAME_BED("furn_iron_frame_bed", "IRON BED", halfW = 126f, height = 102f, portable = false),
    TRASH_CAN("furn_trash_can", "TRASH CAN", halfW = 30f, height = 88f),
    MINI_FRIDGE("furn_mini_fridge", "FRIDGE", halfW = 38f, height = 128f, portable = false),
    MICROWAVE("furn_microwave", "MICROWAVE", halfW = 30f, height = 42f),
    STEREO_DECK("furn_stereo_deck", "STEREO", halfW = 38f, height = 124f, portable = false),
    BOX_FAN("furn_box_fan", "BOX FAN", halfW = 28f, height = 62f),
    ALARM_RADIO("furn_alarm_radio", "RADIO CLOCK", halfW = 24f, height = 40f),
    TURNTABLE("furn_turntable", "TURNTABLE", halfW = 42f, height = 112f),
    GAMING_PC("furn_gaming_pc", "GAMING PC", halfW = 64f, height = 142f, portable = false),
    STREET_SHRINE("furn_street_shrine", "STREET SHRINE", halfW = 54f, height = 48f, wallMounted = true, portable = false),
    NEON_SIGN("furn_neon_sign", "NEON SIGN", halfW = 62f, height = 44f, wallMounted = true, portable = false),
    WALL_CLOCK("furn_wall_clock", "WALL CLOCK", halfW = 24f, height = 48f, wallMounted = true, portable = false),
    NEON_CLOCK("furn_neon_clock", "NEON CLOCK", halfW = 26f, height = 52f, wallMounted = true, portable = false),
}

data class HomeObjectState(
    val kind: HomeObjectKind,
    var centerX: Float,
    var topY: Float,
    var velX: Float = 0f,
    var velY: Float = 0f,
    var tiltRad: Float = 0f,
    var tiltVel: Float = 0f,
    var bounceY: Float = 0f,
    var wallRestY: Float? = null,
    var isLocked: Boolean = false,
) {
    fun rect(): Rect = Rect(
        left = centerX - kind.halfW,
        top = topY,
        right = centerX + kind.halfW,
        bottom = topY + kind.height,
    )
}

class RagdollPhysics {
    companion object {
        const val HEAD = 0
        const val NECK = 1
        const val PELVIS = 2
        const val L_SHOULDER = 3
        const val L_ELBOW = 4
        const val L_HAND = 5
        const val R_SHOULDER = 6
        const val R_ELBOW = 7
        const val R_HAND = 8
        const val L_HIP = 9
        const val L_KNEE = 10
        const val L_FOOT = 11
        const val R_HIP = 12
        const val R_KNEE = 13
        const val R_FOOT = 14
        private const val CHAIR_HALF_W = 54f
        private const val CHAIR_REST_HEIGHT = 76f
        private val POSEABLE_NODES = setOf(
            HEAD, L_ELBOW, L_HAND, R_ELBOW, R_HAND, L_KNEE, L_FOOT, R_KNEE, R_FOOT
        )
    }

    val nodes = ArrayList<RagdollNode>(15)
    private val sticks = ArrayList<RagdollStick>(22)
    val homeObjects = LinkedHashMap<HomeObjectKind, HomeObjectState>()

    private var initialized = false
    private var grabbedIndex: Int = -1
    private var grabTarget = Offset.Zero

    // Direct User Object Grab State
    var grabbedObjectKind: HomeObjectKind? = null
        private set
    private var objGrabOffsetX: Float = 0f
    private var objGrabOffsetY: Float = 0f
    private var objTargetX: Float = 0f
    private var objTargetY: Float = 0f

    // Krappy Carry & Autonomous Move State
    var krappyCarriedObject: HomeObjectKind? = null
        private set
    private var autonomousMoveTargetObj: HomeObjectKind? = null
    private var autonomousCarryDestX: Float? = null
    private var carryCooldownSec: Float = 0f
    private var recentlyDroppedObject: HomeObjectKind? = null

    // Legacy chair property mirrors (backed by homeObjects[CHAIR])
    val chairCenterX: Float
        get() = homeObjects[HomeObjectKind.CHAIR]?.centerX ?: -1f
    val chairSeatTopY: Float
        get() = homeObjects[HomeObjectKind.CHAIR]?.topY ?: -1f
    val isChairGrabbed: Boolean
        get() = grabbedObjectKind == HomeObjectKind.CHAIR
    val chairTiltRad: Float
        get() = homeObjects[HomeObjectKind.CHAIR]?.tiltRad ?: 0f
    val chairBounceY: Float
        get() = homeObjects[HomeObjectKind.CHAIR]?.bounceY ?: 0f

    enum class LifeActivity {
        STAND_CHILL,
        WALK_TO_SPOT,
        LOOK_OUT_WINDOW,
        VIBE_BOOMBOX,
        WATCH_TV,
        CHECK_PLANT,
        STRETCH,
        USE_COMPUTER,
        CHECK_FRIDGE,
        EAT_FOOD,
        SPIN_RECORDS,
    }

    private var pendingImpactPoint: Offset? = null
    private var pendingImpactStrength: Float = 0f
    private var pendingObjectClunk: Boolean = false
    private var pendingInteractedObject: HomeObjectKind? = null
    private var pendingFridgeArrival: Boolean = false
    private var eatAnimTimerSec: Float = 0f
    private var eatAnimDurationSec: Float = 2.2f
    private var externalWalkTargetX: Float? = null
    private var standRecoveryFrames: Int = 0
    private var idleTimeSec: Float = 0f
    private var walkCyclePhase: Float = 0f
    private var hustleHitTimerSec: Float = 0f
    private var hustleCatchTimerSec: Float = 0f
    private var autoRearrangeCooldownSec: Float = 18f

    var currentLifeActivity: LifeActivity = LifeActivity.STAND_CHILL
        private set
    var lookDirectionBias: Float = 0f
        private set
    var stealthHideTargetKind: HomeObjectKind? = null
        private set
    var isActivelyCrouchedInStealth: Boolean = false
        private set
    private var activityTimerSec: Float = 4.5f
    private var activityDestX: Float = -1f
    private var pendingArrivalActivity: LifeActivity = LifeActivity.STAND_CHILL
    private var pendingArrivalObject: HomeObjectKind? = null
    private var activitySeed: Int = 17

    // Player-adjusted ragdoll limb poses for relaxation / stress relief
    private val posedLimbs = LinkedHashMap<Int, Offset>()
    private var poseHoldTimerSec: Float = 0f
    private var pendingPoseRelaxation: Boolean = false

    fun foregroundFloorY(boundsH: Float, floorY: Float): Float {
        if (boundsH <= floorY + 8f) return floorY
        return (floorY + (boundsH - floorY) * 0.36f).coerceIn(floorY + 14f, boundsH - 16f)
    }

    fun initIfNeeded(centerX: Float, floorY: Float, boundsH: Float = floorY / 0.85f) {
        if (initialized) return
        initialized = true
        nodes.clear()
        sticks.clear()

        val walkFloorY = foregroundFloorY(boundsH, floorY)
        val footY = walkFloorY - 12f
        val kneeY = footY - 46f
        val hipY = kneeY - 46f
        val neckY = hipY - 82f
        val headY = neckY - 48f

        // 0: HEAD
        nodes.add(RagdollNode(centerX, headY, radius = 34f, mass = 1.4f))
        // 1: NECK
        nodes.add(RagdollNode(centerX, neckY, radius = 20f, mass = 1.6f))
        // 2: PELVIS
        nodes.add(RagdollNode(centerX, hipY, radius = 24f, mass = 1.8f))
        // 3..5: LEFT ARM
        nodes.add(RagdollNode(centerX - 34f, neckY + 6f, radius = 14f))
        nodes.add(RagdollNode(centerX - 44f, neckY + 46f, radius = 12f))
        nodes.add(RagdollNode(centerX - 46f, neckY + 86f, radius = 14f))
        // 6..8: RIGHT ARM
        nodes.add(RagdollNode(centerX + 34f, neckY + 6f, radius = 14f))
        nodes.add(RagdollNode(centerX + 44f, neckY + 46f, radius = 12f))
        nodes.add(RagdollNode(centerX + 46f, neckY + 86f, radius = 14f))
        // 9..11: LEFT LEG
        nodes.add(RagdollNode(centerX - 18f, hipY + 3f, radius = 15f))
        nodes.add(RagdollNode(centerX - 18f, kneeY, radius = 14f))
        nodes.add(RagdollNode(centerX - 19f, footY, radius = 16f))
        // 12..14: RIGHT LEG
        nodes.add(RagdollNode(centerX + 18f, hipY + 3f, radius = 15f))
        nodes.add(RagdollNode(centerX + 18f, kneeY, radius = 14f))
        nodes.add(RagdollNode(centerX + 19f, footY, radius = 16f))

        fun link(a: Int, b: Int, stiffness: Float = 0.9f) {
            val dx = nodes[b].x - nodes[a].x
            val dy = nodes[b].y - nodes[a].y
            sticks.add(RagdollStick(a, b, hypot(dx, dy), stiffness))
        }

        link(HEAD, NECK, 0.96f)
        link(NECK, PELVIS, 0.96f)
        link(HEAD, PELVIS, 0.35f)

        link(NECK, L_SHOULDER, 0.98f)
        link(NECK, R_SHOULDER, 0.98f)
        link(L_SHOULDER, R_SHOULDER, 0.96f)
        link(L_SHOULDER, PELVIS, 0.80f)
        link(R_SHOULDER, PELVIS, 0.80f)

        link(L_SHOULDER, L_ELBOW, 0.92f)
        link(L_ELBOW, L_HAND, 0.92f)
        link(R_SHOULDER, R_ELBOW, 0.92f)
        link(R_ELBOW, R_HAND, 0.92f)

        link(PELVIS, L_HIP, 0.98f)
        link(PELVIS, R_HIP, 0.98f)
        link(L_HIP, R_HIP, 0.96f)

        link(L_HIP, L_KNEE, 0.95f)
        link(L_KNEE, L_FOOT, 0.95f)
        link(R_HIP, R_KNEE, 0.95f)
        link(R_KNEE, R_FOOT, 0.95f)
    }

    private fun defaultWallTopY(kind: HomeObjectKind, floorY: Float): Float {
        return when (kind) {
            HomeObjectKind.NEON_SIGN -> (floorY * 0.25f).coerceAtLeast(48f)
            HomeObjectKind.STREET_SHRINE -> (floorY * 0.25f).coerceAtLeast(48f)
            else -> (floorY * 0.28f).coerceAtLeast(54f)
        }.coerceAtMost((floorY - kind.height - 20f).coerceAtLeast(24f))
    }

    private fun parseSavedFrac(raw: String?): Pair<Float, Float>? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split(",")
        val x = parts.getOrNull(0)?.toFloatOrNull()?.takeIf { it.isFinite() } ?: return null
        val y = parts.getOrNull(1)?.toFloatOrNull()?.takeIf { it.isFinite() } ?: return null
        return x.coerceIn(0.01f, 0.99f) to y.coerceIn(0.02f, 0.99f)
    }

    fun syncHomeObjects(
        boundsW: Float,
        floorY: Float,
        ownedFurnitureIds: Set<String> = emptySet(),
        storedFurnitureIds: Set<String> = emptySet(),
        lockedFurnitureIds: Set<String>? = null,
        savedPositions: Map<String, String> = emptyMap(),
    ) {
        if (boundsW <= 0f || floorY <= 0f) return
        val activeKinds = HomeObjectKind.entries.filter { kind ->
            (kind == HomeObjectKind.CHAIR || ownedFurnitureIds.contains(kind.itemId)) &&
                !storedFurnitureIds.contains(kind.itemId)
        }.toSet()

        val iter = homeObjects.keys.iterator()
        while (iter.hasNext()) {
            val k = iter.next()
            if (!activeKinds.contains(k)) {
                if (grabbedObjectKind == k) grabbedObjectKind = null
                if (krappyCarriedObject == k) krappyCarriedObject = null
                if (autonomousMoveTargetObj == k) autonomousMoveTargetObj = null
                iter.remove()
            }
        }

        for (kind in activeKinds) {
            val shouldBeLocked = lockedFurnitureIds?.contains(kind.itemId) ?: (homeObjects[kind]?.isLocked == true)
            val existing = homeObjects[kind]
            if (existing != null) {
                if (lockedFurnitureIds != null) {
                    existing.isLocked = shouldBeLocked
                    if (shouldBeLocked) {
                        if (krappyCarriedObject == kind) krappyCarriedObject = null
                        if (autonomousMoveTargetObj == kind) {
                            autonomousMoveTargetObj = null
                            autonomousCarryDestX = null
                        }
                    }
                }
            } else {
                val minX = kind.halfW + 12f
                val maxX = (boundsW - kind.halfW - 12f).coerceAtLeast(minX)
                val maxTopY = if (kind.wallMounted) {
                    (floorY - kind.height - 20f).coerceAtLeast(24f)
                } else {
                    (floorY - kind.height).coerceAtLeast(24f)
                }
                val saved = parseSavedFrac(savedPositions[kind.itemId])
                val initX = if (saved != null) {
                    (boundsW * saved.first).coerceIn(minX, maxX)
                } else {
                    when (kind) {
                        HomeObjectKind.FLOOR_LAMP -> boundsW * 0.06f
                        HomeObjectKind.WALL_CLOCK -> boundsW * 0.065f
                        HomeObjectKind.ALARM_RADIO -> boundsW * 0.10f
                        HomeObjectKind.IRON_FRAME_BED -> boundsW * 0.14f
                        HomeObjectKind.FUTON -> boundsW * 0.21f
                        HomeObjectKind.AIR_MATTRESS -> boundsW * 0.24f
                        HomeObjectKind.LAVA_LAMP -> boundsW * 0.27f
                        HomeObjectKind.NEON_SIGN -> boundsW * 0.31f
                        HomeObjectKind.POTTED_PLANT -> boundsW * 0.32f
                        HomeObjectKind.CRATE_LAMP -> boundsW * 0.37f
                        HomeObjectKind.ARCADE_TV -> boundsW * 0.43f
                        HomeObjectKind.SMART_TV -> boundsW * 0.49f
                        HomeObjectKind.GAMING_PC -> boundsW * 0.55f
                        HomeObjectKind.STREET_SHRINE -> boundsW * 0.57f
                        HomeObjectKind.BOOMBOX -> boundsW * 0.61f
                        HomeObjectKind.TURNTABLE -> boundsW * 0.66f
                        HomeObjectKind.CHAIR -> boundsW * 0.69f
                        HomeObjectKind.STEREO_DECK -> boundsW * 0.73f
                        HomeObjectKind.BOX_FAN -> boundsW * 0.77f
                        HomeObjectKind.MINI_FRIDGE -> boundsW * 0.81f
                        HomeObjectKind.NEON_CLOCK -> boundsW * 0.825f
                        HomeObjectKind.MICROWAVE -> boundsW * 0.84f
                        HomeObjectKind.TRASH_CAN -> boundsW * 0.875f
                    }.coerceIn(minX, maxX)
                }
                val initY = if (saved != null) {
                    (floorY * saved.second).coerceIn(24f, maxTopY)
                } else if (kind.wallMounted) {
                    defaultWallTopY(kind, floorY)
                } else {
                    floorY - kind.height
                }
                homeObjects[kind] = HomeObjectState(
                    kind = kind,
                    centerX = initX,
                    topY = initY,
                    isLocked = shouldBeLocked,
                )
            }
        }
    }

    fun dropItemIntoApartment(
        itemId: String,
        dropCenterX: Float,
        boundsW: Float,
        floorY: Float,
    ): HomeObjectKind? {
        if (boundsW <= 0f || floorY <= 0f) return null
        val kind = HomeObjectKind.entries.firstOrNull { it.itemId == itemId } ?: return null
        val minX = kind.halfW + 18f
        val maxX = (boundsW - kind.halfW - 18f).coerceAtLeast(minX)
        val safeX = dropCenterX.coerceIn(minX, maxX)
        val startTopY = (floorY * 0.14f).coerceIn(26f, (floorY - kind.height - 28f).coerceAtLeast(26f))
        val targetWallY = if (kind.wallMounted) {
            defaultWallTopY(kind, floorY).coerceAtLeast(startTopY + 24f)
                .coerceAtMost((floorY - kind.height - 20f).coerceAtLeast(startTopY))
        } else {
            null
        }
        homeObjects[kind] = HomeObjectState(
            kind = kind,
            centerX = safeX,
            topY = startTopY,
            velX = 0f,
            velY = 4.2f,
            tiltRad = 0.08f,
            tiltVel = -0.02f,
            bounceY = 0f,
            wallRestY = targetWallY,
            isLocked = false,
        )
        return kind
    }

    fun isObjectLocked(kind: HomeObjectKind): Boolean = homeObjects[kind]?.isLocked == true

    fun initChairIfNeeded(boundsW: Float, floorY: Float) {
        if (boundsW <= 0f || floorY <= 0f || homeObjects.containsKey(HomeObjectKind.CHAIR)) return
        val kind = HomeObjectKind.CHAIR
        val minX = kind.halfW + 12f
        val maxX = (boundsW - kind.halfW - 12f).coerceAtLeast(minX)
        homeObjects[kind] = HomeObjectState(
            kind = kind,
            centerX = (boundsW * 0.69f).coerceIn(minX, maxX),
            topY = (floorY - kind.height).coerceAtLeast(24f),
        )
    }

    fun objectState(kind: HomeObjectKind): HomeObjectState? = homeObjects[kind]

    fun objectHitBounds(kind: HomeObjectKind, boundsW: Float, floorY: Float): Rect? {
        if (!homeObjects.containsKey(kind)) {
            val mergedIds = homeObjects.keys.map { it.itemId }.toSet() + kind.itemId
            syncHomeObjects(boundsW, floorY, mergedIds)
        }
        val st = homeObjects[kind] ?: return null
        val topPad = if (kind == HomeObjectKind.CHAIR) 68f else 18f
        return Rect(
            left = st.centerX - kind.halfW - 14f,
            top = st.topY - topPad,
            right = st.centerX + kind.halfW + 14f,
            bottom = st.topY + kind.height + 10f,
        )
    }

    fun findObjectAt(
        x: Float,
        y: Float,
        boundsW: Float,
        floorY: Float,
        ownedFurnitureIds: Set<String> = emptySet(),
        storedFurnitureIds: Set<String> = emptySet(),
    ): HomeObjectKind? {
        syncHomeObjects(boundsW, floorY, ownedFurnitureIds, storedFurnitureIds)
        val priorityOrder = listOf(
            HomeObjectKind.BOOMBOX,
            HomeObjectKind.TURNTABLE,
            HomeObjectKind.ALARM_RADIO,
            HomeObjectKind.LAVA_LAMP,
            HomeObjectKind.TRASH_CAN,
            HomeObjectKind.CHAIR,
            HomeObjectKind.MICROWAVE,
            HomeObjectKind.BOX_FAN,
            HomeObjectKind.CRATE_LAMP,
            HomeObjectKind.FLOOR_LAMP,
            HomeObjectKind.POTTED_PLANT,
            HomeObjectKind.GAMING_PC,
            HomeObjectKind.SMART_TV,
            HomeObjectKind.ARCADE_TV,
            HomeObjectKind.STEREO_DECK,
            HomeObjectKind.MINI_FRIDGE,
            HomeObjectKind.AIR_MATTRESS,
            HomeObjectKind.FUTON,
            HomeObjectKind.IRON_FRAME_BED,
            HomeObjectKind.STREET_SHRINE,
            HomeObjectKind.NEON_SIGN,
            HomeObjectKind.WALL_CLOCK,
            HomeObjectKind.NEON_CLOCK,
        )
        var best: HomeObjectKind? = null
        var bestDist = Float.MAX_VALUE
        for (kind in priorityOrder) {
            val st = homeObjects[kind] ?: continue
            val topPad = if (kind == HomeObjectKind.CHAIR) 68f else 16f
            val hit = Rect(
                left = st.centerX - kind.halfW - 14f,
                top = st.topY - topPad,
                right = st.centerX + kind.halfW + 14f,
                bottom = st.topY + kind.height + 10f,
            )
            if (hit.contains(Offset(x, y))) {
                val d = hypot(st.centerX - x, (st.topY + kind.height * 0.5f) - y)
                if (d < bestDist) {
                    bestDist = d
                    best = kind
                }
            }
        }
        return best
    }

    fun distanceToObject(kind: HomeObjectKind, x: Float, y: Float): Float {
        val st = homeObjects[kind] ?: return Float.MAX_VALUE
        return hypot(st.centerX - x, (st.topY + kind.height * 0.5f) - y)
    }

    fun grabObjectAt(
        x: Float,
        y: Float,
        boundsW: Float,
        floorY: Float,
        ownedFurnitureIds: Set<String> = emptySet(),
        storedFurnitureIds: Set<String> = emptySet(),
    ): HomeObjectKind? {
        val kind = findObjectAt(x, y, boundsW, floorY, ownedFurnitureIds, storedFurnitureIds) ?: return null
        val st = homeObjects[kind] ?: return null
        if (st.isLocked) return null
        if (krappyCarriedObject == kind) {
            krappyCarriedObject = null
        }
        if (autonomousMoveTargetObj == kind) {
            autonomousMoveTargetObj = null
            autonomousCarryDestX = null
        }
        grabbedObjectKind = kind
        st.wallRestY = null
        objGrabOffsetX = st.centerX - x
        objGrabOffsetY = st.topY - y
        objTargetX = st.centerX
        objTargetY = st.topY
        st.velX = 0f
        st.velY = 0f
        return kind
    }

    fun moveObjectGrab(x: Float, y: Float, boundsW: Float, floorY: Float) {
        val kind = grabbedObjectKind ?: return
        val minX = kind.halfW + 12f
        val maxX = (boundsW - kind.halfW - 12f).coerceAtLeast(minX)
        val minY = 24f
        val maxY = if (kind.wallMounted) (floorY - kind.height - 20f).coerceAtLeast(minY) else floorY - kind.height
        objTargetX = (x + objGrabOffsetX).coerceIn(minX, maxX)
        objTargetY = (y + objGrabOffsetY).coerceIn(minY, maxY)
    }

    fun releaseObjectGrab(velX: Float, velY: Float) {
        val kind = grabbedObjectKind ?: return
        grabbedObjectKind = null
        val st = homeObjects[kind] ?: return
        val throwSpeed = hypot(velX, velY)
        if (throwSpeed <= 480f) {
            // Calm placement drops straight down cleanly where released
            st.velX = 0f
            st.velY = if (kind.wallMounted) 0f else max(0f, velY * 0.008f)
        } else {
            st.velX = (velX * 0.016f).coerceIn(-22f, 22f)
            st.velY = (velY * 0.016f).coerceIn(-22f, 22f)
        }
    }

    fun currentChairSeatRect(boundsW: Float, floorY: Float): Rect {
        if (homeObjects.isEmpty()) {
            initChairIfNeeded(boundsW, floorY)
        }
        val st = homeObjects[HomeObjectKind.CHAIR]
        val cx = st?.centerX ?: boundsW * 0.69f
        val cy = st?.topY ?: (floorY - CHAIR_REST_HEIGHT)
        return Rect(cx - CHAIR_HALF_W, cy, cx + CHAIR_HALF_W, cy + 20f)
    }

    fun chairHitBounds(boundsW: Float, floorY: Float): Rect {
        val seat = currentChairSeatRect(boundsW, floorY)
        return Rect(
            left = seat.left - 14f,
            top = seat.top - 72f,
            right = seat.right + 14f,
            bottom = seat.top + CHAIR_REST_HEIGHT + 8f,
        )
    }

    fun distanceToChair(x: Float, y: Float, boundsW: Float, floorY: Float): Float {
        val seat = currentChairSeatRect(boundsW, floorY)
        return hypot(seat.center.x - x, seat.center.y - y)
    }

    fun distanceToKrappyTorso(x: Float, y: Float): Float {
        if (!initialized) return Float.MAX_VALUE
        val neck = nodes[NECK]
        val pelvis = nodes[PELVIS]
        val midX = (neck.x + pelvis.x) * 0.5f
        val midY = (neck.y + pelvis.y) * 0.5f
        return min(
            hypot(nodes[HEAD].x - x, nodes[HEAD].y - y),
            hypot(midX - x, midY - y),
        )
    }

    fun grabChairAt(x: Float, y: Float, boundsW: Float, floorY: Float): Boolean {
        initChairIfNeeded(boundsW, floorY)
        val hit = chairHitBounds(boundsW, floorY)
        if (!hit.contains(Offset(x, y))) return false
        val st = homeObjects[HomeObjectKind.CHAIR] ?: return false
        grabbedObjectKind = HomeObjectKind.CHAIR
        objGrabOffsetX = st.centerX - x
        objGrabOffsetY = st.topY - y
        objTargetX = st.centerX
        objTargetY = st.topY
        st.velX = 0f
        st.velY = 0f
        return true
    }

    fun moveChairGrab(x: Float, y: Float, boundsW: Float, floorY: Float) {
        if (grabbedObjectKind != HomeObjectKind.CHAIR) return
        moveObjectGrab(x, y, boundsW, floorY)
    }

    fun releaseChairGrab(velX: Float, velY: Float) {
        if (grabbedObjectKind != HomeObjectKind.CHAIR) return
        releaseObjectGrab(velX, velY)
    }

    fun consumeChairClunk(): Boolean = consumeObjectClunk()

    fun consumeObjectClunk(): Boolean {
        val hit = pendingObjectClunk
        pendingObjectClunk = false
        return hit
    }

    fun consumeInteractedObject(): HomeObjectKind? {
        val k = pendingInteractedObject
        pendingInteractedObject = null
        return k
    }

    fun consumeFridgeArrival(): Boolean {
        val arrived = pendingFridgeArrival
        pendingFridgeArrival = false
        return arrived
    }

    fun isEatingAnimationActive(): Boolean =
        eatAnimTimerSec > 0f || currentLifeActivity == LifeActivity.EAT_FOOD

    fun eatAnimationPhase(): Float =
        if (eatAnimDurationSec <= 0f) 0f else ((eatAnimDurationSec - eatAnimTimerSec) / eatAnimDurationSec).coerceIn(0f, 1f)

    fun triggerEatAnimation(durationSec: Float = 2.2f) {
        eatAnimDurationSec = durationSec.coerceAtLeast(0.8f)
        eatAnimTimerSec = eatAnimDurationSec
        currentLifeActivity = LifeActivity.EAT_FOOD
        activityTimerSec = eatAnimDurationSec
        externalWalkTargetX = null
        autonomousMoveTargetObj = null
        autonomousCarryDestX = null
        pendingArrivalObject = null
        clearPosedLimbs()
        lookDirectionBias = 0.24f
    }

    fun commandKrappyWalkToFridge(): Boolean {
        if (!initialized) return false
        val fridge = homeObjects[HomeObjectKind.MINI_FRIDGE] ?: return false
        clearPosedLimbs()
        eatAnimTimerSec = 0f
        externalWalkTargetX = null
        autonomousMoveTargetObj = null
        autonomousCarryDestX = null
        val targetX = if (fridge.centerX >= 115f) {
            (fridge.centerX - fridge.kind.halfW - 22f).coerceAtLeast(54f)
        } else {
            fridge.centerX + fridge.kind.halfW + 22f
        }
        if (abs(nodes[PELVIS].x - targetX) < 34f) {
            currentLifeActivity = LifeActivity.CHECK_FRIDGE
            activityDestX = targetX
            pendingArrivalObject = null
            pendingInteractedObject = HomeObjectKind.MINI_FRIDGE
            pendingFridgeArrival = true
            fridge.bounceY = 6f
            activityTimerSec = 3.2f
        } else {
            currentLifeActivity = LifeActivity.WALK_TO_SPOT
            activityDestX = targetX
            pendingArrivalActivity = LifeActivity.CHECK_FRIDGE
            pendingArrivalObject = HomeObjectKind.MINI_FRIDGE
            activityTimerSec = 14.0f
        }
        return true
    }

    fun commandKrappyWalkTo(targetX: Float) {
        externalWalkTargetX = targetX
    }

    fun clearExternalWalkTarget() {
        externalWalkTargetX = null
    }

    fun commandStealthHideBehind(kind: HomeObjectKind?) {
        stealthHideTargetKind = kind
        isActivelyCrouchedInStealth = false
        autonomousMoveTargetObj = null
        autonomousCarryDestX = null
        clearPosedLimbs()
        if (kind != null) {
            homeObjects[kind]?.let { st ->
                externalWalkTargetX = st.centerX
            }
        }
    }

    fun clearStealthHide() {
        stealthHideTargetKind = null
        isActivelyCrouchedInStealth = false
    }

    fun teleportToDoorEntrance(boundsW: Float, floorY: Float, boundsH: Float = floorY / 0.85f) {
        if (!initialized || nodes.size != 15) return
        val doorX = (boundsW - 64f).coerceAtLeast(100f)
        val walkFloorY = foregroundFloorY(boundsH, floorY)
        val dx = doorX - nodes[PELVIS].x
        val targetPelvisY = walkFloorY - 104f
        val dy = targetPelvisY - nodes[PELVIS].y
        for (n in nodes) {
            n.x = (n.x + dx).coerceIn(28f, (boundsW - 28f).coerceAtLeast(28f))
            n.y = (n.y + dy).coerceIn(24f, walkFloorY - n.radius)
            n.oldX = n.x
            n.oldY = n.y
        }
        lookDirectionBias = -0.8f
    }

    fun isChairThrownHard(): Boolean {
        val st = homeObjects[HomeObjectKind.CHAIR] ?: return false
        return grabbedObjectKind != HomeObjectKind.CHAIR && hypot(st.velX, st.velY) > 12f
    }

    fun isCarryingObject(): Boolean = krappyCarriedObject != null

    fun commandKrappyMoveObject(kind: HomeObjectKind, boundsW: Float) {
        val st = homeObjects[kind] ?: return
        if (grabbedObjectKind == kind) grabbedObjectKind = null
        val minX = kind.halfW + 30f
        val maxX = (boundsW - kind.halfW - 44f).coerceAtLeast(minX)
        val destX = if (st.centerX > boundsW * 0.5f) {
            (boundsW * 0.25f).coerceIn(minX, maxX)
        } else {
            (boundsW * 0.68f).coerceIn(minX, maxX)
        }
        autonomousMoveTargetObj = kind
        autonomousCarryDestX = destX
    }

    fun setCarryDropDestination(targetX: Float, boundsW: Float) {
        val carried = krappyCarriedObject ?: return
        val minX = carried.halfW + 24f
        val maxX = (boundsW - carried.halfW - 24f).coerceAtLeast(minX)
        autonomousCarryDestX = targetX.coerceIn(minX, maxX)
    }

    fun clearPosedLimbs() {
        posedLimbs.clear()
        poseHoldTimerSec = 0f
    }

    fun consumePoseRelaxation(): Boolean {
        val p = pendingPoseRelaxation
        pendingPoseRelaxation = false
        return p
    }

    fun activePoseCount(): Int = if (poseHoldTimerSec > 0f) posedLimbs.size else 0

    fun isGrabbed(): Boolean = grabbedIndex >= 0

    fun grabNearest(x: Float, y: Float, maxDist: Float = 110f): Boolean {
        if (!initialized) return false
        var bestIdx = -1
        var bestDist = maxDist
        for (i in nodes.indices) {
            val d = hypot(nodes[i].x - x, nodes[i].y - y)
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        if (bestIdx >= 0) {
            grabbedIndex = bestIdx
            grabTarget = Offset(x, y)
            if (bestIdx in POSEABLE_NODES) {
                posedLimbs.remove(bestIdx)
            } else {
                clearPosedLimbs()
            }
            autonomousMoveTargetObj = null
            autonomousCarryDestX = null
            currentLifeActivity = LifeActivity.STAND_CHILL
            activityTimerSec = 5.0f
            lookDirectionBias = 0f
            return true
        }
        return false
    }

    fun moveGrab(x: Float, y: Float) {
        grabTarget = Offset(x, y)
    }

    fun releaseGrab(velX: Float, velY: Float) {
        if (grabbedIndex in nodes.indices) {
            val n = nodes[grabbedIndex]
            val speed = hypot(velX, velY)
            if (grabbedIndex in POSEABLE_NODES && speed <= 460f && krappyCarriedObject == null) {
                // Player gently positioned a limb/head: hold this custom relaxed pose!
                val pelvis = nodes[PELVIS]
                val rel = Offset(
                    (n.x - pelvis.x).coerceIn(-160f, 160f),
                    (n.y - pelvis.y).coerceIn(-170f, 140f),
                )
                posedLimbs[grabbedIndex] = rel
                poseHoldTimerSec = 12f
                pendingPoseRelaxation = true
                n.oldX = n.x
                n.oldY = n.y
                currentLifeActivity = LifeActivity.STAND_CHILL
                activityTimerSec = 8.0f
            } else {
                val scale = 0.016f
                val clampedVx = velX.coerceIn(-2600f, 2600f) * scale
                val clampedVy = velY.coerceIn(-2600f, 2600f) * scale
                n.oldX = n.x - clampedVx
                n.oldY = n.y - clampedVy
                val torso = nodes[NECK]
                torso.oldX = torso.x - clampedVx * 0.65f
                torso.oldY = torso.y - clampedVy * 0.65f
                if (speed > 480f) {
                    standRecoveryFrames = 26
                    clearPosedLimbs()
                }
            }
            // Drop any item Krappy was carrying when the player lets go of him
            krappyCarriedObject?.let { carried ->
                homeObjects[carried]?.let { st ->
                    st.velX = (velX * 0.014f).coerceIn(-18f, 18f)
                    st.velY = (velY * 0.014f).coerceIn(-18f, 18f)
                }
                recentlyDroppedObject = carried
                carryCooldownSec = 0.65f
                krappyCarriedObject = null
                pendingObjectClunk = true
            }
        }
        grabbedIndex = -1
    }

    fun pokeAt(x: Float, y: Float): Boolean {
        if (!initialized) return false
        var closest = -1
        var closestDist = 135f
        for (i in nodes.indices) {
            val d = hypot(nodes[i].x - x, nodes[i].y - y)
            if (d < closestDist) {
                closestDist = d
                closest = i
            }
        }
        if (closest < 0) return false
        val n = nodes[closest]
        val dx = n.x - x
        val dy = n.y - y
        val len = max(1f, hypot(dx, dy))
        val impulseX = (dx / len) * 14f + (if (dx >= 0) 6f else -6f)
        val impulseY = -12f
        n.oldX = n.x - impulseX
        n.oldY = n.y - impulseY
        nodes[NECK].oldX = nodes[NECK].x - impulseX * 0.45f
        nodes[NECK].oldY = nodes[NECK].y - impulseY * 0.45f
        standRecoveryFrames = 14
        clearPosedLimbs()
        currentLifeActivity = LifeActivity.STAND_CHILL
        activityTimerSec = 5.0f
        lookDirectionBias = 0f
        return true
    }

    fun pelvisCenter(): Offset {
        if (!initialized) return Offset.Zero
        return Offset(nodes[PELVIS].x, nodes[PELVIS].y)
    }

    fun headCenter(): Offset {
        if (!initialized) return Offset.Zero
        return Offset(nodes[HEAD].x, nodes[HEAD].y)
    }

    fun headTop(): Offset {
        if (!initialized) return Offset.Zero
        return Offset(nodes[HEAD].x, nodes[HEAD].y - nodes[HEAD].radius - 18f)
    }

    fun currentSpeed(): Float {
        if (!initialized) return 0f
        val head = nodes[HEAD]
        val pelvis = nodes[PELVIS]
        val hv = hypot(head.x - head.oldX, head.y - head.oldY)
        val pv = hypot(pelvis.x - pelvis.oldX, pelvis.y - pelvis.oldY)
        return (hv + pv) * 0.5f
    }

    fun consumeImpact(): Pair<Offset, Float>? {
        val pt = pendingImpactPoint ?: return null
        val strength = pendingImpactStrength
        pendingImpactPoint = null
        pendingImpactStrength = 0f
        return pt to strength
    }

    private fun recordImpact(x: Float, y: Float, speed: Float) {
        if (speed > 6.5f && speed > pendingImpactStrength) {
            pendingImpactPoint = Offset(x, y)
            pendingImpactStrength = speed
        }
    }

    fun step(
        boundsW: Float,
        boundsH: Float,
        floorY: Float,
        futonRect: Rect?,
        isSittingOnChair: Boolean,
        isSleeping: Boolean,
        isKnockedOut: Boolean,
        dtSec: Float = 0.016f,
        ownedFurnitureIds: Set<String> = emptySet(),
        lifeFurnitureIds: Set<String> = ownedFurnitureIds,
        storedFurnitureIds: Set<String> = emptySet(),
        lockedFurnitureIds: Set<String> = emptySet(),
        savedFurniturePositions: Map<String, String> = emptyMap(),
        isHoldingSprayCan: Boolean = false,
        sprayTargetPos: Offset? = null,
    ) {
        if (!initialized || boundsW <= 0f || boundsH <= 0f) return
        idleTimeSec += dtSec
        if (eatAnimTimerSec > 0f) {
            eatAnimTimerSec = max(0f, eatAnimTimerSec - dtSec)
            if (eatAnimTimerSec == 0f && currentLifeActivity == LifeActivity.EAT_FOOD) {
                currentLifeActivity = LifeActivity.STAND_CHILL
                activityTimerSec = 2.5f
            }
        }
        if (carryCooldownSec > 0f) {
            carryCooldownSec = max(0f, carryCooldownSec - dtSec)
            if (carryCooldownSec == 0f) recentlyDroppedObject = null
        }
        if (isSleeping || isKnockedOut || externalWalkTargetX != null || autonomousMoveTargetObj != null) {
            clearPosedLimbs()
        } else if (poseHoldTimerSec > 0f) {
            poseHoldTimerSec = max(0f, poseHoldTimerSec - dtSec)
            if (poseHoldTimerSec == 0f) posedLimbs.clear()
        }

        syncHomeObjects(
            boundsW = boundsW,
            floorY = floorY,
            ownedFurnitureIds = ownedFurnitureIds,
            storedFurnitureIds = storedFurnitureIds,
            lockedFurnitureIds = lockedFurnitureIds,
            savedPositions = savedFurniturePositions,
        )

        // When user drags Krappy near an unlocked object, Krappy's hands latch on and carry it!
        if (grabbedIndex >= 0 && krappyCarriedObject == null && !isSittingOnChair && !isSleeping && !isKnockedOut) {
            val lHand = nodes[L_HAND]
            val rHand = nodes[R_HAND]
            val pelvis = nodes[PELVIS]
            for ((kind, st) in homeObjects) {
                if (st.isLocked) continue
                if (kind == recentlyDroppedObject && carryCooldownSec > 0f) continue
                if (grabbedObjectKind == kind) continue
                // Require explicit hand touch for chair so casual standing doesn't lift the chair constantly
                if (kind == HomeObjectKind.CHAIR && grabbedIndex != L_HAND && grabbedIndex != R_HAND) continue
                val objCy = st.topY + kind.height * 0.5f
                val dL = hypot(lHand.x - st.centerX, lHand.y - objCy)
                val dR = hypot(rHand.x - st.centerX, rHand.y - objCy)
                val dP = hypot(pelvis.x - st.centerX, pelvis.y - objCy)
                val reach = kind.halfW + 26f
                if (dL < reach || dR < reach || (kind != HomeObjectKind.CHAIR && dP < reach)) {
                    krappyCarriedObject = kind
                    st.velX = 0f
                    st.velY = 0f
                    break
                }
            }
        }

        stepAllHomeObjects(boundsW, floorY)

        val chairSeatRect = currentChairSeatRect(boundsW, floorY)
        val chairBounce = homeObjects[HomeObjectKind.CHAIR]?.bounceY ?: 0f

        val gravity = 0.72f
        val damping = 0.980f

        for (i in nodes.indices) {
            if (i == grabbedIndex) continue
            val n = nodes[i]
            val vx = (n.x - n.oldX) * damping
            val vy = (n.y - n.oldY) * damping
            n.oldX = n.x
            n.oldY = n.y
            n.x += vx
            n.y += vy + gravity
        }

        if (standRecoveryFrames > 0) {
            standRecoveryFrames--
        }

        val speed = currentSpeed()
        val lowestNodeY = nodes.maxOf { it.y }

        val krappyGroundY = foregroundFloorY(boundsH, floorY)

        // Apply posture forces depending on state
        if (grabbedIndex >= 0) {
            val g = nodes[grabbedIndex]
            g.oldX = g.x
            g.oldY = g.y
            g.x += (grabTarget.x - g.x) * 0.78f
            g.y += (grabTarget.y - g.y) * 0.78f

            // If Krappy is carrying an object while dragged, guide his hands around it
            krappyCarriedObject?.let { carried ->
                homeObjects[carried]?.let { st ->
                    val cy = st.topY + carried.height * 0.5f
                    pullToward(nodes[L_HAND], st.centerX - carried.halfW * 0.72f, cy, 0.35f)
                    pullToward(nodes[R_HAND], st.centerX + carried.halfW * 0.72f, cy, 0.35f)
                }
            }
        } else if (isSleeping) {
            autonomousMoveTargetObj = null
            autonomousCarryDestX = null
            val bedObj = homeObjects[HomeObjectKind.IRON_FRAME_BED]
                ?: homeObjects[HomeObjectKind.FUTON]
                ?: homeObjects[HomeObjectKind.AIR_MATTRESS]
            if (bedObj != null) {
                val bedCenterX = bedObj.centerX
                val sleepY = bedObj.topY - 6f + bedObj.bounceY
                val breathe = sin(idleTimeSec * 1.4f)
                // Horizontal cozy sleeping posture stretched across owned bed/futon/air mattress
                pullAndDamp(nodes[HEAD], bedCenterX + 46f, sleepY - 12f + breathe * 1.5f, 0.24f, 0.72f)
                pullAndDamp(nodes[NECK], bedCenterX + 20f, sleepY - 6f + breathe * 1.2f, 0.24f, 0.72f)
                pullAndDamp(nodes[L_SHOULDER], bedCenterX + 18f, sleepY - 14f, 0.18f, 0.72f)
                pullAndDamp(nodes[R_SHOULDER], bedCenterX + 16f, sleepY + 6f, 0.18f, 0.72f)
                pullAndDamp(nodes[PELVIS], bedCenterX - 24f, sleepY - 2f, 0.26f, 0.72f)
                pullAndDamp(nodes[L_HIP], bedCenterX - 26f, sleepY - 8f, 0.22f, 0.72f)
                pullAndDamp(nodes[R_HIP], bedCenterX - 24f, sleepY + 6f, 0.22f, 0.72f)
                pullAndDamp(nodes[L_KNEE], bedCenterX - 54f, sleepY - 6f, 0.20f, 0.72f)
                pullAndDamp(nodes[R_KNEE], bedCenterX - 52f, sleepY + 8f, 0.20f, 0.72f)
                pullAndDamp(nodes[L_FOOT], bedCenterX - 78f, sleepY - 4f, 0.20f, 0.72f)
                pullAndDamp(nodes[R_FOOT], bedCenterX - 76f, sleepY + 9f, 0.20f, 0.72f)
                pullAndDamp(nodes[L_HAND], bedCenterX + 34f, sleepY - 18f, 0.14f, 0.74f)
                pullAndDamp(nodes[R_HAND], bedCenterX - 6f, sleepY + 12f, 0.14f, 0.74f)
            } else {
                val seatX = chairSeatRect.center.x
                val seatY = chairSeatRect.top - 10f + chairBounce
                val breathe = sin(idleTimeSec * 1.4f)
                pullAndDamp(nodes[PELVIS], seatX + 2f, seatY + 2f, 0.30f, 0.72f)
                pullAndDamp(nodes[L_HIP], seatX - 12f, seatY + 4f, 0.25f, 0.72f)
                pullAndDamp(nodes[R_HIP], seatX + 14f, seatY + 4f, 0.25f, 0.72f)
                pullAndDamp(nodes[NECK], seatX + 14f, seatY - 72f + breathe * 1.6f, 0.22f, 0.75f)
                pullAndDamp(nodes[HEAD], seatX + 19f, seatY - 114f + breathe * 2.4f, 0.22f, 0.75f)
                pullAndDamp(nodes[L_SHOULDER], seatX - 12f, seatY - 68f, 0.16f, 0.75f)
                pullAndDamp(nodes[R_SHOULDER], seatX + 30f, seatY - 68f, 0.16f, 0.75f)
                pullAndDamp(nodes[L_HAND], seatX - 18f, seatY - 6f, 0.12f, 0.75f)
                pullAndDamp(nodes[R_HAND], seatX + 4f, seatY - 4f, 0.12f, 0.75f)
                pullAndDamp(nodes[L_KNEE], seatX - 28f, seatY + 12f, 0.20f, 0.72f)
                pullAndDamp(nodes[R_KNEE], seatX - 16f, seatY + 14f, 0.20f, 0.72f)
                pullAndDamp(nodes[L_FOOT], seatX - 34f, min(krappyGroundY - 14f, seatY + 64f), 0.20f, 0.72f)
                pullAndDamp(nodes[R_FOOT], seatX - 18f, min(krappyGroundY - 14f, seatY + 64f), 0.20f, 0.72f)
            }
        } else if (isSittingOnChair) {
            autonomousMoveTargetObj = null
            autonomousCarryDestX = null
            val seatX = chairSeatRect.center.x
            val seatY = chairSeatRect.top - 10f + chairBounce
            pullAndDamp(nodes[PELVIS], seatX + 2f, seatY, 0.28f, 0.74f)
            pullAndDamp(nodes[L_HIP], seatX - 12f, seatY + 2f, 0.24f, 0.74f)
            pullAndDamp(nodes[R_HIP], seatX + 14f, seatY + 2f, 0.24f, 0.74f)
            pullAndDamp(nodes[NECK], seatX + 6f, seatY - 78f, 0.20f, 0.75f)
            val pelvisNow = nodes[PELVIS]
            val headPose = if (poseHoldTimerSec > 0f) posedLimbs[HEAD] else null
            pullAndDamp(
                nodes[HEAD],
                if (headPose != null) pelvisNow.x + headPose.x else seatX + 4f,
                if (headPose != null) pelvisNow.y + headPose.y else seatY - 124f,
                0.20f,
                0.75f,
            )
            applyPoseOrDefault(L_KNEE, seatX - 24f, seatY + 12f, 0.18f, 0.74f)
            applyPoseOrDefault(R_KNEE, seatX - 12f, seatY + 14f, 0.18f, 0.74f)
            applyPoseOrDefault(L_FOOT, seatX - 28f, min(krappyGroundY - 14f, seatY + 64f), 0.18f, 0.74f)
            applyPoseOrDefault(R_FOOT, seatX - 12f, min(krappyGroundY - 14f, seatY + 64f), 0.18f, 0.74f)
            if (poseHoldTimerSec > 0f) {
                for ((idx, rel) in posedLimbs) {
                    if (idx in listOf(L_ELBOW, R_ELBOW, L_HAND, R_HAND)) {
                        pullAndDamp(nodes[idx], pelvisNow.x + rel.x, pelvisNow.y + rel.y, 0.22f, 0.72f)
                    }
                }
            }
        } else if (!isKnockedOut && stealthHideTargetKind != null) {
            val coverObj = homeObjects[stealthHideTargetKind]
            if (coverObj != null) {
                val curX = nodes[PELVIS].x
                val diffX = coverObj.centerX - curX
                if (abs(diffX) > 30f && grabbedIndex < 0) {
                    isActivelyCrouchedInStealth = false
                    walkPoseStep(coverObj.centerX, boundsW, krappyGroundY, dtSec, carryingKind = null, speedPxPerSec = 290f)
                } else {
                    externalWalkTargetX = null
                    isActivelyCrouchedInStealth = true
                    val hideX = coverObj.centerX.coerceIn(46f, (boundsW - 46f).coerceAtLeast(46f))
                    val breathe = sin(idleTimeSec * 3.8f) * 1.4f
                    lookDirectionBias = if (hideX < boundsW * 0.5f) 0.5f else -0.5f
                    val footY = krappyGroundY - 12f
                    val kneeY = krappyGroundY - 30f
                    val pelvisY = krappyGroundY - 56f + breathe * 0.6f
                    val hipY = krappyGroundY - 54f + breathe * 0.6f
                    val neckY = krappyGroundY - 94f + breathe
                    val headY = krappyGroundY - 118f + breathe
                    pullAndDamp(nodes[L_FOOT], hideX - 24f, footY, 0.40f, 0.62f)
                    pullAndDamp(nodes[R_FOOT], hideX + 24f, footY, 0.40f, 0.62f)
                    pullAndDamp(nodes[L_KNEE], hideX - 30f, kneeY, 0.34f, 0.65f)
                    pullAndDamp(nodes[R_KNEE], hideX + 30f, kneeY, 0.34f, 0.65f)
                    pullAndDamp(nodes[L_HIP], hideX - 15f, hipY, 0.34f, 0.68f)
                    pullAndDamp(nodes[R_HIP], hideX + 15f, hipY, 0.34f, 0.68f)
                    pullAndDamp(nodes[PELVIS], hideX, pelvisY, 0.38f, 0.68f)
                    pullAndDamp(nodes[NECK], hideX, neckY, 0.34f, 0.70f)
                    pullAndDamp(nodes[HEAD], hideX, headY, 0.34f, 0.70f)
                    pullToward(nodes[L_SHOULDER], hideX - 26f, neckY + 5f, 0.24f)
                    pullToward(nodes[R_SHOULDER], hideX + 26f, neckY + 5f, 0.24f)
                    pullToward(nodes[L_ELBOW], hideX - 30f, pelvisY - 6f, 0.20f)
                    pullToward(nodes[R_ELBOW], hideX + 30f, pelvisY - 6f, 0.20f)
                    pullToward(nodes[L_HAND], hideX - 18f, pelvisY + 4f, 0.18f)
                    pullToward(nodes[R_HAND], hideX + 18f, pelvisY + 4f, 0.18f)
                }
            } else {
                isActivelyCrouchedInStealth = false
                stealthHideTargetKind = null
            }
        } else if (!isKnockedOut && externalWalkTargetX != null) {
            isActivelyCrouchedInStealth = false
            val dest = externalWalkTargetX!!
            walkPoseStep(dest, boundsW, krappyGroundY, dtSec, carryingKind = null)
        } else if (!isKnockedOut && (autonomousMoveTargetObj != null || krappyCarriedObject != null)) {
            isActivelyCrouchedInStealth = false
            currentLifeActivity = LifeActivity.STAND_CHILL
            stepAutonomousCarry(boundsW, krappyGroundY, dtSec)
        } else if (!isKnockedOut && standRecoveryFrames == 0 && speed < 10.5f && lowestNodeY > floorY - 185f) {
            isActivelyCrouchedInStealth = false
            if (poseHoldTimerSec > 0f && posedLimbs.isNotEmpty() && eatAnimTimerSec <= 0f) {
                currentLifeActivity = LifeActivity.STAND_CHILL
                activityTimerSec = 4.0f
            }
            stepAutonomousDailyLife(
                boundsW = boundsW,
                floorY = krappyGroundY,
                dtSec = dtSec,
                ownedFurnitureIds = lifeFurnitureIds,
                isHoldingSprayCan = isHoldingSprayCan,
                sprayTargetPos = sprayTargetPos,
            )
        } else {
            isActivelyCrouchedInStealth = false
        }

        val activelyWalking = grabbedIndex < 0 && !isSleeping && !isSittingOnChair && !isKnockedOut && (
            (stealthHideTargetKind != null && !isActivelyCrouchedInStealth) ||
                externalWalkTargetX != null ||
                autonomousMoveTargetObj != null ||
                krappyCarriedObject != null ||
                currentLifeActivity == LifeActivity.WALK_TO_SPOT
            )

        // Solve distance constraints + leg separation + wall/floor/chair collisions
        repeat(6) {
            for (s in sticks) {
                val a = nodes[s.a]
                val b = nodes[s.b]
                val dx = b.x - a.x
                val dy = b.y - a.y
                val dist = max(0.001f, hypot(dx, dy))
                val diff = (s.length - dist) / dist * s.stiffness
                val offsetX = dx * diff * 0.5f
                val offsetY = dy * diff * 0.5f
                if (s.a != grabbedIndex) {
                    a.x -= offsetX
                    a.y -= offsetY
                }
                if (s.b != grabbedIndex) {
                    b.x += offsetX
                    b.y += offsetY
                }
            }

            if (!isSleeping && !isKnockedOut && !activelyWalking) {
                enforceMinHorizontalOrder(nodes[L_KNEE], nodes[R_KNEE], minGap = 22f)
                enforceMinHorizontalOrder(nodes[L_FOOT], nodes[R_FOOT], minGap = 24f)
            }

            for (i in nodes.indices) {
                val n = nodes[i]
                val minX = n.radius + 10f
                val maxX = boundsW - n.radius - 10f
                val minY = n.radius + 10f
                val maxY = krappyGroundY - n.radius

                if (n.x < minX) {
                    val vx = n.x - n.oldX
                    recordImpact(minX, n.y, abs(vx))
                    n.x = minX
                    n.oldX = n.x + vx * 0.55f
                } else if (n.x > maxX) {
                    val vx = n.x - n.oldX
                    recordImpact(maxX, n.y, abs(vx))
                    n.x = maxX
                    n.oldX = n.x + vx * 0.55f
                }

                if (n.y < minY) {
                    val vy = n.y - n.oldY
                    recordImpact(n.x, minY, abs(vy))
                    n.y = minY
                    n.oldY = n.y + vy * 0.5f
                } else if (n.y > maxY) {
                    val vx = n.x - n.oldX
                    val vy = n.y - n.oldY
                    recordImpact(n.x, maxY, abs(vy))
                    n.y = maxY
                    n.oldY = n.y + vy * 0.35f
                    n.oldX = n.x - vx * 0.70f
                }

                val chairState = homeObjects[HomeObjectKind.CHAIR]
                if (grabbedObjectKind != HomeObjectKind.CHAIR &&
                    krappyCarriedObject != HomeObjectKind.CHAIR &&
                    chairState != null &&
                    (i == PELVIS || i == L_HIP || i == R_HIP) &&
                    n.x in (chairSeatRect.left - 12f)..(chairSeatRect.right + 12f) &&
                    n.y + n.radius >= chairSeatRect.top &&
                    n.oldY + n.radius <= chairSeatRect.top + 18f
                ) {
                    val impactVy = n.y - n.oldY
                    recordImpact(n.x, chairSeatRect.top, abs(impactVy))
                    n.y = chairSeatRect.top - n.radius
                    n.oldY = n.y + impactVy * 0.25f
                    if (impactVy > 2f) {
                        chairState.tiltVel += ((n.x - chairSeatRect.center.x) / 60f) * 0.08f
                        chairState.bounceY = min(10f, chairState.bounceY + impactVy * 0.6f)
                    }
                }
            }
        }
    }

    private fun chooseNextLifeActivity(boundsW: Float, ownedFurnitureIds: Set<String>) {
        activitySeed = (activitySeed * 1103515245 + 12345) and 0x7fffffff

        // Periodically autonomously move/rearrange unlocked portable apartment items so room feels alive
        if (autoRearrangeCooldownSec <= 0f) {
            val movable = homeObjects.values.filter {
                !it.isLocked && !it.kind.wallMounted && it.kind.portable && it.kind != HomeObjectKind.CHAIR
            }
            if (movable.isNotEmpty()) {
                val chosen = movable[activitySeed % movable.size]
                autoRearrangeCooldownSec = 24f + (activitySeed % 10).toFloat()
                commandKrappyMoveObject(chosen.kind, boundsW)
                return
            }
        }

        val options = mutableListOf<Triple<Float, LifeActivity, HomeObjectKind?>>()
        options += Triple(boundsW * 0.20f, LifeActivity.LOOK_OUT_WINDOW, null)
        options += Triple(boundsW * 0.45f, LifeActivity.LOOK_OUT_WINDOW, null)
        options += Triple(boundsW * 0.70f, LifeActivity.LOOK_OUT_WINDOW, null)
        options += Triple(boundsW * 0.30f, LifeActivity.STRETCH, null)
        options += Triple(boundsW * 0.58f, LifeActivity.STAND_CHILL, null)
        options += Triple(boundsW * 0.78f, LifeActivity.STAND_CHILL, null)

        fun addObjOption(kind: HomeObjectKind, activity: LifeActivity) {
            val st = homeObjects[kind] ?: return
            options += Triple(st.centerX, activity, kind)
        }

        addObjOption(HomeObjectKind.BOOMBOX, LifeActivity.VIBE_BOOMBOX)
        addObjOption(HomeObjectKind.BOOMBOX, LifeActivity.VIBE_BOOMBOX)
        addObjOption(HomeObjectKind.STEREO_DECK, LifeActivity.VIBE_BOOMBOX)
        addObjOption(HomeObjectKind.TURNTABLE, LifeActivity.SPIN_RECORDS)
        addObjOption(HomeObjectKind.ARCADE_TV, LifeActivity.WATCH_TV)
        addObjOption(HomeObjectKind.SMART_TV, LifeActivity.WATCH_TV)
        addObjOption(HomeObjectKind.GAMING_PC, LifeActivity.USE_COMPUTER)
        addObjOption(HomeObjectKind.MINI_FRIDGE, LifeActivity.CHECK_FRIDGE)
        addObjOption(HomeObjectKind.MICROWAVE, LifeActivity.CHECK_FRIDGE)
        addObjOption(HomeObjectKind.POTTED_PLANT, LifeActivity.CHECK_PLANT)
        addObjOption(HomeObjectKind.LAVA_LAMP, LifeActivity.CHECK_PLANT)
        addObjOption(HomeObjectKind.FLOOR_LAMP, LifeActivity.STAND_CHILL)
        addObjOption(HomeObjectKind.TRASH_CAN, LifeActivity.STAND_CHILL)

        val picked = options[activitySeed % options.size]
        val safeDest = picked.first.coerceIn(66f, (boundsW - 88f).coerceAtLeast(66f))
        if (abs(nodes[PELVIS].x - safeDest) < 28f) {
            currentLifeActivity = picked.second
            activityDestX = safeDest
            pendingArrivalObject = null
            if (picked.third != null) {
                pendingInteractedObject = picked.third
                homeObjects[picked.third]?.let { it.bounceY = 4f }
            }
            activityTimerSec = when (picked.second) {
                LifeActivity.STRETCH -> 2.8f
                LifeActivity.VIBE_BOOMBOX -> 5.8f
                else -> 3.6f + ((activitySeed ushr 4) % 3)
            }
        } else {
            currentLifeActivity = LifeActivity.WALK_TO_SPOT
            activityDestX = safeDest
            pendingArrivalActivity = picked.second
            pendingArrivalObject = picked.third
            activityTimerSec = 14.0f
        }
    }

    private fun stepAutonomousDailyLife(
        boundsW: Float,
        floorY: Float,
        dtSec: Float,
        ownedFurnitureIds: Set<String>,
        isHoldingSprayCan: Boolean = false,
        sprayTargetPos: Offset? = null,
    ) {
        if (autoRearrangeCooldownSec > 0f) {
            autoRearrangeCooldownSec = max(0f, autoRearrangeCooldownSec - dtSec)
        }
        activityTimerSec -= dtSec
        if (currentLifeActivity == LifeActivity.WALK_TO_SPOT) {
            val dest = activityDestX.coerceIn(62f, (boundsW - 88f).coerceAtLeast(62f))
            val curX = nodes[PELVIS].x
            val diffX = dest - curX
            if (abs(diffX) < 12f || activityTimerSec <= 0f) {
                currentLifeActivity = pendingArrivalActivity
                pendingArrivalObject?.let { objKind ->
                    pendingInteractedObject = objKind
                    if (objKind == HomeObjectKind.MINI_FRIDGE && pendingArrivalActivity == LifeActivity.CHECK_FRIDGE) {
                        pendingFridgeArrival = true
                    }
                    homeObjects[objKind]?.let { st ->
                        st.bounceY = 5f
                        st.tiltVel += 0.04f
                    }
                }
                pendingArrivalObject = null
                activityTimerSec = when (pendingArrivalActivity) {
                    LifeActivity.STRETCH -> 2.8f
                    LifeActivity.VIBE_BOOMBOX -> 6.0f
                    else -> 3.8f + (activitySeed % 3)
                }
            } else {
                val clampedDt = dtSec.coerceIn(0.008f, 0.04f)
                walkCyclePhase += clampedDt * 8.0f
                lookDirectionBias = if (diffX > 0f) 0.72f else -0.72f
                val maxStep = 152f * clampedDt
                val stepX = diffX.coerceIn(-maxStep, maxStep)
                val walkX = (curX + stepX).coerceIn(58f, (boundsW - 58f).coerceAtLeast(58f))
                val dir = if (diffX >= 0f) 1f else -1f
                val stride = sin(walkCyclePhase) * 24f
                val liftL = max(0f, sin(walkCyclePhase)) * 13f
                val liftR = max(0f, -sin(walkCyclePhase)) * 13f
                val stepBounce = abs(sin(walkCyclePhase)) * 3.0f
                val breathe = sin(idleTimeSec * 2.2f)

                val footY = floorY - 12f
                val kneeY = floorY - 58f - stepBounce * 0.4f
                val hipY = floorY - 102f - stepBounce
                val pelvisY = floorY - 104f - stepBounce
                val neckY = floorY - 184f - stepBounce + breathe * 1.2f
                val headY = floorY - 230f - stepBounce + breathe * 1.6f

                pullAndDamp(nodes[L_FOOT], walkX + stride, footY - liftL, 0.42f, 0.58f)
                pullAndDamp(nodes[R_FOOT], walkX - stride, footY - liftR, 0.42f, 0.58f)
                pullAndDamp(nodes[L_KNEE], walkX + stride * 0.58f + dir * 5f, kneeY - liftL * 0.55f, 0.34f, 0.65f)
                pullAndDamp(nodes[R_KNEE], walkX - stride * 0.58f + dir * 5f, kneeY - liftR * 0.55f, 0.34f, 0.65f)
                pullAndDamp(nodes[L_HIP], walkX - 15f, hipY, 0.30f, 0.70f)
                pullAndDamp(nodes[R_HIP], walkX + 15f, hipY, 0.30f, 0.70f)
                pullAndDamp(nodes[PELVIS], walkX, pelvisY, 0.36f, 0.68f)
                pullAndDamp(nodes[NECK], walkX + dir * 6f, neckY, 0.28f, 0.72f)
                pullAndDamp(nodes[HEAD], walkX + dir * 9f, headY, 0.28f, 0.72f)

                pullToward(nodes[L_SHOULDER], walkX - 32f, neckY + 6f, 0.24f)
                pullToward(nodes[R_SHOULDER], walkX + 32f, neckY + 6f, 0.24f)
                pullToward(nodes[L_ELBOW], walkX - 40f - stride * 0.52f, neckY + 46f, 0.16f)
                pullToward(nodes[R_ELBOW], walkX + 40f + stride * 0.52f, neckY + 46f, 0.16f)
                pullToward(nodes[L_HAND], walkX - 42f - stride * 0.85f, neckY + 82f, 0.14f)
                pullToward(nodes[R_HAND], walkX + 42f + stride * 0.85f, neckY + 82f, 0.14f)
                return
            }
        } else if (isHoldingSprayCan) {
            currentLifeActivity = LifeActivity.STAND_CHILL
        } else if (eatAnimTimerSec > 0f) {
            currentLifeActivity = LifeActivity.EAT_FOOD
        } else if (activityTimerSec <= 0f) {
            chooseNextLifeActivity(boundsW, ownedFurnitureIds)
        }

        // Balanced standing / micro-activity poses
        val rawFeetX = (nodes[L_FOOT].x + nodes[R_FOOT].x) * 0.5f
        val blendedX = rawFeetX * 0.72f + nodes[PELVIS].x * 0.28f
        val standX = blendedX.coerceIn(58f, (boundsW - 58f).coerceAtLeast(58f))
        val breathe = sin(idleTimeSec * 2.2f)
        val swayX = sin(idleTimeSec * 0.7f) * 3.5f

        var headShiftX = swayX * 0.5f
        var headShiftY = breathe * 1.8f
        var neckShiftX = swayX * 0.35f
        var shoulderGroove = 0f
        var lElbowTarget = Offset(standX - 42f, floorY - 138f + breathe * 1.2f)
        var rElbowTarget = Offset(standX + 42f, floorY - 138f + breathe * 1.2f)
        var lHandTarget = Offset(standX - 44f, floorY - 100f + breathe * 1.6f)
        var rHandTarget = Offset(standX + 44f, floorY - 100f + breathe * 1.6f)

        when (currentLifeActivity) {
            LifeActivity.LOOK_OUT_WINDOW -> {
                val winCenters = listOf(boundsW * 0.20f, boundsW * 0.45f, boundsW * 0.70f)
                val nearestWin = winCenters.minByOrNull { abs(it - standX) } ?: (boundsW * 0.45f)
                val towardWin = (nearestWin - standX).coerceIn(-1f, 1f)
                lookDirectionBias = if (abs(towardWin) < 0.2f) -0.45f else towardWin
                headShiftX = lookDirectionBias * 5f
                headShiftY -= 4f
                rElbowTarget = Offset(standX + 40f, floorY - 144f)
                rHandTarget = Offset(standX + 26f, floorY - 112f)
            }
            LifeActivity.VIBE_BOOMBOX -> {
                val groove = sin(idleTimeSec * 7.8f)
                lookDirectionBias = 0.25f
                headShiftY += groove * 5.5f
                headShiftX += sin(idleTimeSec * 3.9f) * 4f
                shoulderGroove = groove * 3.2f
                lElbowTarget = Offset(standX - 46f, floorY - 142f + groove * 5f)
                rElbowTarget = Offset(standX + 46f, floorY - 142f - groove * 5f)
                lHandTarget = Offset(standX - 42f, floorY - 122f + groove * 6f)
                rHandTarget = Offset(standX + 42f, floorY - 122f - groove * 6f)
            }
            LifeActivity.WATCH_TV -> {
                val tvX = homeObjects[HomeObjectKind.SMART_TV]?.centerX ?: homeObjects[HomeObjectKind.ARCADE_TV]?.centerX ?: (boundsW * 0.45f)
                lookDirectionBias = (tvX - standX).coerceIn(-0.8f, 0.8f)
                headShiftX = lookDirectionBias * 4f
                headShiftY += 2f
                lElbowTarget = Offset(standX - 38f, floorY - 144f)
                rElbowTarget = Offset(standX + 38f, floorY - 144f)
                lHandTarget = Offset(standX - 14f, floorY - 134f)
                rHandTarget = Offset(standX + 14f, floorY - 134f)
            }
            LifeActivity.USE_COMPUTER -> {
                lookDirectionBias = 0f
                headShiftY += 4f
                val tapL = sin(idleTimeSec * 14f) * 4f
                val tapR = -sin(idleTimeSec * 14f) * 4f
                lElbowTarget = Offset(standX - 36f, floorY - 138f)
                rElbowTarget = Offset(standX + 36f, floorY - 138f)
                lHandTarget = Offset(standX - 18f, floorY - 122f + tapL)
                rHandTarget = Offset(standX + 18f, floorY - 122f + tapR)
            }
            LifeActivity.CHECK_FRIDGE -> {
                val fridgeX = homeObjects[HomeObjectKind.MINI_FRIDGE]?.centerX ?: (standX + 40f)
                val fDir = if (fridgeX >= standX) 1f else -1f
                lookDirectionBias = 0.45f * fDir
                headShiftX = 5f * fDir
                rElbowTarget = Offset(standX + 42f * fDir, floorY - 144f)
                rHandTarget = Offset(standX + 34f * fDir, floorY - 104f + sin(idleTimeSec * 4.2f) * 6f)
            }
            LifeActivity.EAT_FOOD -> {
                val chew = 0.5f + 0.5f * sin(idleTimeSec * 12.5f)
                lookDirectionBias = 0.22f
                headShiftX = 2f
                headShiftY += chew * 3.8f
                shoulderGroove = chew * 2.2f
                lElbowTarget = Offset(standX - 38f, floorY - 142f)
                lHandTarget = Offset(standX - 24f, floorY - 116f + chew * 4f)
                rElbowTarget = Offset(standX + 32f, floorY - 166f - chew * 10f)
                rHandTarget = Offset(standX + 10f, floorY - 196f - chew * 16f)
            }
            LifeActivity.SPIN_RECORDS -> {
                lookDirectionBias = 0.2f
                val scratch = sin(idleTimeSec * 12f) * 8f
                lElbowTarget = Offset(standX - 38f, floorY - 140f)
                rElbowTarget = Offset(standX + 38f, floorY - 140f)
                lHandTarget = Offset(standX - 24f + scratch, floorY - 118f)
                rHandTarget = Offset(standX + 24f - scratch, floorY - 118f)
            }
            LifeActivity.CHECK_PLANT -> {
                lookDirectionBias = -0.8f
                headShiftX = -7f
                headShiftY += 4f
                lElbowTarget = Offset(standX - 48f, floorY - 132f)
                lHandTarget = Offset(standX - 54f, floorY - 88f + sin(idleTimeSec * 3.2f) * 5f)
            }
            LifeActivity.STRETCH -> {
                lookDirectionBias = 0f
                val stretchPhase = sin(((2.8f - activityTimerSec.coerceIn(0f, 2.8f)) / 2.8f) * PI.toFloat())
                headShiftY -= stretchPhase * 4f
                lElbowTarget = Offset(standX - 48f, floorY - 175f - stretchPhase * 46f)
                rElbowTarget = Offset(standX + 48f, floorY - 175f - stretchPhase * 46f)
                lHandTarget = Offset(standX - 30f, floorY - 196f - stretchPhase * 68f)
                rHandTarget = Offset(standX + 30f, floorY - 196f - stretchPhase * 68f)
            }
            else -> {
                lookDirectionBias = sin(idleTimeSec * 0.45f) * 0.55f
            }
        }

        if (isHoldingSprayCan) {
            val aimDir = sprayTargetPos?.let { (it.x - standX).coerceIn(-1f, 1f) } ?: 0.55f
            lookDirectionBias = if (abs(aimDir) < 0.25f) 0.45f else aimDir
            val shakeOffset = if (sprayTargetPos != null) {
                sin(idleTimeSec * 22f) * 4.5f
            } else {
                sin(idleTimeSec * 5.2f) * 2.5f
            }
            val aimY = if (sprayTargetPos != null) {
                (sprayTargetPos.y - 6f).coerceIn(floorY - 210f, floorY - 125f)
            } else {
                floorY - 156f
            }
            val handReachX = if (sprayTargetPos != null) {
                standX + (sprayTargetPos.x - standX).coerceIn(-58f, 64f)
            } else {
                standX + 46f
            }
            rElbowTarget = Offset(standX + 34f, (aimY + 26f).coerceAtMost(floorY - 128f))
            rHandTarget = Offset(handReachX, aimY + shakeOffset)
        }

        val footY = floorY - 12f
        val kneeY = floorY - 58f
        val hipY = floorY - 102f
        val pelvisY = floorY - 104f + abs(shoulderGroove) * 0.4f
        val neckY = floorY - 184f + breathe * 1.4f + shoulderGroove * 0.5f
        val headY = floorY - 230f + headShiftY

        pullAndDamp(nodes[PELVIS], standX + swayX * 0.45f, pelvisY, 0.28f, 0.74f)
        pullAndDamp(nodes[NECK], standX + neckShiftX, neckY, 0.24f, 0.75f)
        applyPoseOrDefault(HEAD, standX + headShiftX, headY, 0.25f, 0.75f)

        applyPoseOrDefault(L_FOOT, standX - 19f, footY, 0.34f, 0.65f)
        applyPoseOrDefault(R_FOOT, standX + 19f, footY, 0.34f, 0.65f)
        applyPoseOrDefault(L_KNEE, standX - 17f + swayX * 0.25f, kneeY, 0.26f, 0.72f)
        applyPoseOrDefault(R_KNEE, standX + 17f + swayX * 0.25f, kneeY, 0.26f, 0.72f)
        pullAndDamp(nodes[L_HIP], standX - 16f + swayX * 0.4f, hipY, 0.26f, 0.74f)
        pullAndDamp(nodes[R_HIP], standX + 16f + swayX * 0.4f, hipY, 0.26f, 0.74f)

        pullToward(nodes[L_SHOULDER], standX - 34f + neckShiftX, neckY + 6f + shoulderGroove, 0.20f)
        pullToward(nodes[R_SHOULDER], standX + 34f + neckShiftX, neckY + 6f - shoulderGroove, 0.20f)
        applyPoseOrDefault(L_ELBOW, lElbowTarget.x, lElbowTarget.y, 0.14f, 0.74f)
        applyPoseOrDefault(R_ELBOW, rElbowTarget.x, rElbowTarget.y, 0.14f, 0.74f)
        applyPoseOrDefault(L_HAND, lHandTarget.x, lHandTarget.y, 0.14f, 0.74f)
        applyPoseOrDefault(R_HAND, rHandTarget.x, rHandTarget.y, 0.14f, 0.74f)
    }

    private fun applyPoseOrDefault(
        nodeIdx: Int,
        defaultX: Float,
        defaultY: Float,
        strength: Float,
        velDamping: Float,
    ) {
        val posed = if (poseHoldTimerSec > 0f) posedLimbs[nodeIdx] else null
        if (posed != null) {
            val pelvis = nodes[PELVIS]
            pullAndDamp(nodes[nodeIdx], pelvis.x + posed.x, pelvis.y + posed.y, 0.24f, 0.70f)
        } else {
            pullAndDamp(nodes[nodeIdx], defaultX, defaultY, strength, velDamping)
        }
    }

    private fun stepAutonomousCarry(boundsW: Float, floorY: Float, dtSec: Float) {
        val targetObj = autonomousMoveTargetObj
        val carriedObj = krappyCarriedObject

        if (carriedObj == null && targetObj != null) {
            val st = homeObjects[targetObj]
            if (st == null) {
                autonomousMoveTargetObj = null
                return
            }
            val walkDestX = st.centerX.coerceIn(48f, (boundsW - 48f).coerceAtLeast(48f))
            walkPoseStep(walkDestX, boundsW, floorY, dtSec, carryingKind = null)
            if (abs(nodes[PELVIS].x - walkDestX) < 36f) {
                krappyCarriedObject = targetObj
                autonomousMoveTargetObj = null
                if (autonomousCarryDestX == null) {
                    val minX = targetObj.halfW + 30f
                    val maxX = (boundsW - targetObj.halfW - 44f).coerceAtLeast(minX)
                    autonomousCarryDestX = if (walkDestX > boundsW * 0.5f) {
                        (boundsW * 0.26f).coerceIn(minX, maxX)
                    } else {
                        (boundsW * 0.68f).coerceIn(minX, maxX)
                    }
                }
            }
        } else if (carriedObj != null) {
            val destX = (autonomousCarryDestX ?: nodes[PELVIS].x)
                .coerceIn(carriedObj.halfW + 24f, (boundsW - carriedObj.halfW - 24f).coerceAtLeast(carriedObj.halfW + 24f))
            walkPoseStep(destX, boundsW, floorY, dtSec, carryingKind = carriedObj)
            if (abs(nodes[PELVIS].x - destX) < 16f) {
                homeObjects[carriedObj]?.let { st ->
                    st.velX = 0f
                    st.velY = 2.5f
                }
                krappyCarriedObject = null
                autonomousCarryDestX = null
                recentlyDroppedObject = carriedObj
                carryCooldownSec = 0.7f
                pendingObjectClunk = true
            }
        }
    }

    private fun walkPoseStep(
        destX: Float,
        boundsW: Float,
        floorY: Float,
        dtSec: Float,
        carryingKind: HomeObjectKind?,
        speedPxPerSec: Float = 225f,
    ) {
        val clampedDt = dtSec.coerceIn(0.008f, 0.04f)
        val curX = nodes[PELVIS].x
        val diffX = destX - curX
        val maxStep = speedPxPerSec * clampedDt
        val stepX = diffX.coerceIn(-maxStep, maxStep)
        val walkX = (curX + stepX).coerceIn(48f, (boundsW - 48f).coerceAtLeast(48f))
        val moving = abs(diffX) > 6f
        if (moving) {
            walkCyclePhase += clampedDt * 11.5f
            lookDirectionBias = if (diffX >= 0f) 0.78f else -0.78f
        }
        val dir = if (diffX >= 0f) 1f else -1f
        val stride = if (moving) sin(walkCyclePhase) * 24f else 0f
        val liftL = if (moving) max(0f, sin(walkCyclePhase)) * 14f else 0f
        val liftR = if (moving) max(0f, -sin(walkCyclePhase)) * 14f else 0f
        val stepBounce = if (moving) abs(sin(walkCyclePhase)) * 3.2f else 0f
        val breathe = sin(idleTimeSec * 2.2f)

        val footY = floorY - 12f
        val kneeY = floorY - 58f - stepBounce * 0.4f
        val hipY = floorY - 102f - stepBounce
        val pelvisY = floorY - 104f - stepBounce
        val neckY = floorY - 184f - stepBounce + breathe * 1.2f
        val headY = floorY - 230f - stepBounce + breathe * 1.6f

        pullAndDamp(nodes[L_FOOT], walkX + stride, footY - liftL, 0.42f, 0.58f)
        pullAndDamp(nodes[R_FOOT], walkX - stride, footY - liftR, 0.42f, 0.58f)
        pullAndDamp(nodes[L_KNEE], walkX + stride * 0.58f + dir * 5f, kneeY - liftL * 0.55f, 0.34f, 0.65f)
        pullAndDamp(nodes[R_KNEE], walkX - stride * 0.58f + dir * 5f, kneeY - liftR * 0.55f, 0.34f, 0.65f)
        pullAndDamp(nodes[L_HIP], walkX - 15f, hipY, 0.30f, 0.70f)
        pullAndDamp(nodes[R_HIP], walkX + 15f, hipY, 0.30f, 0.70f)
        pullAndDamp(nodes[PELVIS], walkX, pelvisY, 0.36f, 0.68f)
        pullAndDamp(nodes[NECK], walkX + dir * (if (moving) 6f else 0f), neckY, 0.28f, 0.72f)
        pullAndDamp(nodes[HEAD], walkX + dir * (if (moving) 9f else 0f), headY, 0.28f, 0.72f)

        pullToward(nodes[L_SHOULDER], walkX - 32f, neckY + 6f, 0.24f)
        pullToward(nodes[R_SHOULDER], walkX + 32f, neckY + 6f, 0.24f)
        if (carryingKind != null) {
            val holdY = neckY + 42f
            pullToward(nodes[L_ELBOW], walkX - 36f, neckY + 34f, 0.22f)
            pullToward(nodes[R_ELBOW], walkX + 36f, neckY + 34f, 0.22f)
            pullToward(nodes[L_HAND], walkX - carryingKind.halfW * 0.65f, holdY, 0.30f)
            pullToward(nodes[R_HAND], walkX + carryingKind.halfW * 0.65f, holdY, 0.30f)
        } else {
            pullToward(nodes[L_ELBOW], walkX - 40f - stride * 0.45f, neckY + 46f, 0.16f)
            pullToward(nodes[R_ELBOW], walkX + 40f + stride * 0.45f, neckY + 46f, 0.16f)
            pullToward(nodes[L_HAND], walkX - 42f - stride * 0.75f, neckY + 82f, 0.14f)
            pullToward(nodes[R_HAND], walkX + 42f + stride * 0.75f, neckY + 82f, 0.14f)
        }
    }

    private fun stepAllHomeObjects(boundsW: Float, floorY: Float) {
        for ((kind, st) in homeObjects) {
            val minX = kind.halfW + 12f
            val maxX = (boundsW - kind.halfW - 12f).coerceAtLeast(minX)
            val minY = 24f
            val restY = if (kind.wallMounted) {
                (floorY - kind.height - 20f).coerceAtLeast(minY)
            } else {
                floorY - kind.height
            }

            if (grabbedObjectKind == kind) {
                val prevX = st.centerX
                val prevY = st.topY
                st.centerX += (objTargetX - st.centerX) * 0.65f
                st.topY += (objTargetY - st.topY) * 0.65f
                st.velX = st.centerX - prevX
                st.velY = st.topY - prevY
                val targetTilt = ((objTargetX - st.centerX) * 0.008f).coerceIn(-0.22f, 0.22f)
                st.tiltVel += (targetTilt - st.tiltRad) * 0.18f
                st.tiltVel *= 0.84f
                st.tiltRad += st.tiltVel
                st.bounceY *= 0.82f
            } else if (st.isLocked) {
                st.centerX = st.centerX.coerceIn(minX, maxX)
                st.topY = st.topY.coerceIn(minY, restY)
                st.velX = 0f
                st.velY = 0f
                st.tiltVel = 0f
                st.tiltRad = 0f
                st.wallRestY = null
                st.bounceY *= 0.82f
            } else if (krappyCarriedObject == kind) {
                val handMidX = (nodes[L_HAND].x + nodes[R_HAND].x) * 0.5f
                val handMidY = (nodes[L_HAND].y + nodes[R_HAND].y) * 0.5f
                val targetCx = handMidX.coerceIn(minX, maxX)
                val targetTopY = (handMidY - kind.height * 0.55f).coerceIn(minY, restY)
                st.velX = targetCx - st.centerX
                st.velY = targetTopY - st.topY
                st.centerX += st.velX * 0.72f
                st.topY += st.velY * 0.72f
                val targetTilt = (st.velX * 0.014f).coerceIn(-0.18f, 0.18f)
                st.tiltVel += (targetTilt - st.tiltRad) * 0.20f
                st.tiltVel *= 0.82f
                st.tiltRad += st.tiltVel
                st.bounceY *= 0.82f
            } else if (kind.wallMounted) {
                val dropRest = st.wallRestY
                if (dropRest != null) {
                    st.velY += 0.78f
                    st.centerX = (st.centerX + st.velX).coerceIn(minX, maxX)
                    st.topY += st.velY
                    if (st.topY >= dropRest) {
                        val impact = abs(st.velY)
                        st.topY = dropRest
                        if (impact > 4.0f) {
                            pendingObjectClunk = true
                            st.bounceY = min(7f, impact * 0.45f)
                            st.velY = -impact * 0.22f
                        } else {
                            st.velY = 0f
                            st.wallRestY = null
                        }
                    }
                    st.velX *= 0.82f
                } else {
                    // Wall-mounted item glides to a halt wherever placed or nudged
                    st.centerX = (st.centerX + st.velX).coerceIn(minX, maxX)
                    st.topY = (st.topY + st.velY).coerceIn(minY, restY)
                    st.velX *= 0.80f
                    st.velY *= 0.80f
                }
                st.tiltVel += (0f - st.tiltRad) * 0.18f
                st.tiltVel *= 0.84f
                st.tiltRad += st.tiltVel
                st.bounceY *= 0.82f
            } else {
                val onFloor = st.topY >= restY - 0.5f && abs(st.velY) < 1f
                if (!onFloor) {
                    st.velY += 0.85f
                }
                st.centerX += st.velX
                st.topY += st.velY

                if (st.centerX < minX) {
                    st.centerX = minX
                    st.velX = -st.velX * 0.45f
                } else if (st.centerX > maxX) {
                    st.centerX = maxX
                    st.velX = -st.velX * 0.45f
                }

                if (st.topY < minY) {
                    st.topY = minY
                    st.velY = -st.velY * 0.35f
                } else if (st.topY >= restY) {
                    val impactSpeed = abs(st.velY)
                    st.topY = restY
                    if (impactSpeed > 4.5f) {
                        pendingObjectClunk = true
                        st.bounceY = min(9f, impactSpeed * 0.55f)
                        st.velY = -impactSpeed * 0.24f
                    } else {
                        st.velY = 0f
                    }
                    st.velX *= 0.76f
                    if (abs(st.velX) < 0.08f) st.velX = 0f
                } else {
                    st.velX *= 0.985f
                }

                val targetTilt = (st.velX * 0.015f).coerceIn(-0.18f, 0.18f)
                st.tiltVel += (targetTilt - st.tiltRad) * 0.18f
                st.tiltVel *= 0.84f
                st.tiltRad += st.tiltVel
                st.bounceY *= 0.82f
            }
        }
    }

    fun isHustleHitActive(): Boolean = hustleHitTimerSec > 0f

    fun triggerHustleHit(impactX: Float, impactY: Float) {
        if (!initialized) return
        hustleHitTimerSec = 0.44f
        val head = nodes[HEAD]
        val neck = nodes[NECK]
        val dir = if (head.x >= impactX) 1f else -1f
        head.oldX = head.x - dir * 13f
        head.oldY = head.y + 9f
        neck.oldX = neck.x - dir * 9f
        neck.oldY = neck.y + 5f
        nodes[L_HAND].oldX = nodes[L_HAND].x + 11f
        nodes[L_HAND].oldY = nodes[L_HAND].y + 10f
        nodes[R_HAND].oldX = nodes[R_HAND].x - 11f
        nodes[R_HAND].oldY = nodes[R_HAND].y + 10f
    }

    fun triggerHustleCatch() {
        if (!initialized) return
        hustleCatchTimerSec = 0.22f
        nodes[L_HAND].oldY = nodes[L_HAND].y + 7f
        nodes[R_HAND].oldY = nodes[R_HAND].y + 7f
    }

    fun stepHustleRunner(
        targetX: Float,
        boundsW: Float,
        boundsH: Float,
        floorY: Float,
        isRunning: Boolean,
        dtSec: Float = 0.016f,
        isCrouching: Boolean = false,
    ) {
        if (!initialized || boundsW <= 0f || boundsH <= 0f) return
        idleTimeSec += dtSec
        if (hustleHitTimerSec > 0f) {
            hustleHitTimerSec = max(0f, hustleHitTimerSec - dtSec)
        }
        if (hustleCatchTimerSec > 0f) {
            hustleCatchTimerSec = max(0f, hustleCatchTimerSec - dtSec)
        }

        val gravity = 0.72f
        val damping = 0.975f
        for (i in nodes.indices) {
            val n = nodes[i]
            val vx = (n.x - n.oldX) * damping
            val vy = (n.y - n.oldY) * damping
            n.oldX = n.x
            n.oldY = n.y
            n.x += vx
            n.y += vy + gravity
        }

        val clampedTargetX = targetX.coerceIn(48f, (boundsW - 48f).coerceAtLeast(48f))
        val baseX = (nodes[PELVIS].x + (clampedTargetX - nodes[PELVIS].x) * 0.28f)
            .coerceIn(48f, (boundsW - 48f).coerceAtLeast(48f))
        val dx = clampedTargetX - nodes[PELVIS].x
        val moveRatio = (abs(dx) / 36f).coerceIn(0f, 1f)
        val lean = (dx * 0.26f).coerceIn(-22f, 22f)
        val breathe = sin(idleTimeSec * 2.4f)

        val stridePhase = idleTimeSec * 18f
        val stride = sin(stridePhase) * 26f * moveRatio
        val liftL = max(0f, sin(stridePhase)) * 18f * moveRatio
        val liftR = max(0f, -sin(stridePhase)) * 18f * moveRatio
        val bounceY = abs(sin(stridePhase)) * 5f * moveRatio
        val crouchDrop = if (isCrouching) 24f else 0f

        val footY = floorY - 12f
        val kneeY = floorY - 58f + crouchDrop * 0.45f
        val hipY = floorY - 102f - bounceY + crouchDrop * 0.75f
        val pelvisY = floorY - 104f - bounceY + crouchDrop * 0.75f
        val neckY = floorY - 184f - bounceY + breathe * 1.3f + crouchDrop
        val headY = floorY - 230f - bounceY + breathe * 1.7f + crouchDrop

        if (hustleHitTimerSec > 0.14f) {
            pullAndDamp(nodes[L_FOOT], baseX - 20f, footY, 0.26f, 0.70f)
            pullAndDamp(nodes[R_FOOT], baseX + 20f, footY, 0.26f, 0.70f)
            pullAndDamp(nodes[PELVIS], baseX, pelvisY + 6f, 0.18f, 0.78f)
            pullToward(nodes[NECK], baseX - lean * 0.4f, neckY + 10f, 0.08f)
        } else {
            pullAndDamp(nodes[L_FOOT], baseX - 19f + stride, footY - liftL, 0.36f, 0.65f)
            pullAndDamp(nodes[R_FOOT], baseX + 19f - stride, footY - liftR, 0.36f, 0.65f)
            pullAndDamp(nodes[L_KNEE], baseX - 17f + stride * 0.55f, kneeY - liftL * 0.6f, 0.28f, 0.72f)
            pullAndDamp(nodes[R_KNEE], baseX + 17f - stride * 0.55f, kneeY - liftR * 0.6f, 0.28f, 0.72f)
            pullAndDamp(nodes[L_HIP], baseX - 16f, hipY, 0.28f, 0.74f)
            pullAndDamp(nodes[R_HIP], baseX + 16f, hipY, 0.28f, 0.74f)
            pullAndDamp(nodes[PELVIS], baseX, pelvisY, 0.32f, 0.74f)
            pullAndDamp(nodes[NECK], baseX + lean * 0.55f, neckY, 0.26f, 0.75f)
            pullAndDamp(nodes[HEAD], baseX + lean * 0.90f, headY, 0.26f, 0.75f)

            val catchLift = if (hustleCatchTimerSec > 0f) 16f else 0f
            val rummageReach = if (isCrouching) sin(idleTimeSec * 16f) * 10f else 0f
            pullToward(nodes[L_SHOULDER], baseX - 34f + lean * 0.5f, neckY + 6f, 0.22f)
            pullToward(nodes[R_SHOULDER], baseX + 34f + lean * 0.5f, neckY + 6f, 0.22f)
            if (isRunning || isCrouching) {
                pullToward(nodes[L_ELBOW], baseX - 46f + lean * 0.5f, neckY + 26f, 0.18f)
                pullToward(nodes[R_ELBOW], baseX + 46f + lean * 0.5f, neckY + 26f, 0.18f)
                pullToward(nodes[L_HAND], baseX - 30f + lean * 0.6f + rummageReach, neckY + 34f - catchLift, 0.18f)
                pullToward(nodes[R_HAND], baseX + 30f + lean * 0.6f - rummageReach, neckY + 34f - catchLift, 0.18f)
            } else {
                pullToward(nodes[L_ELBOW], baseX - 44f, neckY + 34f + breathe * 1.2f, 0.14f)
                pullToward(nodes[R_ELBOW], baseX + 44f, neckY + 34f + breathe * 1.2f, 0.14f)
                pullToward(nodes[L_HAND], baseX - 28f, neckY + 52f + breathe * 1.5f, 0.12f)
                pullToward(nodes[R_HAND], baseX + 28f, neckY + 52f + breathe * 1.5f, 0.12f)
            }
        }

        repeat(6) {
            for (s in sticks) {
                val a = nodes[s.a]
                val b = nodes[s.b]
                val sdx = b.x - a.x
                val sdy = b.y - a.y
                val dist = max(0.001f, hypot(sdx, sdy))
                val diff = (s.length - dist) / dist * s.stiffness
                val offsetX = sdx * diff * 0.5f
                val offsetY = sdy * diff * 0.5f
                a.x -= offsetX
                a.y -= offsetY
                b.x += offsetX
                b.y += offsetY
            }
            enforceMinHorizontalOrder(nodes[L_KNEE], nodes[R_KNEE], minGap = 22f)
            enforceMinHorizontalOrder(nodes[L_FOOT], nodes[R_FOOT], minGap = 24f)
            for (i in nodes.indices) {
                val n = nodes[i]
                val minX = n.radius + 8f
                val maxX = boundsW - n.radius - 8f
                val minY = n.radius + 8f
                val maxY = floorY - n.radius
                if (n.x < minX) {
                    val vx = n.x - n.oldX
                    n.x = minX
                    n.oldX = n.x + vx * 0.45f
                } else if (n.x > maxX) {
                    val vx = n.x - n.oldX
                    n.x = maxX
                    n.oldX = n.x + vx * 0.45f
                }
                if (n.y < minY) {
                    val vy = n.y - n.oldY
                    n.y = minY
                    n.oldY = n.y + vy * 0.45f
                } else if (n.y > maxY) {
                    val vx = n.x - n.oldX
                    val vy = n.y - n.oldY
                    n.y = maxY
                    n.oldY = n.y + vy * 0.30f
                    n.oldX = n.x - vx * 0.72f
                }
            }
        }
    }

    fun stepAsNpcRagdoll(
        boundsW: Float,
        boundsH: Float,
        floorY: Float,
        targetX: Float,
        facingDir: Float,
        isMoving: Boolean,
        walkPhase: Float,
        isCarrying: Boolean = false,
        isWaving: Boolean = false,
        isSwatRam: Boolean = false,
        isHoldingBag: Boolean = false,
        dtSec: Float = 0.016f,
    ) {
        if (boundsW <= 0f || boundsH <= 0f) return
        initIfNeeded(targetX, floorY, boundsH)
        idleTimeSec += dtSec
        val krappyGroundY = foregroundFloorY(boundsH, floorY)

        val gravity = 0.72f
        val damping = 0.980f
        for (i in nodes.indices) {
            if (i == grabbedIndex) continue
            val n = nodes[i]
            val vx = (n.x - n.oldX) * damping
            val vy = (n.y - n.oldY) * damping
            n.oldX = n.x
            n.oldY = n.y
            n.x += vx
            n.y += vy + gravity
        }

        if (grabbedIndex >= 0) {
            val g = nodes[grabbedIndex]
            g.oldX = g.x
            g.oldY = g.y
            g.x += (grabTarget.x - g.x) * 0.78f
            g.y += (grabTarget.y - g.y) * 0.78f
        } else if (currentSpeed() < 9.5f) {
            val dir = if (facingDir >= 0f) 1f else -1f
            lookDirectionBias = 0.65f * dir
            val curX = nodes[PELVIS].x
            val clampedDest = targetX.coerceIn(58f, (boundsW - 32f).coerceAtLeast(58f))
            val walkX = curX + (clampedDest - curX).coerceIn(-16f, 16f) * 0.36f
            val breathe = sin(idleTimeSec * 2.1f)
            val stride = if (isMoving) sin(walkPhase) * 23f else 0f
            val liftL = if (isMoving) max(0f, sin(walkPhase)) * 13f else 0f
            val liftR = if (isMoving) max(0f, -sin(walkPhase)) * 13f else 0f
            val stepBounce = if (isMoving) abs(sin(walkPhase)) * 3.2f else 0f

            val footY = krappyGroundY - 12f
            val kneeY = krappyGroundY - 58f - stepBounce * 0.4f
            val hipY = krappyGroundY - 102f - stepBounce
            val pelvisY = krappyGroundY - 104f - stepBounce
            val neckY = krappyGroundY - 184f - stepBounce + breathe * 1.2f
            val headY = krappyGroundY - 230f - stepBounce + breathe * 1.6f

            pullAndDamp(nodes[L_FOOT], walkX - 18f + stride, footY - liftL, 0.38f, 0.62f)
            pullAndDamp(nodes[R_FOOT], walkX + 18f - stride, footY - liftR, 0.38f, 0.62f)
            pullAndDamp(nodes[L_KNEE], walkX - 16f + stride * 0.58f + dir * 4f, kneeY - liftL * 0.55f, 0.30f, 0.68f)
            pullAndDamp(nodes[R_KNEE], walkX + 16f - stride * 0.58f + dir * 4f, kneeY - liftR * 0.55f, 0.30f, 0.68f)
            pullAndDamp(nodes[L_HIP], walkX - 15f, hipY, 0.28f, 0.72f)
            pullAndDamp(nodes[R_HIP], walkX + 15f, hipY, 0.28f, 0.72f)
            pullAndDamp(nodes[PELVIS], walkX, pelvisY, 0.34f, 0.70f)
            pullAndDamp(nodes[NECK], walkX + dir * 4f, neckY, 0.26f, 0.74f)
            pullAndDamp(nodes[HEAD], walkX + dir * 7f, headY, 0.26f, 0.74f)

            pullToward(nodes[L_SHOULDER], walkX - 32f, neckY + 6f, 0.22f)
            pullToward(nodes[R_SHOULDER], walkX + 32f, neckY + 6f, 0.22f)

            when {
                isCarrying || isSwatRam -> {
                    pullToward(nodes[L_ELBOW], walkX + dir * 10f - 18f, neckY + 34f, 0.18f)
                    pullToward(nodes[R_ELBOW], walkX + dir * 10f + 18f, neckY + 34f, 0.18f)
                    pullToward(nodes[L_HAND], walkX + dir * 24f - 12f, neckY + 42f, 0.18f)
                    pullToward(nodes[R_HAND], walkX + dir * 24f + 12f, neckY + 42f, 0.18f)
                }
                isWaving -> {
                    val waveBob = sin(idleTimeSec * 6f) * 10f
                    pullToward(nodes[L_ELBOW], walkX - 44f, neckY + 18f, 0.18f)
                    pullToward(nodes[L_HAND], walkX - 48f, neckY - 20f + waveBob, 0.18f)
                    pullToward(nodes[R_ELBOW], walkX + 42f, neckY + 46f + breathe * 1.2f, 0.14f)
                    pullToward(nodes[R_HAND], walkX + 44f, neckY + 84f + breathe * 1.4f, 0.14f)
                }
                isHoldingBag -> {
                    pullToward(nodes[L_ELBOW], walkX - 44f, neckY + 38f, 0.16f)
                    pullToward(nodes[L_HAND], walkX - 48f, neckY + 56f + breathe * 2f, 0.16f)
                    pullToward(nodes[R_ELBOW], walkX + 42f, neckY + 46f + breathe * 1.2f, 0.14f)
                    pullToward(nodes[R_HAND], walkX + 44f, neckY + 84f + breathe * 1.4f, 0.14f)
                }
                else -> {
                    pullToward(nodes[L_ELBOW], walkX - 42f - stride * 0.50f, neckY + 46f, 0.16f)
                    pullToward(nodes[R_ELBOW], walkX + 42f + stride * 0.50f, neckY + 46f, 0.16f)
                    pullToward(nodes[L_HAND], walkX - 44f - stride * 0.85f, neckY + 82f, 0.14f)
                    pullToward(nodes[R_HAND], walkX + 44f + stride * 0.85f, neckY + 82f, 0.14f)
                }
            }
        }

        val solverIterations = if (grabbedIndex >= 0 || currentSpeed() > 5.5f) 5 else 3
        repeat(solverIterations) {
            for (s in sticks) {
                val a = nodes[s.a]
                val b = nodes[s.b]
                val sdx = b.x - a.x
                val sdy = b.y - a.y
                val dist = max(0.001f, hypot(sdx, sdy))
                val diff = (s.length - dist) / dist * s.stiffness
                val offsetX = sdx * diff * 0.5f
                val offsetY = sdy * diff * 0.5f
                if (s.a != grabbedIndex) {
                    a.x -= offsetX
                    a.y -= offsetY
                }
                if (s.b != grabbedIndex) {
                    b.x += offsetX
                    b.y += offsetY
                }
            }
            if (!isMoving) {
                enforceMinHorizontalOrder(nodes[L_KNEE], nodes[R_KNEE], minGap = 20f)
                enforceMinHorizontalOrder(nodes[L_FOOT], nodes[R_FOOT], minGap = 22f)
            }
            for (i in nodes.indices) {
                val n = nodes[i]
                val minX = n.radius + 8f
                val maxX = boundsW - n.radius - 4f
                val minY = n.radius + 8f
                val maxY = krappyGroundY - n.radius
                if (n.x < minX) {
                    val vx = n.x - n.oldX
                    n.x = minX
                    n.oldX = n.x + vx * 0.45f
                } else if (n.x > maxX) {
                    val vx = n.x - n.oldX
                    n.x = maxX
                    n.oldX = n.x + vx * 0.45f
                }
                if (n.y < minY) {
                    val vy = n.y - n.oldY
                    n.y = minY
                    n.oldY = n.y + vy * 0.45f
                } else if (n.y > maxY) {
                    val vx = n.x - n.oldX
                    val vy = n.y - n.oldY
                    n.y = maxY
                    n.oldY = n.y + vy * 0.30f
                    n.oldX = n.x - vx * 0.72f
                }
            }
        }
    }

    private fun enforceMinHorizontalOrder(left: RagdollNode, right: RagdollNode, minGap: Float) {
        val dx = right.x - left.x
        if (dx < minGap && left !== nodes.getOrNull(grabbedIndex) && right !== nodes.getOrNull(grabbedIndex)) {
            val adjust = (minGap - dx) * 0.35f
            left.x -= adjust
            right.x += adjust
        }
    }

    private fun pullToward(node: RagdollNode, targetX: Float, targetY: Float, strength: Float) {
        node.x += (targetX - node.x) * strength
        node.y += (targetY - node.y) * strength
    }

    private fun pullAndDamp(
        node: RagdollNode,
        targetX: Float,
        targetY: Float,
        strength: Float,
        velDamping: Float,
    ) {
        val vx = (node.x - node.oldX) * velDamping
        val vy = (node.y - node.oldY) * velDamping
        node.oldX = node.x - vx
        node.oldY = node.y - vy
        node.x += (targetX - node.x) * strength
        node.y += (targetY - node.y) * strength
    }

    fun resetSandboxPose(centerX: Float, floorY: Float, boundsH: Float = floorY / 0.85f) {
        initialized = false
        grabbedIndex = -1
        standRecoveryFrames = 0
        initIfNeeded(centerX, floorY, boundsH)
    }

    fun applyRadialExplosion(
        originX: Float,
        originY: Float,
        radius: Float = 420f,
        strength: Float = 26f,
        upwardLift: Float = 15f,
    ): Boolean {
        if (!initialized || nodes.isEmpty()) return false
        var hitAny = false
        for (i in nodes.indices) {
            val n = nodes[i]
            val dx = n.x - originX
            val dy = n.y - originY
            val dist = hypot(dx, dy)
            if (dist <= radius) {
                hitAny = true
                val falloff = (1f - (dist / radius)).coerceIn(0.22f, 1f)
                val normLen = max(8f, dist)
                val dirX = if (dist < 4f) ((i % 2) * 2f - 1f) * 0.6f else dx / normLen
                val dirY = if (dist < 4f) -0.8f else dy / normLen
                val spinBias = ((i % 5) - 2) * 1.4f * falloff
                val impulseX = dirX * strength * falloff + spinBias
                val impulseY = dirY * strength * falloff - upwardLift * falloff
                n.oldX = n.x - impulseX.coerceIn(-38f, 38f)
                n.oldY = n.y - impulseY.coerceIn(-38f, 38f)
            }
        }
        if (hitAny) {
            standRecoveryFrames = 44
            clearPosedLimbs()
            lookDirectionBias = 0f
        }
        return hitAny
    }

    fun applyShakeQuake(
        dirX: Float,
        dirY: Float,
        intensity: Float = 22f,
    ) {
        if (!initialized || nodes.isEmpty()) return
        val clampedMag = intensity.coerceIn(6f, 36f)
        for (i in nodes.indices) {
            val n = nodes[i]
            val limbChaosX = ((i * 37) % 11 - 5) * 0.85f
            val limbChaosY = ((i * 53) % 9) * 0.75f
            val ix = (dirX * clampedMag + limbChaosX).coerceIn(-34f, 34f)
            val iy = (-abs(dirY * 0.65f + 0.55f) * clampedMag - limbChaosY).coerceIn(-34f, -4f)
            n.oldX = n.x - ix
            n.oldY = n.y - iy
        }
        standRecoveryFrames = 48
        clearPosedLimbs()
        lookDirectionBias = 0f
    }

    fun stepSandboxRagdoll(
        boundsW: Float,
        boundsH: Float,
        floorY: Float,
        gravityScale: Float = 1f,
        obstacles: List<Rect> = emptyList(),
        standBiasX: Float? = null,
        dtSec: Float = 0.016f,
    ): Float {
        if (!initialized || boundsW <= 0f || boundsH <= 0f || nodes.size != 15) return 0f
        idleTimeSec += dtSec
        if (standRecoveryFrames > 0) {
            standRecoveryFrames--
        }

        val gravity = 0.72f * gravityScale
        val damping = if (abs(gravityScale) < 0.08f) 0.992f else 0.984f
        for (i in nodes.indices) {
            if (i == grabbedIndex) continue
            val n = nodes[i]
            val vx = (n.x - n.oldX) * damping
            val vy = (n.y - n.oldY) * damping
            n.oldX = n.x
            n.oldY = n.y
            n.x += vx
            n.y += vy + gravity
        }

        val speed = currentSpeed()
        if (grabbedIndex >= 0) {
            val g = nodes[grabbedIndex]
            g.oldX = g.x
            g.oldY = g.y
            g.x += (grabTarget.x - g.x) * 0.78f
            g.y += (grabTarget.y - g.y) * 0.78f
        } else if (gravityScale > 0.25f && standRecoveryFrames == 0 && speed < 2.2f && nodes[PELVIS].y > floorY - 145f) {
            val standX = (standBiasX ?: nodes[PELVIS].x).coerceIn(58f, (boundsW - 58f).coerceAtLeast(58f))
            val breathe = sin(idleTimeSec * 2.2f)
            val footY = floorY - 12f
            val kneeY = floorY - 58f
            val hipY = floorY - 102f
            val pelvisY = floorY - 104f
            val neckY = floorY - 184f + breathe * 1.2f
            val headY = floorY - 230f + breathe * 1.6f
            pullAndDamp(nodes[L_FOOT], standX - 18f, footY, 0.14f, 0.76f)
            pullAndDamp(nodes[R_FOOT], standX + 18f, footY, 0.14f, 0.76f)
            pullAndDamp(nodes[L_KNEE], standX - 16f, kneeY, 0.12f, 0.78f)
            pullAndDamp(nodes[R_KNEE], standX + 16f, kneeY, 0.12f, 0.78f)
            pullAndDamp(nodes[PELVIS], standX, pelvisY, 0.15f, 0.78f)
            pullAndDamp(nodes[L_HIP], standX - 15f, hipY, 0.12f, 0.78f)
            pullAndDamp(nodes[R_HIP], standX + 15f, hipY, 0.12f, 0.78f)
            pullAndDamp(nodes[NECK], standX, neckY, 0.12f, 0.80f)
            pullAndDamp(nodes[HEAD], standX, headY, 0.12f, 0.80f)
        }

        var peakImpactSpeed = 0f
        repeat(6) {
            for (s in sticks) {
                val a = nodes[s.a]
                val b = nodes[s.b]
                val sdx = b.x - a.x
                val sdy = b.y - a.y
                val dist = max(0.001f, hypot(sdx, sdy))
                val diff = (s.length - dist) / dist * s.stiffness
                val offsetX = sdx * diff * 0.5f
                val offsetY = sdy * diff * 0.5f
                if (s.a != grabbedIndex) {
                    a.x -= offsetX
                    a.y -= offsetY
                }
                if (s.b != grabbedIndex) {
                    b.x += offsetX
                    b.y += offsetY
                }
            }

            for (i in nodes.indices) {
                val n = nodes[i]
                val minX = n.radius + 10f
                val maxX = (boundsW - n.radius - 10f).coerceAtLeast(minX)
                val minY = n.radius + 10f
                val maxY = (floorY - n.radius).coerceAtLeast(minY)

                if (n.x < minX) {
                    val vx = n.x - n.oldX
                    peakImpactSpeed = max(peakImpactSpeed, abs(vx))
                    n.x = minX
                    n.oldX = n.x + vx * 0.58f
                } else if (n.x > maxX) {
                    val vx = n.x - n.oldX
                    peakImpactSpeed = max(peakImpactSpeed, abs(vx))
                    n.x = maxX
                    n.oldX = n.x + vx * 0.58f
                }

                if (n.y < minY) {
                    val vy = n.y - n.oldY
                    peakImpactSpeed = max(peakImpactSpeed, abs(vy))
                    n.y = minY
                    n.oldY = n.y + vy * 0.58f
                } else if (n.y > maxY) {
                    val vx = n.x - n.oldX
                    val vy = n.y - n.oldY
                    peakImpactSpeed = max(peakImpactSpeed, abs(vy))
                    n.y = maxY
                    n.oldY = n.y + vy * 0.44f
                    n.oldX = n.x - vx * 0.80f
                }

                for (rect in obstacles) {
                    val closestX = n.x.coerceIn(rect.left, rect.right)
                    val closestY = n.y.coerceIn(rect.top, rect.bottom)
                    val cdx = n.x - closestX
                    val cdy = n.y - closestY
                    val dist = hypot(cdx, cdy)
                    if (dist < n.radius) {
                        val vx = n.x - n.oldX
                        val vy = n.y - n.oldY
                        val hitSpeed = hypot(vx, vy)
                        peakImpactSpeed = max(peakImpactSpeed, hitSpeed)
                        if (dist > 0.001f) {
                            val nx = cdx / dist
                            val ny = cdy / dist
                            val overlap = n.radius - dist
                            n.x += nx * overlap
                            n.y += ny * overlap
                            val vn = vx * nx + vy * ny
                            if (vn < 0f) {
                                n.oldX = n.x - (vx - 1.52f * vn * nx)
                                n.oldY = n.y - (vy - 1.52f * vn * ny)
                            }
                        } else {
                            // Node center inside rect: push out along shortest axis
                            val penLeft = abs(n.x - rect.left)
                            val penRight = abs(rect.right - n.x)
                            val penTop = abs(n.y - rect.top)
                            val penBottom = abs(rect.bottom - n.y)
                            when (minOf(penLeft, penRight, penTop, penBottom)) {
                                penTop -> {
                                    n.y = rect.top - n.radius
                                    n.oldY = n.y + vy * 0.45f
                                }
                                penBottom -> {
                                    n.y = rect.bottom + n.radius
                                    n.oldY = n.y + vy * 0.45f
                                }
                                penLeft -> {
                                    n.x = rect.left - n.radius
                                    n.oldX = n.x + vx * 0.55f
                                }
                                else -> {
                                    n.x = rect.right + n.radius
                                    n.oldX = n.x + vx * 0.55f
                                }
                            }
                        }
                    }
                }
            }
        }
        return peakImpactSpeed
    }
}
