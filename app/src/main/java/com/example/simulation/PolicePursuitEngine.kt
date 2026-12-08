package com.example.simulation

import androidx.compose.ui.geometry.Rect
import kotlin.math.abs

enum class PoliceEvasionMode {
    NONE,
    HIDING_IN_APT,
    FLEEING_FIRE_ESCAPE,
}

enum class FireEscapeStage {
    EXITING_APT,
    DESCENDING_ESCAPE,
    RUNNING_OUTSIDE_STREET,
    RETURNING_INSIDE_DOOR,
    CAUGHT_OUTSIDE,
}

data class PoliceEvasionState(
    val mode: PoliceEvasionMode = PoliceEvasionMode.NONE,
    val visitId: Long = 0L,
    val hidingObjectId: String? = null,
    val hidingObjectLabel: String? = null,
    val isBehindCover: Boolean = false,
    val spottedByPolice: Boolean = false,
    val spottedOfficerName: String? = null,
    val nearestOfficerDistPx: Float = Float.MAX_VALUE,
    val evadeElapsedSec: Float = 0f,
    val fireEscapeStage: FireEscapeStage = FireEscapeStage.EXITING_APT,
    val stageProgress: Float = 0f,
    val outsideRunnerXNorm: Float = 0.06f,
    val outsideChaserXNorm: Float = -0.06f,
    val sprintBoostTimerSec: Float = 0f,
    val sprintBoostCount: Int = 0,
    val isSwatPursuit: Boolean = false,
)

object PolicePursuitEngine {

    const val FIRE_ESCAPE_CENTER_X: Float = 56f
    const val EXTERIOR_START_X_NORM: Float = 0.06f
    const val EXTERIOR_DOOR_ENTRY_X_NORM: Float = 0.90f

    fun fireEscapeRect(floorY: Float): Rect {
        val height = (floorY * 0.62f).coerceIn(190f, 265f)
        val top = (floorY - height).coerceAtLeast(28f)
        return Rect(left = 14f, top = top, right = 98f, bottom = floorY - 4f)
    }

    /**
     * How close an officer has to walk to Krappy before seeing him behind a given apartment object.
     * Large furniture provides strong cover (cops won't see Krappy until right next to it).
     */
    fun coverDetectionRadiusPx(kind: HomeObjectKind?): Float {
        return when (kind) {
            null -> 340f
            HomeObjectKind.IRON_FRAME_BED,
            HomeObjectKind.FUTON,
            HomeObjectKind.MINI_FRIDGE,
            HomeObjectKind.SMART_TV,
            HomeObjectKind.GAMING_PC,
            HomeObjectKind.ARCADE_TV,
            -> 86f
            HomeObjectKind.AIR_MATTRESS,
            HomeObjectKind.STEREO_DECK,
            HomeObjectKind.TURNTABLE,
            HomeObjectKind.CHAIR,
            HomeObjectKind.TRASH_CAN,
            HomeObjectKind.MICROWAVE,
            -> 120f
            HomeObjectKind.BOOMBOX,
            HomeObjectKind.CRATE_LAMP,
            HomeObjectKind.LAVA_LAMP,
            HomeObjectKind.BOX_FAN,
            HomeObjectKind.POTTED_PLANT,
            HomeObjectKind.FLOOR_LAMP,
            -> 154f
            HomeObjectKind.WALL_CLOCK,
            HomeObjectKind.NEON_CLOCK,
            HomeObjectKind.STREET_SHRINE,
            HomeObjectKind.NEON_SIGN,
            HomeObjectKind.ALARM_RADIO,
            -> 320f
        }
    }

    fun isConcealingCover(kind: HomeObjectKind): Boolean = !kind.wallMounted

    fun findCoveringObject(
        krappyX: Float,
        krappyPelvisY: Float,
        floorY: Float,
        homeObjects: Collection<HomeObjectState>,
    ): HomeObjectState? {
        if (krappyPelvisY < floorY - 190f) return null
        return homeObjects
            .asSequence()
            .filter { isConcealingCover(it.kind) }
            .filter { obj -> abs(krappyX - obj.centerX) <= obj.kind.halfW + 30f }
            .minByOrNull { obj ->
                coverDetectionRadiusPx(obj.kind) + abs(krappyX - obj.centerX) * 0.4f
            }
    }

    fun pickBestCoverObject(
        krappyX: Float,
        homeObjects: Collection<HomeObjectState>,
    ): HomeObjectState? {
        return homeObjects
            .asSequence()
            .filter { isConcealingCover(it.kind) }
            .minByOrNull { obj ->
                coverDetectionRadiusPx(obj.kind) * 1.4f + abs(krappyX - obj.centerX) * 0.35f
            }
    }

