package com.example.simulation

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

enum class BrickFlightState {
    FLYING_IN,
    ON_FLOOR,
    HELD_BY_KRAPPY,
    HELD_BY_PLAYER,
    TOSSING_OUT,
}

data class ApartmentBrick(
    val id: Long,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var rotDeg: Float = 0f,
    var spinVel: Float = 0f,
    var state: BrickFlightState = BrickFlightState.FLYING_IN,
    var floorRestSec: Float = 0f,
    var disposeToTrash: Boolean = false,
)

enum class FoodObjState {
    ON_FLOOR,
    HELD_BY_PLAYER,
    FLYING,
    HELD_BY_KRAPPY,
}

data class ApartmentFoodObject(
    val id: Long,
    val itemId: String,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var rotDeg: Float = 0f,
    var state: FoodObjState = FoodObjState.FLYING,
    var restSec: Float = 0f,
)

enum class NpcActorRole {
    NEIGHBOR,
    POLICE,
    SWAT,
    DASHER,
}

enum class NpcActorActivity {
    ENTERING,
    ROAMING,
    INTERACTING_OBJECT,
    CARRYING_OBJECT,
    EXITING,
}

data class NpcLiveActor(
    val actorKey: String,
    val role: NpcActorRole,
    val displayName: String,
    val primaryHex: String,
    val accentHex: String,
    val skinToneIdx: Int,
    val hatStyle: String,
    val isAluotto: Boolean = false,
    var x: Float,
    var targetX: Float,
    var walkPhase: Float = 0f,
    var facingDir: Float = -1f,
    var activity: NpcActorActivity = NpcActorActivity.ENTERING,
    var activityTimerSec: Float = 2.0f,
    var targetObjectKind: HomeObjectKind? = null,
    var carriedObjectKind: HomeObjectKind? = null,
    var carryDestX: Float = 0f,
    var wantsToExit: Boolean = false,
    var exitProgress: Float = 0f,
    var nudgeCooldownSec: Float = 0f,
    val ragdoll: RagdollPhysics = RagdollPhysics(),
)

data class ApartmentSimTickEvents(
    val clatterBrick: Boolean = false,
    val brickTossedOut: Boolean = false,
    val brickTrashed: Boolean = false,
    val brickHitKrappy: Boolean = false,
    val interactedObject: HomeObjectKind? = null,
    val interactedByNpcName: String? = null,
    val actorMovedObject: HomeObjectKind? = null,
)

object ApartmentLiveSim {

