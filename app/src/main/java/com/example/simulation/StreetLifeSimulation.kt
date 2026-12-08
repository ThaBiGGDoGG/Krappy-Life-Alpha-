package com.example.simulation

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

enum class StreetTeamJersey {
    NONE,
    LAKERS,
    DODGERS,
}

enum class StreetNpcReaction {
    STROLL,
    PHONE_CHECK,
    BUY_FOOD,
    WATCH_FIRE,
    RUBBERNECK_CRASH,
    TAKE_COVER,
    CELEBRATE_LAKERS,
}

data class ProceduralStreetNpc(
    val id: Int,
    val baseXNorm: Float,
    val speedNorm: Float,
    val dir: Float,
    val onFarSidewalk: Boolean,
    val teamJersey: StreetTeamJersey,
    val shirtColor: Color,
    val pantsColor: Color,
    val skinColor: Color,
    val hatColor: Color?,
    val hasBackpack: Boolean,
    val phaseOffset: Float,
    val lovesFoodTruck: Boolean,
)

data class ResolvedStreetNpc(
    val def: ProceduralStreetNpc,
    val x: Float,
    val groundY: Float,
    val reaction: StreetNpcReaction,
    val crouchScale: Float,
    val armWave: Boolean,
    val holdingPhone: Boolean,
    val walking: Boolean,
)

data class OutsideStreetEventSnapshot(
    val cycleSec: Float,
    // Building fire & LAFD Fire Engine
    val fireActive: Boolean,
    val fireIntensity: Float,
    val fireTruckPresent: Boolean,
    val fireTruckXNorm: Float,
    val waterStreamActive: Boolean,
    // GTA Stolen Car -> Wreck -> Traffic Jam -> Tow Truck -> Ambulance
    val gtaSpeederActive: Boolean,
    val gtaSpeederXNorm: Float,
    val wreckPresent: Boolean,
    val wreckXNorm: Float,
    val trafficJamActive: Boolean,
    val jamCarOffsetsNorm: List<Float>,
    val towTruckActive: Boolean,
    val towTruckXNorm: Float,
    val towHooked: Boolean,
    val ambulanceActive: Boolean,
    val ambulanceXNorm: Float,
    val stretcherDeployed: Boolean,
    // Lowrider & Drive-by shooting
    val driveByLowriderActive: Boolean,
    val driveByXNorm: Float,
    val driveByBouncePx: Float,
    val shootingActive: Boolean,
    // Police cuffing active cue
    val cuffingActive: Boolean,
    // Synced Lakers Win Fan Convoy
    val lakersParadeActive: Boolean,
    val lakersConvoyXNorm: Float,
    val lakersFansCheering: Boolean,
)

object StreetLifeSimulation {

    val PROCEDURAL_NPCS: List<ProceduralStreetNpc> by lazy {
        val rng = Random(240606)
        val skins = listOf(
            Color(0xFF8D5B3C),
            Color(0xFFC6986F),
            Color(0xFFDAB08E),
            Color(0xFF5D3A24),
            Color(0xFFE5C29F),
        )
        val pants = listOf(
            Color(0xFF1E293B),
            Color(0xFF263238),
            Color(0xFF334155),
            Color(0xFF1F242D),
            Color(0xFF4B5563),
        )
        val streetShirts = listOf(
            Color(0xFFE53935),
            Color(0xFF2E7D32),
            Color(0xFFFB8C00),
            Color(0xFF4527A0),
            Color(0xFF00838F),
            Color(0xFF37474F),
        )

        List(14) { idx ->
            // Guarantee generous mix of LA Lakers (#552583/#FDB927) & LA Dodgers (#005A9C/#FFFFFF) team colors!
            val team = when {
                idx % 4 == 0 -> StreetTeamJersey.LAKERS
                idx % 4 == 1 -> StreetTeamJersey.DODGERS
                rng.nextFloat() < 0.25f -> StreetTeamJersey.LAKERS
                rng.nextFloat() < 0.25f -> StreetTeamJersey.DODGERS
                else -> StreetTeamJersey.NONE
            }
            val shirt = when (team) {
                StreetTeamJersey.LAKERS -> if (idx % 2 == 0) Color(0xFF552583) else Color(0xFFFDB927)
                StreetTeamJersey.DODGERS -> if (idx % 2 == 0) Color(0xFF005A9C) else Color(0xFFF1F5F9)
                StreetTeamJersey.NONE -> streetShirts[idx % streetShirts.size]
            }
            val hat = when (team) {
                StreetTeamJersey.LAKERS -> Color(0xFF552583)
                StreetTeamJersey.DODGERS -> Color(0xFF005A9C)
                StreetTeamJersey.NONE -> if (rng.nextBoolean()) Color(0xFF111827) else null
            }

            ProceduralStreetNpc(
                id = idx,
                baseXNorm = (0.06f + idx * 0.068f) % 0.94f,
                speedNorm = 0.015f + rng.nextFloat() * 0.020f,
                dir = if (idx % 2 == 0) 1f else -1f,
                onFarSidewalk = idx % 3 == 0,
                teamJersey = team,
                shirtColor = shirt,
                pantsColor = pants[idx % pants.size],
                skinColor = skins[idx % skins.size],
                hatColor = hat,
                hasBackpack = rng.nextFloat() < 0.35f,
                phaseOffset = rng.nextFloat() * 6.28f,
                lovesFoodTruck = idx == 2 || idx == 7 || idx == 11,
            )
        }
    }