    /**
     * Evaluates line-of-sight & proximity stealth:
     * - Exposed in the open -> spotted from up to ~340px away.
     * - Hidden behind an object -> police CANNOT see Krappy from afar,
     *   only spotting him when an officer gets close to that object!
     */
    fun canOfficerSeeKrappy(
        officerX: Float,
        officerFacing: Float,
        krappyX: Float,
        krappyPelvisY: Float,
        floorY: Float,
        hiddenBehind: HomeObjectKind?,
    ): Boolean {
        val dx = krappyX - officerX
        val dist = abs(dx)
        if (hiddenBehind == null || !isConcealingCover(hiddenBehind) || krappyPelvisY < floorY - 190f) {
            val lookingToward = dx * officerFacing >= -30f
            return if (lookingToward) dist <= 340f else dist <= 135f
        }
        val baseRadius = coverDetectionRadiusPx(hiddenBehind)
        val facingToward = dx * officerFacing >= 0f
        val effectiveRadius = if (facingToward) baseRadius else baseRadius * 0.68f
        return dist <= effectiveRadius
    }

    fun stepFireEscapePursuit(
        current: PoliceEvasionState,
        krappyX: Float,
        dtSec: Float,
        krappyEnergy: Double,
    ): PoliceEvasionState {
        if (current.mode != PoliceEvasionMode.FLEEING_FIRE_ESCAPE) return current
        val dt = dtSec.coerceIn(0.004f, 0.05f)
        val nextBoostTimer = (current.sprintBoostTimerSec - dt).coerceAtLeast(0f)

        return when (current.fireEscapeStage) {
            FireEscapeStage.EXITING_APT -> {
                val nextProgress = (current.stageProgress + dt / 1.25f).coerceAtMost(1f)
                if (krappyX <= 96f || nextProgress >= 1f) {
                    current.copy(
                        fireEscapeStage = FireEscapeStage.DESCENDING_ESCAPE,
                        stageProgress = 0f,
                        outsideRunnerXNorm = EXTERIOR_START_X_NORM,
                        outsideChaserXNorm = -0.07f,
                        sprintBoostTimerSec = nextBoostTimer,
                    )
                } else {
                    current.copy(
                        stageProgress = nextProgress,
                        sprintBoostTimerSec = nextBoostTimer,
                    )
                }
            }

            FireEscapeStage.DESCENDING_ESCAPE -> {
                val nextProgress = (current.stageProgress + dt / 1.15f).coerceAtMost(1f)
                if (nextProgress >= 1f) {
                    current.copy(
                        fireEscapeStage = FireEscapeStage.RUNNING_OUTSIDE_STREET,
                        stageProgress = 0f,
                        outsideRunnerXNorm = EXTERIOR_START_X_NORM,
                        outsideChaserXNorm = 0.0f,
                        sprintBoostTimerSec = nextBoostTimer,
                    )
                } else {
                    current.copy(
                        stageProgress = nextProgress,
                        sprintBoostTimerSec = nextBoostTimer,
                    )
                }
            }

            FireEscapeStage.RUNNING_OUTSIDE_STREET -> {
                val energyBonus = if (krappyEnergy >= 35.0) 0.012f else 0f
                val burstSpeed = if (nextBoostTimer > 0f) 0.055f else 0f
                val runnerSpeed = 0.145f + energyBonus + burstSpeed
                val chaserSpeed = if (current.isSwatPursuit) 0.140f else 0.132f

                val nextRunnerX = (current.outsideRunnerXNorm + runnerSpeed * dt)
                    .coerceAtMost(EXTERIOR_DOOR_ENTRY_X_NORM)
                val nextChaserX = (current.outsideChaserXNorm + chaserSpeed * dt)
                    .coerceAtMost(EXTERIOR_DOOR_ENTRY_X_NORM - 0.03f)

                when {
                    nextRunnerX >= EXTERIOR_DOOR_ENTRY_X_NORM -> {
                        current.copy(
                            fireEscapeStage = FireEscapeStage.RETURNING_INSIDE_DOOR,
                            stageProgress = 0f,
                            outsideRunnerXNorm = EXTERIOR_DOOR_ENTRY_X_NORM,
                            outsideChaserXNorm = nextChaserX,
                            sprintBoostTimerSec = nextBoostTimer,
                        )
                    }
                    nextChaserX >= nextRunnerX - 0.022f && nextRunnerX < EXTERIOR_DOOR_ENTRY_X_NORM - 0.05f -> {
                        current.copy(
                            fireEscapeStage = FireEscapeStage.CAUGHT_OUTSIDE,
                            stageProgress = 0f,
                            outsideRunnerXNorm = nextRunnerX,
                            outsideChaserXNorm = nextChaserX,
                            sprintBoostTimerSec = 0f,
                        )
                    }
                    else -> {
                        current.copy(
                            stageProgress = ((nextRunnerX - EXTERIOR_START_X_NORM) /
                                (EXTERIOR_DOOR_ENTRY_X_NORM - EXTERIOR_START_X_NORM)).coerceIn(0f, 1f),
                            outsideRunnerXNorm = nextRunnerX,
                            outsideChaserXNorm = nextChaserX,
                            sprintBoostTimerSec = nextBoostTimer,
                        )
                    }
                }
            }

            FireEscapeStage.RETURNING_INSIDE_DOOR -> {
                val nextProgress = (current.stageProgress + dt / 1.05f).coerceAtMost(1f)
                current.copy(
                    stageProgress = nextProgress,
                    sprintBoostTimerSec = nextBoostTimer,
                )
            }

            FireEscapeStage.CAUGHT_OUTSIDE -> current.copy(sprintBoostTimerSec = 0f)
        }
    }
}