    fun stepBricks(
        bricks: MutableList<ApartmentBrick>,
        ragdoll: RagdollPhysics,
        worldW: Float,
        floorY: Float,
        winCenterX: Float,
        winCenterY: Float,
        trashCenterX: Float?,
        dtSec: Float,
        grabbedBrickId: Long?,
        grabBrickTarget: Offset?,
    ): ApartmentSimTickEvents {
        var clatter = false
        var tossedOut = false
        var trashed = false
        var hitKrappy = false
        val iter = bricks.listIterator()
        while (iter.hasNext()) {
            val b = iter.next()
            when (b.state) {
                BrickFlightState.FLYING_IN -> {
                    b.vy += 32f * dtSec * 30f * dtSec
                    b.vy += 680f * dtSec
                    b.x += b.vx * dtSec
                    b.y += b.vy * dtSec
                    b.rotDeg += b.spinVel * dtSec
                    if (ragdoll.nodes.size == 15) {
                        val head = ragdoll.headCenter()
                        if (abs(b.x - head.x) < 42f && abs(b.y - head.y) < 48f && b.vx.let { abs(it) > 20f }) {
                            ragdoll.triggerHustleHit(b.x, b.y)
                            b.vx = -b.vx * 0.45f
                            hitKrappy = true
                        }
                    }
                    if (b.x < 28f) {
                        b.x = 28f
                        b.vx = abs(b.vx) * 0.5f
                    } else if (b.x > worldW - 96f) {
                        b.x = worldW - 96f
                        b.vx = -abs(b.vx) * 0.5f
                    }
                    if (b.y >= floorY - 8f) {
                        b.y = floorY - 8f
                        if (abs(b.vy) > 95f) {
                            b.vy = -abs(b.vy) * 0.34f
                            b.vx *= 0.65f
                            b.spinVel *= 0.55f
                            clatter = true
                        } else {
                            b.vy = 0f
                            b.vx = 0f
                            b.spinVel = 0f
                            b.rotDeg = 0f
                            b.state = BrickFlightState.ON_FLOOR
                            clatter = true
                        }
                    }
                }
                BrickFlightState.ON_FLOOR -> {
                    b.floorRestSec += dtSec
                    // Gently get kicked if Krappy walks over it briskly
                    if (ragdoll.nodes.size == 15 && ragdoll.currentSpeed() > 5.5f) {
                        val lFoot = ragdoll.nodes[RagdollPhysics.L_FOOT]
                        val rFoot = ragdoll.nodes[RagdollPhysics.R_FOOT]
                        val footNear = abs(lFoot.x - b.x) < 28f || abs(rFoot.x - b.x) < 28f
                        if (footNear && b.floorRestSec > 0.6f) {
                            val dir = if (b.x >= ragdoll.pelvisCenter().x) 1f else -1f
                            b.vx = dir * 130f
                            b.vy = -110f
                            b.spinVel = dir * 240f
                            b.state = BrickFlightState.FLYING_IN
                        }
                    }
                }
                BrickFlightState.HELD_BY_PLAYER -> {
                    if (grabbedBrickId == b.id && grabBrickTarget != null) {
                        b.x += (grabBrickTarget.x - b.x) * 0.65f
                        b.y += (grabBrickTarget.y - b.y) * 0.65f
                        b.rotDeg *= 0.85f
                    } else {
                        b.state = BrickFlightState.FLYING_IN
                    }
                }
                BrickFlightState.HELD_BY_KRAPPY -> {
                    if (ragdoll.nodes.size == 15) {
                        val rHand = ragdoll.nodes[RagdollPhysics.R_HAND]
                        b.x = rHand.x
                        b.y = rHand.y - 4f
                        b.rotDeg = 0f
                    }
                }
                BrickFlightState.TOSSING_OUT -> {
                    b.vy += 580f * dtSec
                    b.x += b.vx * dtSec
                    b.y += b.vy * dtSec
                    b.rotDeg += b.spinVel * dtSec
                    if (b.disposeToTrash && trashCenterX != null) {
                        if (b.y >= floorY - 58f && abs(b.x - trashCenterX) < 38f) {
                            trashed = true
                            iter.remove()
                        } else if (b.y >= floorY + 20f) {
                            trashed = true
                            iter.remove()
                        }
                    } else if (b.y < 10f || b.x < -30f || b.x > worldW + 30f ||
                        (abs(b.x - winCenterX) < 85f && b.y <= winCenterY + 35f && b.vy < 0f && b.floorRestSec > 0.22f)
                    ) {
                        tossedOut = true
                        iter.remove()
                    } else if (b.y > floorY + 40f) {
                        tossedOut = true
                        iter.remove()
                    }
                    b.floorRestSec += dtSec
                }
            }
        }
        return ApartmentSimTickEvents(
            clatterBrick = clatter,
            brickTossedOut = tossedOut,
            brickTrashed = trashed,
            brickHitKrappy = hitKrappy,
        )
    }

