package com.example.simulation

import com.example.model.WeatherType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class StreetArtStyle(
    val label: String,
    val baseCred: Long,
) {
    WILDSTYLE_TAG("WILDSTYLE", 28L),
    THROW_UP_BUBBLE("THROW-UP", 34L),
    STENCIL_PORTRAIT("STENCIL", 38L),
    NEON_MURAL("NEON PIECE", 46L),
    CROWN_PIECE("CROWN KING", 55L),
}

enum class WallZoneRisk(
    val label: String,
    val shortBadge: String,
    val riskMultiplier: Float,
    val heatGainPerStroke: Float,
    val credMultiplier: Float,
    val isBusyArea: Boolean,
) {
    LOW_ALLEY_CORNER(
        label = "BACK WALL • LOW RISK",
        shortBadge = "LOW RISK",
        riskMultiplier = 0.50f,
        heatGainPerStroke = 3.2f,
        credMultiplier = 1.0f,
        isBusyArea = false,
    ),
    MEDIUM_BRICK_PIER(
        label = "BRICK PIER • MED RISK",
        shortBadge = "MED RISK",
        riskMultiplier = 1.05f,
        heatGainPerStroke = 6.2f,
        credMultiplier = 1.25f,
        isBusyArea = false,
    ),
    HIGH_BUSY_WINDOW(
        label = "6TH ST WINDOW • HIGH RISK",
        shortBadge = "BUSY WINDOW",
        riskMultiplier = 1.85f,
        heatGainPerStroke = 11.5f,
        credMultiplier = 1.65f,
        isBusyArea = true,
    ),
    HIGH_BUSY_DOOR(
        label = "ENTRY DOORWAY • EXTREME RISK",
        shortBadge = "BUSY DOOR",
        riskMultiplier = 2.25f,
        heatGainPerStroke = 14.0f,
        credMultiplier = 1.90f,
        isBusyArea = true,
    ),
}

enum class ProceduralStrokeKind {
    LINE,
    RING,
    SPLAT,
    DRIP,
    DIAMOND,
    CROWN_SPIKE,
}

data class ProceduralStrokeElement(
    val kind: ProceduralStrokeKind,
    val x1Norm: Float,
    val y1Norm: Float,
    val x2Norm: Float,
    val y2Norm: Float,
    val radiusNorm: Float,
    val strokeWidth: Float,
    val colorSlot: Int, // 0 = primary, 1 = secondary, 2 = accent
    val revealThreshold: Float, // 0f..0.95f
)

enum class RivalGang(
    val gangName: String,
    val tagSignature: String,
    val primaryHex: String,
    val secondaryHex: String,
) {
    SIXTH_ST_VIPERS(
        gangName = "6TH ST VIPERS",
        tagSignature = "X-VIPER",
        primaryHex = "#FF1744",
        secondaryHex = "#FF9100",
    ),
    ALLEY_PHANTOMS(
        gangName = "ALLEY PHANTOMS",
        tagSignature = "PHNTMS",
        primaryHex = "#D500F9",
        secondaryHex = "#00E5FF",
    ),
    SKID_ROW_KINGS(
        gangName = "SKID ROW KINGS",
        tagSignature = "SRK-13",
        primaryHex = "#FFEA00",
        secondaryHex = "#FF3D00",
    ),
    METRO_DRIFTERS(
        gangName = "METRO DRIFTERS",
        tagSignature = "DRIFT",
        primaryHex = "#00E676",
        secondaryHex = "#2979FF",
    ),
}

data class ProceduralStreetArtPiece(
    val id: String,
    val spotKey: String,
    val title: String,
    val seed: Long,
    val style: StreetArtStyle,
    val xFrac: Float,
    val yFrac: Float,
    val widthPx: Float,
    val heightPx: Float,
    val riskZone: WallZoneRisk,
    val primaryHex: String,
    val secondaryHex: String,
    val accentHex: String,
    val completionProgress: Float = 0f,
    val isTagged: Boolean = false,
    val paintFreshness: Float = 1f,
    val rivalGang: RivalGang? = null,
    val taggedAtMs: Long = 0L,
    val streetCredReward: Long,
    val elements: List<ProceduralStrokeElement>,
) {
    val isFading: Boolean
        get() = isTagged && paintFreshness < 0.72f

    val isInteractiveForSpray: Boolean
        get() = !isTagged || paintFreshness < 0.92f

    val effectiveReclaimCred: Long
        get() = if (rivalGang != null) {
            (streetCredReward * 1.35f).toLong().coerceAtLeast(streetCredReward + 10L)
        } else {
            streetCredReward
        }
}