    fun computeOutsideStreetSnapshot(
        timeSec: Float,
        lakersWinActive: Boolean,
    ): OutsideStreetEventSnapshot {
        val c = timeSec % 60f

        // 1. Storefront Building Fire & LAFD Fire Engine (2s .. 17s)
        val fireActive = c in 2.0f..16.5f
        val fireTruckPresent = c in 4.2f..17.2f
        val waterStreamActive = c in 6.5f..15.5f
        val fireTruckXNorm = when {
            c < 6.5f -> -0.08f + ((c - 4.2f) / 2.3f).coerceIn(0f, 1f) * 0.50f
            c <= 15.5f -> 0.42f
            else -> 0.42f + ((c - 15.5f) / 1.7f).coerceIn(0f, 1f) * 0.68f
        }
        val fireIntensity = when {
            !fireActive -> 0f
            c < 6.5f -> ((c - 2.0f) / 2.0f).coerceIn(0.2f, 1f)
            c < 15.5f -> (1f - ((c - 6.5f) / 9.5f) * 0.85f).coerceIn(0.15f, 1f)
            else -> 0.1f
        }

        // 2. GTA Theft Speeder (17s..20.2s) -> Wreck (20.2s..32.5s) -> Traffic Jam -> Tow Truck (23.5s..33s) -> Ambulance (21.5s..35s)
        val gtaSpeederActive = c in 17.0f..20.2f
        val gtaSpeederXNorm = 1.05f - ((c - 17.0f) / 3.2f).coerceIn(0f, 1f) * 0.60f

        val wreckPresent = c in 20.2f..32.5f
        val towTruckActive = c in 23.5f..33.0f
        val towHooked = c in 27.5f..32.5f
        val towTruckXNorm = when {
            c < 26.5f -> -0.08f + ((c - 23.5f) / 3.0f).coerceIn(0f, 1f) * 0.43f
            c < 28.0f -> 0.35f
            else -> 0.35f + ((c - 28.0f) / 4.5f).coerceIn(0f, 1f) * 0.78f
        }
        val wreckXNorm = if (towHooked) (towTruckXNorm + 0.085f) else 0.45f

        val trafficJamActive = c in 20.8f..32.5f
        val jamCarOffsetsNorm = if (trafficJamActive) {
            listOf(0.57f, 0.69f, 0.81f)
        } else {
            emptyList()
        }

        val ambulanceActive = c in 21.5f..35.0f
        val stretcherDeployed = c in 24.5f..32.0f
        val ambulanceXNorm = when {
            c < 24.0f -> 1.08f - ((c - 21.5f) / 2.5f).coerceIn(0f, 1f) * 0.46f
            c <= 32.5f -> 0.62f
            else -> 0.62f - ((c - 32.5f) / 2.5f).coerceIn(0f, 1f) * 0.72f
        }

        // 3. Lowrider Drive-By Shooting (37.0s .. 47.5s)
        val driveByLowriderActive = c in 37.0f..47.5f
        val driveByXNorm = when {
            c < 40.5f -> -0.08f + ((c - 37.0f) / 3.5f).coerceIn(0f, 1f) * 0.56f
            c <= 43.8f -> 0.48f + (c - 40.5f) * 0.015f
            else -> 0.53f + ((c - 43.8f) / 3.7f).coerceIn(0f, 1f) * 0.58f
        }
        val driveByBouncePx = abs(sin(timeSec * 6.5f)) * 3.0f
        val shootingActive = c in 40.8f..43.6f

        // 4. LAPD Arrest Cuffing highlight
        val cuffingActive = c in 46.5f..59.0f || (c % 20f) < 6f

        // 5. Synced Lakers Win Fan Convoy (every 16 seconds when Lakers won!)
        val paradeClock = timeSec % 16f
        val lakersParadeActive = lakersWinActive && paradeClock < 7.5f
        val lakersConvoyXNorm = -0.10f + (paradeClock / 7.5f).coerceIn(0f, 1f) * 1.25f

        return OutsideStreetEventSnapshot(
            cycleSec = c,
            fireActive = fireActive,
            fireIntensity = fireIntensity,
            fireTruckPresent = fireTruckPresent,
            fireTruckXNorm = fireTruckXNorm,
            waterStreamActive = waterStreamActive,
            gtaSpeederActive = gtaSpeederActive,
            gtaSpeederXNorm = gtaSpeederXNorm,
            wreckPresent = wreckPresent,
            wreckXNorm = wreckXNorm,
            trafficJamActive = trafficJamActive,
            jamCarOffsetsNorm = jamCarOffsetsNorm,
            towTruckActive = towTruckActive,
            towTruckXNorm = towTruckXNorm,
            towHooked = towHooked,
            ambulanceActive = ambulanceActive,
            ambulanceXNorm = ambulanceXNorm,
            stretcherDeployed = stretcherDeployed,
            driveByLowriderActive = driveByLowriderActive,
            driveByXNorm = driveByXNorm,
            driveByBouncePx = driveByBouncePx,
            shootingActive = shootingActive,
            cuffingActive = cuffingActive,
            lakersParadeActive = lakersParadeActive,
            lakersConvoyXNorm = lakersConvoyXNorm,
            lakersFansCheering = lakersParadeActive,
        )
    }