    fun stepNpcActor(
        actor: NpcLiveActor,
        ragdoll: RagdollPhysics,
        worldW: Float,
        floorY: Float,
        doorX: Float,
        ownedFurnitureIds: Set<String>,
        dtSec: Float,
        random: Random = Random.Default,
        boundsH: Float = floorY / 0.85f,
        isPoliceSearchSweep: Boolean = false,
        isFireEscapeChase: Boolean = false,
    ): Pair<HomeObjectKind?, HomeObjectKind?> {
        var interacted: HomeObjectKind? = null
        var movedObj: HomeObjectKind? = null
        if (actor.nudgeCooldownSec > 0f) {
            actor.nudgeCooldownSec = max(0f, actor.nudgeCooldownSec - dtSec)
        }
        val minRoomX = 76f
        val maxRoomX = (doorX - 18f).coerceAtLeast(minRoomX + 60f)

        when (actor.activity) {
            NpcActorActivity.ENTERING -> {
                val dest = actor.targetX.coerceIn(minRoomX, maxRoomX)
                val diff = dest - actor.x
                if (abs(diff) < 10f) {
                    actor.activity = NpcActorActivity.ROAMING
                    actor.activityTimerSec = if (isFireEscapeChase) 0.2f else if (isPoliceSearchSweep) 0.55f else 1.6f + random.nextFloat() * 1.4f
                } else {
                    val enterSpeed = if (isFireEscapeChase) 180f else if (isPoliceSearchSweep) 152f else 118f
                    val step = diff.coerceIn(-enterSpeed * dtSec, enterSpeed * dtSec)
                    actor.x += step
                    actor.facingDir = if (step >= 0f) 1f else -1f
                    actor.walkPhase += dtSec * 8.5f
                }
            }
            NpcActorActivity.ROAMING -> {
                actor.activityTimerSec -= dtSec
                val dest = actor.targetX.coerceIn(minRoomX, maxRoomX)
                val diff = dest - actor.x
                if (abs(diff) > 10f) {
                    val speed = when {
                        isFireEscapeChase && actor.role == NpcActorRole.SWAT -> 185f
                        isFireEscapeChase && actor.role == NpcActorRole.POLICE -> 168f
                        isPoliceSearchSweep && actor.role == NpcActorRole.SWAT -> 146f
                        isPoliceSearchSweep && actor.role == NpcActorRole.POLICE -> 132f
                        actor.role == NpcActorRole.SWAT || actor.role == NpcActorRole.POLICE -> 108f
                        else -> 96f
                    }
                    val step = diff.coerceIn(-speed * dtSec, speed * dtSec)
                    actor.x += step
                    actor.facingDir = if (step >= 0f) 1f else -1f
                    actor.walkPhase += dtSec * 8.0f
                } else if (isPoliceSearchSweep && (actor.role == NpcActorRole.POLICE || actor.role == NpcActorRole.SWAT)) {
                    if (actor.wantsToExit) {
                        actor.activity = NpcActorActivity.EXITING
                        actor.targetX = doorX + 34f
                    } else if (actor.activityTimerSec <= 0f) {
                        val waypoints = listOf(
                            worldW * 0.72f,
                            worldW * 0.52f,
                            worldW * 0.30f,
                            worldW * 0.16f,
                            worldW * 0.44f,
                            worldW * 0.65f,
                        )
                        val curIdx = waypoints.indices.minByOrNull { abs(waypoints[it] - actor.x) } ?: 0
                        val nextIdx = (curIdx + 1) % waypoints.size
                        actor.targetX = waypoints[nextIdx].coerceIn(minRoomX, maxRoomX)
                        actor.activityTimerSec = 1.1f + random.nextFloat() * 0.9f
                    } else {
                        actor.facingDir = if (((actor.activityTimerSec * 2.2f).toInt() % 2) == 0) -1f else 1f
                    }
                } else if (actor.activityTimerSec <= 0f) {
                    if (actor.wantsToExit) {
                        actor.activity = NpcActorActivity.EXITING
                        actor.targetX = doorX + 34f
                    } else {
                        // Pick an apartment object to inspect/use or carry/rearrange!
                        val candidateObjs = ragdoll.homeObjects.values.filter {
                            !it.kind.wallMounted &&
                                it.kind != ragdoll.grabbedObjectKind &&
                                it.kind != ragdoll.krappyCarriedObject
                        }
                        val canMoveStuff = actor.role == NpcActorRole.NEIGHBOR ||
                            actor.role == NpcActorRole.POLICE ||
                            actor.role == NpcActorRole.SWAT
                        val movable = candidateObjs.filter {
                            !it.isLocked &&
                                it.kind in listOf(
                                HomeObjectKind.CHAIR,
                                HomeObjectKind.BOOMBOX,
                                HomeObjectKind.CRATE_LAMP,
                                HomeObjectKind.POTTED_PLANT,
                                HomeObjectKind.TRASH_CAN,
                                HomeObjectKind.BOX_FAN,
                                HomeObjectKind.LAVA_LAMP,
                                HomeObjectKind.TURNTABLE,
                            )
                        }
                        val pickCarry = canMoveStuff && movable.isNotEmpty() && random.nextFloat() < 0.38f
                        if (pickCarry) {
                            val chosen = movable[random.nextInt(movable.size)]
                            actor.targetObjectKind = chosen.kind
                            actor.targetX = chosen.centerX.coerceIn(minRoomX, maxRoomX)
                            actor.carryDestX = (minRoomX + random.nextFloat() * (maxRoomX - minRoomX))
                                .coerceIn(chosen.kind.halfW + 32f, (maxRoomX - chosen.kind.halfW - 24f).coerceAtLeast(chosen.kind.halfW + 32f))
                            actor.activity = NpcActorActivity.CARRYING_OBJECT
                            actor.activityTimerSec = 5.5f
                        } else if (candidateObjs.isNotEmpty() && random.nextFloat() < 0.72f) {
                            val chosen = candidateObjs[random.nextInt(candidateObjs.size)]
                            actor.targetObjectKind = chosen.kind
                            actor.targetX = chosen.centerX.coerceIn(minRoomX, maxRoomX)
                            actor.activity = NpcActorActivity.INTERACTING_OBJECT
                            actor.activityTimerSec = 3.2f + random.nextFloat() * 2.4f
                        } else {
                            // Roam to window / lounge / kitchen
                            actor.targetX = (minRoomX + random.nextFloat() * (maxRoomX - minRoomX))
                                .coerceIn(minRoomX, maxRoomX)
                            actor.activityTimerSec = 3.0f + random.nextFloat() * 2.5f
                        }
                    }
                }
            }
            NpcActorActivity.INTERACTING_OBJECT -> {
                val targetKind = actor.targetObjectKind
                val obj = targetKind?.let { ragdoll.homeObjects[it] }
                if (obj == null) {
                    actor.activity = NpcActorActivity.ROAMING
                    actor.activityTimerSec = 1.5f
                } else {
                    val diff = obj.centerX - actor.x
                    if (abs(diff) > 36f) {
                        val step = diff.coerceIn(-102f * dtSec, 102f * dtSec)
                        actor.x += step
                        actor.facingDir = if (step >= 0f) 1f else -1f
                        actor.walkPhase += dtSec * 8.2f
                    } else {
                        actor.activityTimerSec -= dtSec
                        if (actor.nudgeCooldownSec <= 0f) {
                            actor.nudgeCooldownSec = 3.8f
                            obj.tiltVel += actor.facingDir * 0.05f
                            obj.bounceY = 4f
                            interacted = obj.kind
                        }
                        if (actor.activityTimerSec <= 0f || actor.wantsToExit) {
                            actor.targetObjectKind = null
                            actor.activity = if (actor.wantsToExit) NpcActorActivity.EXITING else NpcActorActivity.ROAMING
                            actor.targetX = if (actor.wantsToExit) doorX + 34f else (minRoomX + random.nextFloat() * (maxRoomX - minRoomX))
                            actor.activityTimerSec = 2.0f
                        }
                    }
                }
            }
            NpcActorActivity.CARRYING_OBJECT -> {
                val carryKind = actor.carriedObjectKind
                val targetKind = actor.targetObjectKind
                if (carryKind == null && targetKind != null) {
                    val obj = ragdoll.homeObjects[targetKind]
                    if (obj == null || obj.isLocked || ragdoll.grabbedObjectKind == targetKind || ragdoll.krappyCarriedObject == targetKind) {
                        actor.targetObjectKind = null
                        actor.activity = NpcActorActivity.ROAMING
                    } else {
                        val diff = obj.centerX - actor.x
                        if (abs(diff) > 30f) {
                            val step = diff.coerceIn(-108f * dtSec, 108f * dtSec)
                            actor.x += step
                            actor.facingDir = if (step >= 0f) 1f else -1f
                            actor.walkPhase += dtSec * 8.6f
                        } else {
                            actor.carriedObjectKind = targetKind
                            actor.targetObjectKind = null
                            interacted = targetKind
                        }
                    }
                } else if (carryKind != null) {
                    val obj = ragdoll.homeObjects[carryKind]
                    if (obj == null || obj.isLocked || ragdoll.grabbedObjectKind == carryKind || actor.wantsToExit) {
                        actor.carriedObjectKind = null
                        actor.activity = if (actor.wantsToExit) NpcActorActivity.EXITING else NpcActorActivity.ROAMING
                        actor.targetX = doorX + 34f
                    } else {
                        val dest = actor.carryDestX.coerceIn(
                            carryKind.halfW + 30f,
                            (maxRoomX - carryKind.halfW - 14f).coerceAtLeast(carryKind.halfW + 30f),
                        )
                        val diff = dest - actor.x
                        if (abs(diff) > 14f) {
                            val step = diff.coerceIn(-92f * dtSec, 92f * dtSec)
                            actor.x += step
                            actor.facingDir = if (step >= 0f) 1f else -1f
                            actor.walkPhase += dtSec * 7.6f
                            obj.centerX = (actor.x + actor.facingDir * 14f)
                                .coerceIn(carryKind.halfW + 16f, (worldW - carryKind.halfW - 16f))
                            obj.topY = (floorY - carryKind.height - 28f).coerceAtLeast(24f)
                            obj.velX = 0f
                            obj.velY = 0f
                        } else {
                            obj.topY = floorY - carryKind.height - 10f
                            obj.velY = 3.0f
                            obj.velX = 0f
                            movedObj = carryKind
                            actor.carriedObjectKind = null
                            actor.activity = NpcActorActivity.ROAMING
                            actor.activityTimerSec = 2.4f
                            actor.targetX = (minRoomX + random.nextFloat() * (maxRoomX - minRoomX))
                                .coerceIn(minRoomX, maxRoomX)
                        }
                    }
                } else {
                    actor.activity = NpcActorActivity.ROAMING
                }
            }
            NpcActorActivity.EXITING -> {
                actor.carriedObjectKind = null
                val dest = doorX + 36f
                val diff = dest - actor.x
                if (abs(diff) < 10f) {
                    actor.exitProgress = (actor.exitProgress + dtSec * 1.4f).coerceAtMost(1f)
                } else {
                    val step = diff.coerceIn(-128f * dtSec, 128f * dtSec)
                    actor.x += step
                    actor.facingDir = if (step >= 0f) 1f else -1f
                    actor.walkPhase += dtSec * 9.0f
                }
            }
        }

        val isMoving = when (actor.activity) {
            NpcActorActivity.ENTERING,
            NpcActorActivity.EXITING -> true
            NpcActorActivity.ROAMING -> abs(actor.targetX - actor.x) > 10f
            NpcActorActivity.INTERACTING_OBJECT -> {
                val obj = actor.targetObjectKind?.let { ragdoll.homeObjects[it] }
                obj != null && abs(obj.centerX - actor.x) > 36f
            }
            NpcActorActivity.CARRYING_OBJECT -> true
        }
        actor.ragdoll.stepAsNpcRagdoll(
            boundsW = worldW,
            boundsH = boundsH,
            floorY = floorY,
            targetX = actor.x,
            facingDir = actor.facingDir,
            isMoving = isMoving,
            walkPhase = actor.walkPhase,
            isCarrying = actor.carriedObjectKind != null,
            isWaving = actor.role == NpcActorRole.NEIGHBOR && actor.activity == NpcActorActivity.ROAMING && !isMoving,
            isSwatRam = actor.role == NpcActorRole.SWAT,
            isHoldingBag = actor.role == NpcActorRole.DASHER,
            dtSec = dtSec,
        )
        return interacted to movedObj
    }