data class WallTagStrokeOutcome(
    val updatedPieces: List<ProceduralStreetArtPiece>,
    val targetPiece: ProceduralStreetArtPiece,
    val updatedVandalismRisk: Float,
    val completedNow: Boolean,
    val credEarned: Long,
    val triggeredPoliceEncounter: Boolean,
    val encounterProbability: Float,
    val refreshedUpkeep: Boolean = false,
    val reclaimedFromRival: RivalGang? = null,
)

data class WallDecayTickOutcome(
    val updatedPieces: List<ProceduralStreetArtPiece>,
    val credPenalty: Long = 0L,
    val fadedSpotTitle: String? = null,
    val rivalTakeoverSpotTitle: String? = null,
    val rivalGang: RivalGang? = null,
    val changed: Boolean = false,
)

object StreetArtEngine {

    private data class WallCanvasSlot(
        val spotKey: String,
        val xFrac: Float,
        val yFrac: Float,
        val widthPx: Float,
        val heightPx: Float,
        val riskZone: WallZoneRisk,
    )

    // Positioned cleanly on visible brick piers clear of the 3 6th St windows and entry door
    private val WALL_CANVAS_SLOTS = listOf(
        WallCanvasSlot("slot_back_left", 0.112f, 0.54f, 92f, 76f, WallZoneRisk.LOW_ALLEY_CORNER),
        WallCanvasSlot("slot_busy_win_mid", 0.350f, 0.43f, 88f, 78f, WallZoneRisk.HIGH_BUSY_WINDOW),
        WallCanvasSlot("slot_pier_mid_low", 0.350f, 0.67f, 84f, 68f, WallZoneRisk.MEDIUM_BRICK_PIER),
        WallCanvasSlot("slot_busy_win_east", 0.590f, 0.43f, 88f, 78f, WallZoneRisk.HIGH_BUSY_WINDOW),
        WallCanvasSlot("slot_pier_east_low", 0.590f, 0.67f, 84f, 68f, WallZoneRisk.MEDIUM_BRICK_PIER),
        WallCanvasSlot("slot_busy_doorframe", 0.855f, 0.42f, 86f, 78f, WallZoneRisk.HIGH_BUSY_DOOR),
    )

    private val PALETTES = listOf(
        Triple("#FF1744", "#FFD54F", "#FFFFFF"),
        Triple("#00E5FF", "#FF4081", "#E0F7FA"),
        Triple("#76FF03", "#651FFF", "#CCFF90"),
        Triple("#FF9100", "#00E676", "#FFF8E1"),
        Triple("#E040FB", "#00B0FF", "#FCE4EC"),
        Triple("#FFEA00", "#FF3D00", "#212121"),
    )

    private val PREFIXES = listOf(
        "6TH ST", "DTLA", "SKID ROW", "ALLEY", "SUBWAY", "METRO", "CONCRETE", "MIDNIGHT",
    )

    private val NOUNS = listOf(
        "BURNER", "CROWN", "GHOST", "THROW-UP", "WILDSTYLE", "STAMP", "SIGNAL", "CYPHER",
    )

    fun generateWallArtBatch(
        batchSeed: Long = System.currentTimeMillis(),
        includeCount: Int = 5,
    ): List<ProceduralStreetArtPiece> {
        val rng = Random(batchSeed)
        // Always include a mix of busy high-risk spots + medium/low-risk spots
        val chosenSlots = WALL_CANVAS_SLOTS.shuffled(rng).take(includeCount.coerceIn(3, WALL_CANVAS_SLOTS.size))
        return chosenSlots.mapIndexed { idx, slot ->
            val pieceSeed = batchSeed * 31L + idx * 997L + slot.spotKey.hashCode().toLong()
            generatePieceForSlot(
                slot = slot,
                seed = pieceSeed,
                id = "art_${batchSeed}_${idx}",
            )
        }
    }