    fun resolveProceduralNpcs(
        timeSec: Float,
        worldW: Float,
        farSidewalkY: Float,
        nearSidewalkY: Float,
        events: OutsideStreetEventSnapshot,
    ): List<ResolvedStreetNpc> {
        val foodTruckXNorm = 0.79f
        return PROCEDURAL_NPCS.map { npc ->
            val rawTravel = (npc.baseXNorm + npc.dir * npc.speedNorm * timeSec) % 1.0f
            var xNorm = if (rawTravel < 0f) rawTravel + 1.0f else rawTravel

            val baseGroundY = if (npc.onFarSidewalk) farSidewalkY else nearSidewalkY
            var reaction = StreetNpcReaction.STROLL
            var crouchScale = 1.0f
            var armWave = false
            var holdingPhone = false
            var walking = true

            // Priority Event Reactions!
            when {
                events.shootingActive && abs(xNorm - events.driveByXNorm) < 0.28f -> {
                    reaction = StreetNpcReaction.TAKE_COVER
                    crouchScale = 0.65f
                    walking = true
                    // Run away from gunfire
                    val fleeDir = if (xNorm < events.driveByXNorm) -1f else 1f
                    xNorm = (xNorm + fleeDir * 0.03f).coerceIn(0.02f, 0.98f)
                }
                events.lakersFansCheering && npc.teamJersey == StreetTeamJersey.LAKERS -> {
                    reaction = StreetNpcReaction.CELEBRATE_LAKERS
                    armWave = true
                    walking = false
                }
                events.fireActive && abs(xNorm - 0.42f) < 0.24f -> {
                    reaction = StreetNpcReaction.WATCH_FIRE
                    walking = false
                    if (npc.id % 2 == 0) holdingPhone = true else armWave = true
                }
                (events.wreckPresent || events.trafficJamActive) && abs(xNorm - events.wreckXNorm) < 0.20f -> {
                    reaction = StreetNpcReaction.RUBBERNECK_CRASH
                    walking = false
                    holdingPhone = true
                }
                npc.lovesFoodTruck && abs(xNorm - foodTruckXNorm) < 0.09f -> {
                    reaction = StreetNpcReaction.BUY_FOOD
                    walking = false
                    xNorm = foodTruckXNorm + ((npc.id % 3) - 1) * 0.025f
                }
                (timeSec + npc.phaseOffset).toInt() % 11 == 0 -> {
                    reaction = StreetNpcReaction.PHONE_CHECK
                    holdingPhone = true
                    walking = false
                }
            }

            ResolvedStreetNpc(
                def = npc,
                x = worldW * xNorm,
                groundY = baseGroundY,
                reaction = reaction,
                crouchScale = crouchScale,
                armWave = armWave,
                holdingPhone = holdingPhone,
                walking = walking,
            )
        }
    }
}