    fun stepFoodObjects(
        foods: MutableList<ApartmentFoodObject>,
        ragdoll: RagdollPhysics,
        worldW: Float,
        floorY: Float,
        dtSec: Float,
        grabbedFoodId: Long?,
        grabFoodTarget: Offset?,
    ): String? {
        var eatenItemId: String? = null
        val iter = foods.listIterator()
        while (iter.hasNext()) {
            val f = iter.next()
            when (f.state) {
                FoodObjState.FLYING -> {
                    f.vy += 640f * dtSec
                    f.x += f.vx * dtSec
                    f.y += f.vy * dtSec
                    f.rotDeg += (f.vx * 0.45f) * dtSec
                    if (f.x < 24f) {
                        f.x = 24f
                        f.vx = abs(f.vx) * 0.5f
                    } else if (f.x > worldW - 24f) {
                        f.x = worldW - 24f
                        f.vx = -abs(f.vx) * 0.5f
                    }
                    if (f.y >= floorY - 12f) {
                        f.y = floorY - 12f
                        if (abs(f.vy) > 95f) {
                            f.vy = -abs(f.vy) * 0.30f
                            f.vx *= 0.62f
                        } else {
                            f.vy = 0f
                            f.vx = 0f
                            f.rotDeg = 0f
                            f.state = FoodObjState.ON_FLOOR
                        }
                    }
                }
                FoodObjState.ON_FLOOR -> {
                    f.restSec += dtSec
                }
                FoodObjState.HELD_BY_PLAYER -> {
                    if (grabbedFoodId == f.id && grabFoodTarget != null) {
                        f.x += (grabFoodTarget.x - f.x) * 0.68f
                        f.y += (grabFoodTarget.y - f.y) * 0.68f
                        f.rotDeg *= 0.85f
                    } else {
                        f.state = FoodObjState.FLYING
                    }
                }
                FoodObjState.HELD_BY_KRAPPY -> {
                    if (ragdoll.nodes.size == 15) {
                        val head = ragdoll.headCenter()
                        val rHand = ragdoll.nodes[RagdollPhysics.R_HAND]
                        f.x = (rHand.x + head.x) * 0.5f
                        f.y = (rHand.y + head.y) * 0.5f
                        f.restSec += dtSec
                        if (f.restSec > 0.65f) {
                            eatenItemId = f.itemId
                            iter.remove()
                        }
                    }
                }
            }
            if (eatenItemId == null && f.state == FoodObjState.HELD_BY_PLAYER && ragdoll.nodes.size == 15) {
                val head = ragdoll.headCenter()
                if (hypot(f.x - head.x, f.y - head.y) < 42f) {
                    eatenItemId = f.itemId
                    iter.remove()
                }
            }
        }
        return eatenItemId
    }
}