    private fun generatePieceForSlot(
        slot: WallCanvasSlot,
        seed: Long,
        id: String,
    ): ProceduralStreetArtPiece {
        val rng = Random(seed)
        val styles = StreetArtStyle.entries
        val style = styles[rng.nextInt(styles.size)]
        val palette = PALETTES[rng.nextInt(PALETTES.size)]
        val prefix = PREFIXES[rng.nextInt(PREFIXES.size)]
        val noun = NOUNS[rng.nextInt(NOUNS.size)]
        val tagNum = (10 + rng.nextInt(89))
        val title = "$prefix $noun #$tagNum"
        val credReward = (style.baseCred * slot.riskZone.credMultiplier).toLong().coerceAtLeast(18L)
        val elements = generateProceduralElements(style = style, rng = rng)

        return ProceduralStreetArtPiece(
            id = id,
            spotKey = slot.spotKey,
            title = title,
            seed = seed,
            style = style,
            xFrac = slot.xFrac,
            yFrac = slot.yFrac,
            widthPx = slot.widthPx,
            heightPx = slot.heightPx,
            riskZone = slot.riskZone,
            primaryHex = palette.first,
            secondaryHex = palette.second,
            accentHex = palette.third,
            completionProgress = 0f,
            isTagged = false,
            streetCredReward = credReward,
            elements = elements,
        )
    }

    fun generateProceduralElements(
        style: StreetArtStyle,
        rng: Random,
    ): List<ProceduralStrokeElement> {
        val out = mutableListOf<ProceduralStrokeElement>()

        // Background spray splats (reveal early: 0.05..0.35)
        val splatCount = 6 + rng.nextInt(5)
        repeat(splatCount) { i ->
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val dist = 0.14f + rng.nextFloat() * 0.34f
            out += ProceduralStrokeElement(
                kind = ProceduralStrokeKind.SPLAT,
                x1Norm = (cos(angle) * dist).coerceIn(-0.46f, 0.46f),
                y1Norm = (sin(angle) * dist * 0.85f).coerceIn(-0.44f, 0.44f),
                x2Norm = 0f,
                y2Norm = 0f,
                radiusNorm = 0.04f + rng.nextFloat() * 0.08f,
                strokeWidth = 2f,
                colorSlot = if (i % 2 == 0) 0 else 1,
                revealThreshold = 0.04f + (i.toFloat() / splatCount) * 0.25f,
            )
        }

        // Core procedural artwork body depending on style (0.12..0.78)
        when (style) {
            StreetArtStyle.WILDSTYLE_TAG -> {
                var prevX = -0.36f
                var prevY = (rng.nextFloat() - 0.5f) * 0.35f
                val segments = 6
                for (i in 0 until segments) {
                    val nextX = -0.36f + ((i + 1).toFloat() / segments) * 0.72f
                    val nextY = (if (i % 2 == 0) -1f else 1f) * (0.14f + rng.nextFloat() * 0.22f)
                    out += ProceduralStrokeElement(
                        kind = ProceduralStrokeKind.LINE,
                        x1Norm = prevX,
                        y1Norm = prevY,
                        x2Norm = nextX,
                        y2Norm = nextY,
                        radiusNorm = 0f,
                        strokeWidth = 6.5f,
                        colorSlot = 0,
                        revealThreshold = 0.12f + i * 0.10f,
                    )
                    // Sharp highlight parallel stroke
                    out += ProceduralStrokeElement(
                        kind = ProceduralStrokeKind.LINE,
                        x1Norm = prevX + 0.03f,
                        y1Norm = prevY - 0.05f,
                        x2Norm = nextX + 0.03f,
                        y2Norm = nextY - 0.05f,
                        radiusNorm = 0f,
                        strokeWidth = 2.6f,
                        colorSlot = 2,
                        revealThreshold = 0.32f + i * 0.09f,
                    )
                    prevX = nextX
                    prevY = nextY
                }
            }
            StreetArtStyle.THROW_UP_BUBBLE -> {
                val bubbles = 3 + rng.nextInt(2)
                for (i in 0 until bubbles) {
                    val cx = -0.26f + (i.toFloat() / (bubbles - 1).coerceAtLeast(1)) * 0.52f
                    val cy = (rng.nextFloat() - 0.5f) * 0.14f
                    out += ProceduralStrokeElement(
                        kind = ProceduralStrokeKind.RING,
                        x1Norm = cx,
                        y1Norm = cy,
                        x2Norm = 0f,
                        y2Norm = 0f,
                        radiusNorm = 0.18f + rng.nextFloat() * 0.06f,
                        strokeWidth = 5.0f,
                        colorSlot = if (i % 2 == 0) 0 else 1,
                        revealThreshold = 0.12f + i * 0.17f,
                    )
                }
            }
            StreetArtStyle.STENCIL_PORTRAIT -> {
                out += ProceduralStrokeElement(
                    kind = ProceduralStrokeKind.DIAMOND,
                    x1Norm = 0f,
                    y1Norm = 0f,
                    x2Norm = 0f,
                    y2Norm = 0f,
                    radiusNorm = 0.34f,
                    strokeWidth = 4.2f,
                    colorSlot = 1,
                    revealThreshold = 0.14f,
                )
                out += ProceduralStrokeElement(
                    kind = ProceduralStrokeKind.RING,
                    x1Norm = 0f,
                    y1Norm = -0.05f,
                    x2Norm = 0f,
                    y2Norm = 0f,
                    radiusNorm = 0.20f,
                    strokeWidth = 4.5f,
                    colorSlot = 0,
                    revealThreshold = 0.30f,
                )
                // Stencil X/visor slashes
                out += ProceduralStrokeElement(
                    kind = ProceduralStrokeKind.LINE,
                    x1Norm = -0.16f,
                    y1Norm = -0.10f,
                    x2Norm = 0.16f,
                    y2Norm = -0.04f,
                    radiusNorm = 0f,
                    strokeWidth = 5.0f,
                    colorSlot = 2,
                    revealThreshold = 0.55f,
                )
            }
            StreetArtStyle.NEON_MURAL -> {
                for (i in 0 until 4) {
                    val y = -0.26f + i * 0.17f
                    out += ProceduralStrokeElement(
                        kind = ProceduralStrokeKind.LINE,
                        x1Norm = -0.34f,
                        y1Norm = y,
                        x2Norm = 0.34f,
                        y2Norm = y + (rng.nextFloat() - 0.5f) * 0.12f,
                        radiusNorm = 0f,
                        strokeWidth = if (i % 2 == 0) 5.5f else 3.5f,
                        colorSlot = i % 3,
                        revealThreshold = 0.15f + i * 0.16f,
                    )
                }
                out += ProceduralStrokeElement(
                    kind = ProceduralStrokeKind.RING,
                    x1Norm = 0f,
                    y1Norm = 0f,
                    x2Norm = 0f,
                    y2Norm = 0f,
                    radiusNorm = 0.28f,
                    strokeWidth = 3.2f,
                    colorSlot = 2,
                    revealThreshold = 0.65f,
                )
            }
            StreetArtStyle.CROWN_PIECE -> {
                out += ProceduralStrokeElement(
                    kind = ProceduralStrokeKind.CROWN_SPIKE,
                    x1Norm = 0f,
                    y1Norm = 0.02f,
                    x2Norm = 0f,
                    y2Norm = 0f,
                    radiusNorm = 0.36f,
                    strokeWidth = 4.8f,
                    colorSlot = 0,
                    revealThreshold = 0.18f,
                )
                out += ProceduralStrokeElement(
                    kind = ProceduralStrokeKind.DIAMOND,
                    x1Norm = 0f,
                    y1Norm = -0.20f,
                    x2Norm = 0f,
                    y2Norm = 0f,
                    radiusNorm = 0.10f,
                    strokeWidth = 3.0f,
                    colorSlot = 1,
                    revealThreshold = 0.54f,
                )
            }
        }

        // Paint drips along bottom edge (reveal late: 0.62..0.92)
        val dripCount = 3 + rng.nextInt(3)
        repeat(dripCount) { i ->
            val dx = -0.28f + (i.toFloat() / (dripCount - 1).coerceAtLeast(1)) * 0.56f
            val startY = 0.14f + rng.nextFloat() * 0.12f
            val len = 0.14f + rng.nextFloat() * 0.18f
            out += ProceduralStrokeElement(
                kind = ProceduralStrokeKind.DRIP,
                x1Norm = dx,
                y1Norm = startY,
                x2Norm = dx,
                y2Norm = (startY + len).coerceAtMost(0.48f),
                radiusNorm = 0.035f,
                strokeWidth = 3.0f,
                colorSlot = if (i % 2 == 0) 0 else 1,
                revealThreshold = 0.62f + i * 0.07f,
            )
        }

        return out
    }

    /**
     * Computes instantaneous probability (0f..1f) of triggering a police patrol encounter
     * based on current vandalism risk and whether the spot is in a busy area.
     */
    fun computePoliceEncounterProbability(
        vandalismRisk: Float,
        riskZone: WallZoneRisk,
    ): Float {
        if (vandalismRisk >= 100f) return 1.0f
        if (vandalismRisk < 48f && !riskZone.isBusyArea) return 0f
        if (vandalismRisk < 36f) return 0f
        val base = ((vandalismRisk - 34f) / 66f).coerceIn(0f, 1f)
        val busyBonus = if (riskZone.isBusyArea) 0.22f else 0.04f
        return (base * base * 0.55f + busyBonus * base).coerceIn(0f, 0.95f)
    }

    /**
     * Applies one spray-paint stroke onto [spotId], either progressing an untagged / rival-claimed
     * stencil toward completion or touching up a fading tagged wall back to 100% freshness.
     */
    fun applySprayStroke(
        pieces: List<ProceduralStreetArtPiece>,
        spotId: String,
        progressDelta: Float,
        currentVandalismRisk: Float,
        policeAlreadyActive: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        random: Random = Random.Default,
    ): WallTagStrokeOutcome? {
        val targetIdx = pieces.indexOfFirst { it.id == spotId }
        if (targetIdx < 0) return null
        val target = pieces[targetIdx]
        if (!target.isInteractiveForSpray) return null

        val clampedProgressDelta = progressDelta.coerceIn(0.04f, 0.45f)
        val isTouchUpRefresh = target.isTagged && target.paintFreshness < 0.92f

        val updatedPiece: ProceduralStreetArtPiece
        val completedNow: Boolean
        val credEarned: Long
        val reclaimedFromRival: RivalGang?

        if (isTouchUpRefresh) {
            val nextFreshness = (target.paintFreshness + (clampedProgressDelta * 2.1f).coerceIn(0.18f, 0.55f))
                .coerceIn(0f, 1f)
            completedNow = nextFreshness >= 0.92f
            credEarned = if (completedNow) (target.streetCredReward / 4L).coerceIn(5L, 14L) else 0L
            reclaimedFromRival = null
            updatedPiece = target.copy(
                paintFreshness = if (completedNow) 1f else nextFreshness,
                taggedAtMs = if (completedNow) nowMs else target.taggedAtMs,
            )
        } else {
            val nextProgress = (target.completionProgress + clampedProgressDelta).coerceIn(0f, 1f)
            completedNow = nextProgress >= 0.995f
            reclaimedFromRival = if (completedNow) target.rivalGang else null
            credEarned = if (completedNow) target.effectiveReclaimCred else 0L
            updatedPiece = target.copy(
                completionProgress = if (completedNow) 1f else nextProgress,
                isTagged = completedNow,
                paintFreshness = 1f,
                rivalGang = if (completedNow) null else target.rivalGang,
                taggedAtMs = if (completedNow) nowMs else target.taggedAtMs,
            )
        }

        val nextPieces = pieces.toMutableList().apply {
            this[targetIdx] = updatedPiece
        }

        // Accumulate vandalism risk per stroke scaled by zone risk multiplier
        val heatScale = if (isTouchUpRefresh) 0.75f else 1.0f
        val heatAdded = target.riskZone.heatGainPerStroke *
            (clampedProgressDelta / 0.14f).coerceIn(0.6f, 2.2f) * heatScale
        var nextRisk = (currentVandalismRisk + heatAdded).coerceIn(0f, 100f)

        val encounterProb = computePoliceEncounterProbability(nextRisk, target.riskZone)
        val triggeredEncounter = !policeAlreadyActive &&
            (nextRisk >= 100f || (encounterProb > 0f && random.nextFloat() < encounterProb * 0.38f))

        // Quick completion rewards clean getaway by shaving down lingering suspicion slightly
        if (completedNow && !triggeredEncounter) {
            nextRisk = (nextRisk - 16f).coerceAtLeast(8f)
        } else if (triggeredEncounter) {
            nextRisk = 42f
        }

        return WallTagStrokeOutcome(
            updatedPieces = nextPieces,
            targetPiece = updatedPiece,
            updatedVandalismRisk = nextRisk,
            completedNow = completedNow,
            credEarned = credEarned,
            triggeredPoliceEncounter = triggeredEncounter,
            encounterProbability = encounterProb,
            refreshedUpkeep = isTouchUpRefresh && completedNow,
            reclaimedFromRival = reclaimedFromRival,
        )
    }

    /**
     * Advances wall decay & rival gang territory pressure:
     * - Completed tags slowly lose paint freshness over time (accelerated by rain/storms and busy traffic).
     * - Once paint wears down or hits zero, tags either fade completely or get painted over by rival gangs,
     *   docking Street Cred until the player returns to re-tag or reclaim their territory.
     */
    fun tickTerritoryDecay(
        pieces: List<ProceduralStreetArtPiece>,
        dtSeconds: Double,
        weather: WeatherType = WeatherType.CLEAR,
        activeSpotId: String? = null,
        nowMs: Long = System.currentTimeMillis(),
        random: Random = Random.Default,
    ): WallDecayTickOutcome {
        if (dtSeconds <= 0.0 || pieces.none { it.isTagged }) {
            return WallDecayTickOutcome(updatedPieces = pieces, changed = false)
        }

        val weatherMult = when (weather) {
            WeatherType.STORM -> 1.35f
            WeatherType.RAIN -> 1.20f
            WeatherType.SMOG -> 1.08f
            WeatherType.CLEAR, WeatherType.SUNNY -> 1.0f
        }
        val baseDecayPerSec = 0.0014f
        val gangs = RivalGang.entries

        var changed = false
        var takeoverHappenedThisTick = false
        var credPenalty = 0L
        var fadedTitle: String? = null
        var rivalTitle: String? = null
        var winningRival: RivalGang? = null

        val nextPieces = pieces.map { piece ->
            if (!piece.isTagged || piece.id == activeSpotId) {
                piece
            } else {
                val graceHeld = piece.taggedAtMs > 0L && (nowMs - piece.taggedAtMs) < 60_000L
                val busyMult = if (piece.riskZone.isBusyArea) 1.15f else 1.0f
                val decayStep = baseDecayPerSec * weatherMult * busyMult * dtSeconds.toFloat()
                val nextFreshness = (piece.paintFreshness - decayStep).coerceIn(0f, 1f)
                if (nextFreshness != piece.paintFreshness) {
                    changed = true
                }

                val rivalRoll = if (!takeoverHappenedThisTick && !graceHeld && nextFreshness <= 0.45f) {
                    val wearFactor = ((0.48f - nextFreshness) / 0.48f).coerceIn(0f, 1f)
                    val chance = wearFactor * (if (piece.riskZone.isBusyArea) 0.012f else 0.005f) * dtSeconds.toFloat()
                    random.nextFloat() < chance
                } else {
                    false
                }

                when {
                    !takeoverHappenedThisTick && (nextFreshness <= 0.03f || rivalRoll) -> {
                        takeoverHappenedThisTick = true
                        changed = true
                        val becomesRivalTakeover = rivalRoll || random.nextFloat() < 0.68f
                        if (becomesRivalTakeover) {
                            val gang = gangs[random.nextInt(gangs.size)]
                            credPenalty = (piece.streetCredReward / 3L).coerceIn(6L, 18L)
                            rivalTitle = piece.title
                            winningRival = gang
                            piece.copy(
                                isTagged = false,
                                completionProgress = 0f,
                                paintFreshness = 1f,
                                rivalGang = gang,
                                taggedAtMs = 0L,
                            )
                        } else {
                            credPenalty = (piece.streetCredReward / 5L).coerceIn(4L, 10L)
                            fadedTitle = piece.title
                            piece.copy(
                                isTagged = false,
                                completionProgress = 0f,
                                paintFreshness = 1f,
                                rivalGang = null,
                                taggedAtMs = 0L,
                            )
                        }
                    }
                    else -> piece.copy(paintFreshness = nextFreshness)
                }
            }
        }

        return WallDecayTickOutcome(
            updatedPieces = nextPieces,
            credPenalty = credPenalty,
            fadedSpotTitle = fadedTitle,
            rivalTakeoverSpotTitle = rivalTitle,
            rivalGang = winningRival,
            changed = changed,
        )
    }

    /**
     * Advances 1-second simulation tick for Vandalism Risk:
     * - Lingering half-sprayed in a busy zone raises suspicion pressure if player stalls!
     * - Idle cooldown gradually lowers vandalism risk when not actively tagging.
     */
    fun tickVandalismRisk(
        currentRisk: Float,
        isActivelyTagging: Boolean,
        activePiece: ProceduralStreetArtPiece?,
        dtSeconds: Double,
    ): Float {
        if (dtSeconds <= 0.0) return currentRisk
        val delta = if (isActivelyTagging && activePiece != null && activePiece.isInteractiveForSpray) {
            // Stalling on a busy wall increases risk each second, nudging the player to be quick!
            if (activePiece.riskZone.isBusyArea) {
                activePiece.riskZone.riskMultiplier * 4.2f * dtSeconds.toFloat()
            } else {
                1.4f * dtSeconds.toFloat()
            }
        } else {
            -6.8f * dtSeconds.toFloat()
        }
        return (currentRisk + delta).coerceIn(0f, 100f)
    }
}
