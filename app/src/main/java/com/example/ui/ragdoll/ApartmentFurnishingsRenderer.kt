package com.example.ui.ragdoll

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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.audio.LaRadioStation
import com.example.model.WeatherType
import com.example.simulation.ApartmentBrick
import com.example.simulation.ApartmentFoodObject
import com.example.simulation.BrickFlightState
import com.example.simulation.DayNightCycleEngine
import com.example.simulation.DoorDashVisitState
import com.example.simulation.FoodObjState
import com.example.simulation.FireEscapeStage
import com.example.simulation.GlobalLightProperties
import com.example.simulation.HomeObjectKind
import com.example.simulation.HomeObjectState
import com.example.simulation.PoliceEvasionMode
import com.example.simulation.PoliceEvasionState
import com.example.simulation.PolicePursuitEngine
import com.example.simulation.PoliceScannerState
import com.example.simulation.PoliceVisitState
import com.example.simulation.RagdollPhysics
import com.example.simulation.ResolvedStreetNpc
import com.example.simulation.StreetLifeSimulation
import com.example.simulation.StreetNpcReaction
import com.example.simulation.StreetTeamJersey
import com.example.ui.components.drawConsumablePixelSprite
import com.example.ui.components.parseHexColor
import com.example.ui.theme.SilkscreenFamily
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

data class ApartmentWindowSlot(
    val index: Int,
    val rect: Rect,
)

fun computeApartmentWindows(worldW: Float, floorY: Float): List<ApartmentWindowSlot> {
    val doorW = (worldW * 0.08f).coerceIn(72f, 96f)
    val doorLeft = worldW - doorW - 14f
    val winW = (worldW * 0.19f).coerceIn(210f, 380f)
    val sillAboveFloor = (floorY * 0.22f).coerceIn(82f, 128f)
    val winBot = (floorY - sillAboveFloor).coerceAtLeast(180f)
    val targetH = (floorY * 0.58f).coerceIn(220f, 390f)
    val winY = (winBot - targetH).coerceAtLeast(28f)
    val winH = (winBot - winY).coerceAtLeast(160f)
    // Reserve left-wall bay (x = 12..106) for the interactive Left Fire Escape
    val minLeft = 108f
    val maxRight = (doorLeft - 22f).coerceAtLeast(minLeft + winW)
    val centerFracs = listOf(0.23f, 0.47f, 0.71f)
    return centerFracs.mapIndexed { idx, frac ->
        val cx = worldW * frac
        val left = (cx - winW * 0.5f).coerceIn(minLeft, (maxRight - winW).coerceAtLeast(minLeft))
        ApartmentWindowSlot(
            index = idx,
            rect = Rect(left, winY, left + winW, winY + winH),
        )
    }
}

internal fun parseWindowCrackSpots(
    spots: List<String>,
    windowCondition: Double,
): List<Triple<Int, Float, Float>> {
    val parsed = spots.mapNotNull { raw ->
        val trimmed = raw.trim()
        if (trimmed.contains(":")) {
            val idxPart = trimmed.substringBefore(":").toIntOrNull()?.coerceIn(0, 2) ?: 1
            val coords = trimmed.substringAfter(":").split(",")
            val nx = coords.getOrNull(0)?.toFloatOrNull()?.coerceIn(0.14f, 0.86f)
            val ny = coords.getOrNull(1)?.toFloatOrNull()?.coerceIn(0.16f, 0.84f)
            if (nx != null && ny != null) Triple(idxPart, nx, ny) else null
        } else {
            val coords = trimmed.split(",")
            val nx = coords.getOrNull(0)?.toFloatOrNull()?.coerceIn(0.14f, 0.86f)
            val ny = coords.getOrNull(1)?.toFloatOrNull()?.coerceIn(0.16f, 0.84f)
            if (nx != null && ny != null) Triple(1, nx, ny) else null
        }
    }.toMutableList()

    if (parsed.isEmpty() && windowCondition < 85.0) {
        parsed += Triple(1, 0.56f, 0.44f)
        if (windowCondition < 60.0) parsed += Triple(0, 0.30f, 0.68f)
        if (windowCondition < 35.0) parsed += Triple(2, 0.64f, 0.36f)
    }
    return parsed
}

internal fun DrawScope.drawMultiApartmentWindows(
    worldW: Float,
    floorY: Float,
    weather: WeatherType,
    timeSec: Float,
    windowCondition: Double,
    doorCondition: Double,
    windowHitAtMs: Long,
    nowMs: Long,
    windowCrackSpots: List<String>,
    policeVisit: PoliceVisitState?,
    doorDashVisit: DoorDashVisitState?,
    scannerState: PoliceScannerState,
    textMeasurer: TextMeasurer,
    windowBarsInstalled: Boolean = false,
    windowReinforcedGlass: Boolean = false,
    visibleLeft: Float = 0f,
    visibleRight: Float = worldW,
    textCache: CanvasTextCache? = null,
    globalLight: GlobalLightProperties = DayNightCycleEngine.computeLightProperties(
        progress = DayNightCycleEngine.INITIAL_DAY_PROGRESS,
        weather = weather,
    ),
    policeEvasion: PoliceEvasionState = PoliceEvasionState(),
    runnerShirtColor: Color = Color(0xFF181A20),
    runnerPantsColor: Color = Color(0xFF1F2633),
    runnerHatColor: Color = Color(0xFF1B1D24),
    lakersWinActive: Boolean = false,
) {
    val windows = computeApartmentWindows(worldW, floorY)
    val streetEvents = StreetLifeSimulation.computeOutsideStreetSnapshot(timeSec = timeSec, lakersWinActive = lakersWinActive)
    val allCracks = parseWindowCrackSpots(windowCrackSpots, windowCondition)
    val hasActiveEvent = policeVisit != null ||
        scannerState.isLockedOnThreat ||
        windowCondition < 85.0 ||
        doorCondition < 85.0 ||
        doorDashVisit != null
    val policePerimeterEvent = policeVisit != null || scannerState.isLockedOnThreat || windowCondition < 72.0 || doorCondition < 72.0

    val firstWin = windows.first().rect
    val winY = firstWin.top
    val winH = firstWin.height
    val winBot = firstWin.bottom

    val skyBrush = Brush.verticalGradient(
        listOf(
            Color(globalLight.skyTopArgb),
            Color(globalLight.skyMidArgb),
            Color(globalLight.skyHorizonArgb),
        ),
        startY = winY,
        endY = winBot,
    )

    val hitAgeMs = nowMs - windowHitAtMs
    val lastImpactSpot = allCracks.lastOrNull() ?: Triple(1, 0.56f, 0.44f)

    windows.forEach { slot ->
        val r = slot.rect
        if (r.right < visibleLeft - 24f || r.left > visibleRight + 24f) return@forEach
        // Brick wall recess & exterior timber casing shadow around each room-height window
        drawRect(
            color = Color.Black.copy(alpha = 0.46f),
            topLeft = Offset(r.left - 8f, r.top - 7f),
            size = Size(r.width + 16f, r.height + 20f),
        )
        drawRect(
            color = Color(0xFF28211C),
            topLeft = Offset(r.left - 5f, r.top - 5f),
            size = Size(r.width + 10f, r.height + 8f),
        )

        clipRect(left = r.left, top = r.top, right = r.right, bottom = r.bottom) {
            drawRect(brush = skyBrush, topLeft = Offset(r.left, r.top), size = r.size)

            val isStormFlash = weather == WeatherType.STORM && ((timeSec * 1.9f) % 6.0f) < 0.16f
            if (isStormFlash) {
                drawRect(Color(0xFFD8F3FF).copy(alpha = 0.36f), Offset(r.left, r.top), r.size)
                val boltX = worldW * 0.47f
                val bolt = Path().apply {
                    moveTo(boltX, winY + 4f)
                    lineTo(boltX - 14f, winY + winH * 0.24f)
                    lineTo(boltX + 6f, winY + winH * 0.28f)
                    lineTo(boltX - 10f, winY + winH * 0.46f)
                }
                drawPath(bolt, Color(0xFFE1F5FE).copy(alpha = 0.92f), style = Stroke(width = 2.8f))
            }

            // World-space Sky Celestial Objects across the 3 windows driven by GlobalLightProperties
            if (globalLight.starAlpha > 0.03f) {
                for (s in 0..28) {
                    val sx = ((s * 67f + 19f) % (worldW - 20f)) + 10f
                    val sy = winY + ((s * 13f + 5f) % (winH * 0.38f)) + 6f
                    val twinkle = (0.45f + 0.55f * sin(timeSec * 2.5f + s)) * globalLight.starAlpha
                    drawCircle(Color.White.copy(alpha = twinkle.coerceIn(0f, 1f)), 1.4f, Offset(sx, sy))
                }
            }
            if (globalLight.moonAlpha > 0.03f) {
                val moonX = worldW * globalLight.moonXNorm
                val moonY = winY + winH * globalLight.moonYNorm
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFDCE8FF).copy(alpha = 0.24f * globalLight.moonAlpha), Color.Transparent),
                        center = Offset(moonX, moonY),
                        radius = 28f,
                    ),
                    radius = 28f,
                    center = Offset(moonX, moonY),
                )
                drawCircle(Color(0xFFFFF9C4).copy(alpha = 0.94f * globalLight.moonAlpha), 9.5f, Offset(moonX, moonY))
                drawCircle(Color(globalLight.skyTopArgb).copy(alpha = globalLight.moonAlpha), 7.6f, Offset(moonX + 3.6f, moonY - 1.8f))
            }
            if (globalLight.sunAlpha > 0.03f) {
                val sunX = worldW * globalLight.sunXNorm
                val sunY = winY + winH * globalLight.sunYNorm
                val glowCol = Color(globalLight.sunGlowArgb)
                val coreCol = Color(globalLight.sunCoreArgb)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            coreCol.copy(alpha = 0.92f * globalLight.sunAlpha),
                            glowCol.copy(alpha = 0.48f * globalLight.sunAlpha),
                            Color.Transparent,
                        ),
                        center = Offset(sunX, sunY),
                        radius = 40f,
                    ),
                    radius = 40f,
                    center = Offset(sunX, sunY),
                )
                drawCircle(coreCol.copy(alpha = globalLight.sunAlpha), 10.5f, Offset(sunX, sunY))
            }

            // Distant DTLA High-Rise Skyline Silhouettes behind E 6th St storefronts
            val farCurbY = winY + winH * 0.56f
            val roadTopY = winY + winH * 0.62f
            val nearSidewalkY = winY + winH * 0.80f
            val propGroundY = winBot - 2f

            val skylineCount = 14
            val towerW = worldW / skylineCount
            val towerColor = if (globalLight.cityWindowGlowAlpha > 0.55f) {
                Color(0xFF0B101D).copy(alpha = 0.92f)
            } else {
                Color(0xFF1A2438).copy(alpha = 0.82f)
            }
            for (t in 0 until skylineCount) {
                val tx = t * towerW
                val tHeight = (winH * 0.24f + ((t * 17) % 34).toFloat()).coerceAtMost(winH * 0.44f)
                val tTop = farCurbY - tHeight
                drawRect(towerColor, Offset(tx + 2f, tTop), Size(towerW - 4f, tHeight))
                if (globalLight.cityWindowGlowAlpha > 0.08f) {
                    val litAlpha = globalLight.cityWindowGlowAlpha * 0.72f
                    val rows = ((tHeight - 10f) / 9f).toInt().coerceIn(2, 6)
                    for (wr in 0 until rows) {
                        for (wc in 0..2) {
                            if ((t + wr * 3 + wc) % 3 != 0) {
                                val wx = tx + 6f + wc * ((towerW - 14f) / 3f)
                                val wy = tTop + 6f + wr * 8f
                                val wCol = if ((t + wr + wc) % 5 == 0) Color(0xFF80DEEA) else Color(0xFFFFE082)
                                drawRect(wCol.copy(alpha = litAlpha), Offset(wx, wy), Size(3.5f, 3.5f))
                            }
                        }
                    }
                }
                if (t % 3 == 1) {
                    // US Bank style stepped roof + red FAA beacon
                    drawRect(Color(0xFF161D2E), Offset(tx + towerW * 0.2f, tTop - 6f), Size(towerW * 0.6f, 6f))
                    val beaconOn = ((timeSec * 2.2f + t) % 2f) < 1f
                    if (beaconOn) {
                        drawCircle(Color(0xFFFF1744), 2.0f, Offset(tx + towerW * 0.5f, tTop - 7f))
                    }
                }
            }

            // California Palm Trees & Overhead Power Poles + Sagging Cables
            val palmSpots = listOf(0.14f, 0.23f, 0.39f, 0.63f, 0.76f)
            palmSpots.forEachIndexed { pIdx, pFrac ->
                val px = worldW * pFrac
                val sway = sin(timeSec * 1.4f + pIdx) * 2.2f
                val trunkTopY = farCurbY - winH * 0.30f - (pIdx % 2) * 10f
                drawLine(Color(0xFF2B221D), Offset(px, farCurbY), Offset(px + sway * 0.5f, trunkTopY), strokeWidth = 4.2f, cap = StrokeCap.Round)
                for (f in -2..2) {
                    val fx = px + sway + f * 9f
                    val fy = trunkTopY + abs(f) * 3.5f - 2f
                    drawLine(Color(0xFF224229), Offset(px + sway * 0.5f, trunkTopY), Offset(fx, fy), strokeWidth = 2.6f, cap = StrokeCap.Round)
                }
            }

            val poleFracs = listOf(0.11f, 0.33f, 0.56f, 0.80f)
            poleFracs.forEachIndexed { idx, pFrac ->
                val px = worldW * pFrac
                val poleTop = winY + 14f
                drawLine(Color(0xFF3E2D23), Offset(px, farCurbY), Offset(px, poleTop), strokeWidth = 3.2f)
                drawLine(Color(0xFF4E392C), Offset(px - 8f, poleTop + 4f), Offset(px + 8f, poleTop + 4f), strokeWidth = 2.4f)
                if (idx < poleFracs.lastIndex) {
                    val nextPx = worldW * poleFracs[idx + 1]
                    val wirePath = Path().apply {
                        moveTo(px - 6f, poleTop + 4f)
                        quadraticTo((px + nextPx) * 0.5f, poleTop + 17f, nextPx - 6f, poleTop + 4f)
                    }
                    drawPath(wirePath, Color(0xFF0E1117).copy(alpha = 0.72f), style = Stroke(width = 1.1f))
                }
            }

            // High-altitude Jetliner gliding across whole world sky
            val planeCycle = (timeSec * 0.055f) % 1.3f
            if (planeCycle <= 1.1f) {
                val planeX = worldW * (1.05f - planeCycle * 1.08f)
                val planeY = winY + winH * 0.13f + sin(timeSec * 0.6f) * 2.5f
                drawLine(Color.White.copy(alpha = 0.25f), Offset(planeX + 10f, planeY), Offset(planeX + 48f, planeY - 1.5f), strokeWidth = 2f)
                drawLine(Color(0xFFE0E7EF), Offset(planeX - 9f, planeY), Offset(planeX + 9f, planeY), strokeWidth = 2.8f, cap = StrokeCap.Round)
                drawLine(Color(0xFFB0BEC5), Offset(planeX - 2f, planeY), Offset(planeX + 5f, planeY - 6f), strokeWidth = 2.2f)
                val wingStrobe = ((timeSec * 4.5f).toInt() % 3 == 0)
                drawCircle(if (wingStrobe) Color(0xFFFF1744) else Color.White.copy(alpha = 0.75f), 1.8f, Offset(planeX - 8f, planeY))
            }

            // Across-the-street Weathered Brick & Stucco Storefronts w/ Fire Escapes & Neon Awnings
            val numStores = 12
            val storeW = worldW / numStores
            for (s in 0 until numStores) {
                val sx = s * storeW
                val sh = (winH * 0.19f + ((s * 13) % 18).toFloat()).coerceAtLeast(24f)
                val sTop = farCurbY - sh
                val facadeColor = when (s % 4) {
                    0 -> Color(0xFF281D1E)
                    1 -> Color(0xFF1D222D)
                    2 -> Color(0xFF2B241E)
                    else -> Color(0xFF1B1F29)
                }
                drawRect(facadeColor, Offset(sx + 1f, sTop), Size(storeW - 2f, sh))
                // Upstairs apartment windows + fire escape zigzag
                val winLit = ((s + (timeSec / 18f).toInt()) % 2 == 0)
                val storeWinAlpha = (0.18f + 0.72f * globalLight.cityWindowGlowAlpha).coerceIn(0.15f, 0.92f)
                drawRect(
                    if (winLit) Color(0xFFFFD54F).copy(alpha = storeWinAlpha) else Color(0xFF263244).copy(alpha = 0.6f),
                    Offset(sx + storeW * 0.22f, sTop + 5f),
                    Size(6f, 6f),
                )
                drawRect(
                    if (!winLit) Color(0xFFFFE082).copy(alpha = storeWinAlpha * 0.9f) else Color(0xFF263244).copy(alpha = 0.6f),
                    Offset(sx + storeW * 0.62f, sTop + 5f),
                    Size(6f, 6f),
                )
                if (s % 3 == 1) {
                    drawLine(Color(0xFF111419), Offset(sx + 8f, sTop + 4f), Offset(sx + storeW - 10f, sTop + 14f), strokeWidth = 1.4f)
                    drawLine(Color(0xFF111419), Offset(sx + 8f, sTop + 14f), Offset(sx + storeW - 10f, sTop + 14f), strokeWidth = 1.6f)
                }
                // Roll-up shop shutter + neon awning
                val awningCol = when (s % 5) {
                    1 -> Color(0xFFFFB300) // PAWN
                    2 -> Color(0xFF00E676) // BODEGA
                    3 -> Color(0xFFFF5252) // TACOS
                    4 -> Color(0xFF40C4FF) // LIQUOR
                    else -> Color(0xFF37474F)
                }
                drawRect(Color(0xFF12151C), Offset(sx + 4f, farCurbY - 12f), Size(storeW - 8f, 12f))
                val awningGlowAlpha = if (s % 5 != 0) (0.45f + 0.50f * globalLight.streetLampGlowAlpha) else 0.4f
                drawRect(awningCol.copy(alpha = awningGlowAlpha.coerceAtMost(0.95f)), Offset(sx + 4f, farCurbY - 12f), Size(storeW - 8f, 3.5f))

                // Building fire outbreak on storefront index 6 (centered outside Window 2)
                if (streetEvents.fireActive && s == 6) {
                    drawBuildingFireAndSmoke(
                        bx = sx + storeW * 0.5f,
                        roofY = sTop,
                        intensity = streetEvents.fireIntensity,
                        timeSec = timeSec,
                    )
                }
            }

            // LAPD Air-10 Chopper patrolling the sky across the windows
            val heliCycle = (timeSec * 0.085f) % 2f
            val heliDir = if (heliCycle <= 1f) 1f else -1f
            val heliProgress = if (heliCycle <= 1f) heliCycle else 2f - heliCycle
            val hx = 28f + heliProgress * (worldW - 56f)
            val hy = winY + winH * 0.21f + sin(timeSec * 2.4f) * 3f
            val sweepOff = sin(timeSec * 3.1f) * 24f
            val searchBeam = Path().apply {
                moveTo(hx, hy + 4f)
                lineTo(hx + sweepOff - 14f, farCurbY + 12f)
                lineTo(hx + sweepOff + 18f, farCurbY + 12f)
                close()
            }
            drawPath(
                searchBeam,
                Brush.verticalGradient(listOf(Color(0xFFFFFDE7).copy(alpha = 0.28f), Color.Transparent), startY = hy, endY = farCurbY + 12f),
            )
            drawRoundRect(Color(0xFF1A2742), Offset(hx - 11f, hy - 3.5f), Size(22f, 8.5f), CornerRadius(3f, 3f))
            drawRect(Color(0xFF64B5F6).copy(alpha = 0.85f), Offset(hx + (if (heliDir > 0) 2f else -9f), hy - 2f), Size(7f, 3.5f))
            drawLine(Color(0xFF1A2742), Offset(hx, hy), Offset(hx - heliDir * 17f, hy - 1.5f), strokeWidth = 2.6f)
            val rotorSpan = 9f + abs(sin(timeSec * 42f)) * 14f
            drawLine(Color(0xFFCFD8DC), Offset(hx - rotorSpan, hy - 6f), Offset(hx + rotorSpan, hy - 6f), strokeWidth = 2f)
            val heliStrobe = if ((timeSec * 8f).toInt() % 2 == 0) Color(0xFFFF1744) else Color(0xFF2979FF)
            drawCircle(heliStrobe, 2.5f, Offset(hx - heliDir * 4f, hy + 3.5f))

            // Far Sidewalk + Curb + Asphalt Street + Crosswalks
            drawRect(Color(0xFF3E4452), Offset(0f, farCurbY), Size(worldW, roadTopY - farCurbY))
            drawLine(Color(0xFF606878), Offset(0f, roadTopY), Offset(worldW, roadTopY), strokeWidth = 2f)

            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF1A1D24), Color(0xFF232732), Color(0xFF171920)), startY = roadTopY, endY = nearSidewalkY),
                topLeft = Offset(0f, roadTopY),
                size = Size(worldW, nearSidewalkY - roadTopY),
            )
            val laneY = (roadTopY + nearSidewalkY) * 0.5f
            var dashX = 12f
            while (dashX < worldW - 16f) {
                drawLine(Color(0xFFFFCA28).copy(alpha = 0.85f), Offset(dashX, laneY), Offset(dashX + 18f, laneY), strokeWidth = 2f)
                dashX += 34f
            }
            // Crosswalk near Window 1/2 junction
            val cwX = worldW * 0.30f
            for (cw in 0..2) {
                drawRect(Color(0xFFE0E0E0).copy(alpha = 0.55f), Offset(cwX, roadTopY + 3f + cw * 6f), Size(18f, 3f))
            }

            // Correct US Traffic Directions (Far lane moves WEST/LEFT, Near lane moves EAST/RIGHT)
            val laneFarY = roadTopY + (nearSidewalkY - roadTopY) * 0.25f
            val laneNearY = roadTopY + (nearSidewalkY - roadTopY) * 0.68f

            // High-Speed Police Chase (cycles every 18s across 6th St)
            val chaseCycle = timeSec % 18f
            if (chaseCycle < 4.8f) {
                val getawayX = worldW + 80f - (chaseCycle * 330f)
                // Neon sports getaway coupe speeding left
                drawWindowStreetCar(
                    x = getawayX,
                    y = laneFarY,
                    goingRight = false,
                    bodyColor = Color(0xFF76FF03),
                    isPoliceCruiser = false,
                    timeSec = timeSec,
                )
                // Pursuing LAPD unit 1 with siren lights
                drawWindowStreetCar(
                    x = getawayX + 46f,
                    y = laneFarY,
                    goingRight = false,
                    bodyColor = Color(0xFF141821),
                    isPoliceCruiser = true,
                    timeSec = timeSec,
                )
                // Pursuing LAPD unit 2
                drawWindowStreetCar(
                    x = getawayX + 92f,
                    y = laneFarY + 2f,
                    goingRight = false,
                    bodyColor = Color(0xFF141821),
                    isPoliceCruiser = true,
                    timeSec = timeSec + 0.5f,
                )
            }

            // Regular Far Lane Traffic (heading WEST / LEFT)
            // LA Metro Orange/Silver City Bus heading left
            val busX = worldW + 80f - ((timeSec * 38f) % (worldW + 160f))
            drawMetroBusOutside(x = busX, y = laneFarY - 2f, timeSec = timeSec)

            // Lowrider Coupe cruising left in Far Lane
            val lowriderX = worldW + 60f - (((timeSec + 8f) * 52f) % (worldW + 140f))
            val hydroBounce = abs(sin(timeSec * 4.5f)) * 2.2f
            drawWindowStreetCar(
                x = lowriderX,
                y = laneFarY + 1f - hydroBounce,
                goingRight = false,
                bodyColor = Color(0xFFC62828),
                isPoliceCruiser = false,
                timeSec = timeSec,
            )

            // Regular Near Lane Traffic (heading EAST / RIGHT)
            // Yellow DTLA Taxi cruising right in Near Lane
            val taxiX = -50f + (((timeSec + 6.5f) * 54f) % (worldW + 130f))
            drawWindowStreetCar(
                x = taxiX,
                y = laneNearY,
                goingRight = true,
                bodyColor = Color(0xFFFBC02D),
                isPoliceCruiser = false,
                timeSec = timeSec,
            )

            // Motorcycle fast right in Near Lane
            val motoX = -40f + (((timeSec + 1.8f) * 95f) % (worldW + 120f))
            drawStreetMotorcycle(x = motoX, y = laneNearY - 2f)

            // Roving LAPD Patrol Cruiser cruising right in Near Lane
            val patrolCarX = -60f + (((timeSec + 11.0f) * 60f) % (worldW + 150f))
            drawWindowStreetCar(
                x = patrolCarX,
                y = laneNearY,
                goingRight = true,
                bodyColor = Color(0xFF141821),
                isPoliceCruiser = true,
                timeSec = timeSec,
            )

            // Food Truck parked outside Window 3 selling Hotdogs & Tacos
            drawFoodTruckOutside(
                x = worldW * 0.79f,
                y = laneFarY - 2f,
                timeSec = timeSec,
                textMeasurer = textMeasurer,
                textCache = textCache,
            )

            // Dynamic City Events: GTA Speeder, Crash Wreck, Traffic Jam, Tow Truck, Rescue Ambulance, LAFD Fire Engine, Lowrider Drive-by, Lakers Win Convoy
            if (streetEvents.gtaSpeederActive) {
                drawWindowStreetCar(
                    x = worldW * streetEvents.gtaSpeederXNorm,
                    y = laneNearY - 2f,
                    goingRight = false,
                    bodyColor = Color(0xFF76FF03),
                    isPoliceCruiser = false,
                    timeSec = timeSec,
                )
            }
            if (streetEvents.wreckPresent) {
                drawWreckedCarOutside(
                    x = worldW * streetEvents.wreckXNorm,
                    y = laneNearY + 1f,
                    timeSec = timeSec,
                )
            }
            if (streetEvents.trafficJamActive) {
                val jamColors = listOf(Color(0xFF455A64), Color(0xFF8E24AA), Color(0xFFD84315))
                streetEvents.jamCarOffsetsNorm.forEachIndexed { jIdx, jamNorm ->
                    val jx = worldW * jamNorm + sin(timeSec * 14f + jIdx) * 0.4f
                    drawWindowStreetCar(
                        x = jx,
                        y = laneNearY + 1f,
                        goingRight = false,
                        bodyColor = jamColors[jIdx % jamColors.size],
                        isPoliceCruiser = false,
                        timeSec = timeSec,
                    )
                    // Blinking red brake lights + frustrated horn waves
                    drawCircle(Color(0xFFFF1744), 2.3f, Offset(jx + 15f, laneNearY + 1f))
                }
            }
            if (streetEvents.towTruckActive) {
                drawTowTruckOutside(
                    x = worldW * streetEvents.towTruckXNorm,
                    y = laneNearY - 1f,
                    hooked = streetEvents.towHooked,
                    timeSec = timeSec,
                )
            }
            if (streetEvents.ambulanceActive) {
                drawRescueAmbulanceOutside(
                    x = worldW * streetEvents.ambulanceXNorm,
                    y = laneFarY + 2f,
                    stretcherDeployed = streetEvents.stretcherDeployed,
                    timeSec = timeSec,
                )
            }
            if (streetEvents.fireTruckPresent) {
                drawLafdFireEngineAndStream(
                    x = worldW * streetEvents.fireTruckXNorm,
                    y = laneFarY + 1f,
                    targetRoofX = worldW * 0.43f,
                    targetRoofY = farCurbY - 30f,
                    waterActive = streetEvents.waterStreamActive,
                    timeSec = timeSec,
                )
            }
            if (streetEvents.driveByLowriderActive) {
                drawDriveByLowriderOutside(
                    x = worldW * streetEvents.driveByXNorm,
                    y = laneNearY - streetEvents.driveByBouncePx,
                    shooting = streetEvents.shootingActive,
                    timeSec = timeSec,
                )
            }
            if (streetEvents.lakersParadeActive) {
                drawLakersCelebrationConvoyOutside(
                    x = worldW * streetEvents.lakersConvoyXNorm,
                    y = laneNearY,
                    timeSec = timeSec,
                    textMeasurer = textMeasurer,
                    textCache = textCache,
                )
            }

            // Parked Door Smash Delivery Car outside Win 3 when Dasher is at the door
            if (doorDashVisit != null) {
                val dashCarX = worldW * 0.67f
                drawWindowStreetCar(
                    x = dashCarX,
                    y = laneNearY + 2f,
                    goingRight = true,
                    bodyColor = Color(0xFFFF5722),
                    isPoliceCruiser = false,
                    timeSec = timeSec,
                )
                if ((timeSec * 4f).toInt() % 2 == 0) {
                    drawCircle(Color(0xFFFFAB00), 2.8f, Offset(dashCarX + 15f, laneNearY + 2f))
                    drawCircle(Color(0xFFFFAB00), 2.8f, Offset(dashCarX - 15f, laneNearY + 2f))
                }
            }

            // Near Sidewalk outside 240 E 6th St
            drawRect(Color(0xFF393E4A), Offset(0f, nearSidewalkY), Size(worldW, winBot - nearSidewalkY))
            drawLine(Color(0xFF6B7280), Offset(0f, nearSidewalkY), Offset(worldW, nearSidewalkY), strokeWidth = 2.2f)
            var swJoint = 28f
            while (swJoint < worldW) {
                drawLine(Color(0xFF232730), Offset(swJoint, nearSidewalkY), Offset(swJoint - 6f, winBot), strokeWidth = 1.4f)
                swJoint += 48f
            }

            // Streetlamps, Fire Hydrants, "240 E 6TH" Address Signs & Trash Bins positioned per window bay
            listOf(0.145f, 0.405f, 0.665f).forEachIndexed { idx, lampFrac ->
                val lx = worldW * lampFrac
                val lampIntensity = globalLight.streetLampGlowAlpha
                if (lampIntensity > 0.06f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFD54F).copy(alpha = 0.46f * lampIntensity), Color.Transparent),
                            center = Offset(lx + 10f, winY + winH * 0.38f),
                            radius = 48f,
                        ),
                        radius = 48f,
                        center = Offset(lx + 10f, winY + winH * 0.38f),
                    )
                    val cone = Path().apply {
                        moveTo(lx + 10f, winY + winH * 0.36f)
                        lineTo(lx - 18f, propGroundY)
                        lineTo(lx + 38f, propGroundY)
                        close()
                    }
                    drawPath(
                        cone,
                        Brush.verticalGradient(
                            listOf(Color(0xFFFFCA28).copy(alpha = 0.16f * lampIntensity), Color.Transparent),
                            startY = winY + winH * 0.36f,
                            endY = propGroundY,
                        ),
                    )
                }
                drawLine(Color(0xFF263238), Offset(lx, propGroundY), Offset(lx, winY + winH * 0.34f), strokeWidth = 3f)
                drawLine(Color(0xFF263238), Offset(lx, winY + winH * 0.34f), Offset(lx + 10f, winY + winH * 0.34f), strokeWidth = 2.6f)
                drawCircle(
                    if (lampIntensity > 0.25f) Color(0xFFFFE082) else Color(0xFF78909C),
                    3.2f,
                    Offset(lx + 10f, winY + winH * 0.36f),
                )

                if (idx == 1) {
                    val signLayout = textCache?.measure(textMeasurer, "240 E 6TH", 5.5f, true, Color.White)
                        ?: textMeasurer.measure(
                            text = "240 E 6TH",
                            style = TextStyle(color = Color.White, fontSize = 5.5.sp, fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold),
                        )
                    val signX = lx + 4f
                    val signY = winY + winH * 0.49f
                    val sw = signLayout.size.width + 5f
                    val sh = signLayout.size.height + 2.5f
                    drawRect(Color(0xFF1B5E20), Offset(signX, signY), Size(sw, sh))
                    drawRect(Color(0xFFE0E0E0), Offset(signX, signY), Size(sw, sh), style = Stroke(width = 1f))
                    drawText(signLayout, topLeft = Offset(signX + 2.5f, signY + 1f))
                }
            }

            // Hydrants & wire trash cans
            listOf(0.21f, 0.74f).forEach { hf ->
                val hxPos = worldW * hf
                drawRect(Color(0xFFC62828), Offset(hxPos - 4f, propGroundY - 14f), Size(8f, 14f))
                drawRect(Color(0xFFCFD8DC), Offset(hxPos - 6f, propGroundY - 11f), Size(12f, 3.5f))
                drawCircle(Color(0xFFE53935), 4.2f, Offset(hxPos, propGroundY - 15f))
            }
            val binX = worldW * 0.22f
            drawRect(Color(0xFF455A64), Offset(binX - 7f, propGroundY - 17f), Size(14f, 17f))
            drawLine(Color(0xFF90A4AE), Offset(binX - 7f, propGroundY - 17f), Offset(binX + 7f, propGroundY - 17f), strokeWidth = 1.8f)

            // Window 2 Live LAPD Arrest Scene: Parked LAPD Cruiser + Cuffing Suspect on Sidewalk!
            val arrestCruiserX = worldW * 0.445f
            drawWindowStreetCar(
                x = arrestCruiserX,
                y = nearSidewalkY - 4f,
                goingRight = true,
                bodyColor = Color(0xFF141821),
                isPoliceCruiser = true,
                timeSec = timeSec,
            )
            // Takedown spotlight glow from parked LAPD unit onto arrest zone
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFFDE7).copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(arrestCruiserX + 24f, propGroundY - 14f),
                    radius = 44f,
                ),
                topLeft = Offset(arrestCruiserX - 18f, propGroundY - 38f),
                size = Size(84f, 44f),
            )
            // Kneeling / restrained suspect in red hoodie + LAPD officer putting handcuffs on + 2nd officer watching
            drawStreetArrestScene(
                centerX = arrestCruiserX + 28f,
                groundY = propGroundY,
                timeSec = timeSec,
            )

            // Outside Crimes & Bustling Pedestrians Walking All Around (Both directions)
            // Window 1 Crime: Masked Robber sprinting away with a stolen cash bag!
            val robberCycle = (timeSec * 75f) % (worldW * 0.45f)
            val robberX = worldW * 0.35f - robberCycle
            drawStreetPedestrian(
                x = robberX,
                groundY = propGroundY,
                hoodieColor = Color(0xFF1E212B),
                pantsColor = Color(0xFF111318),
                skinColor = Color(0xFF212121), // Black ski mask
                walking = true,
                interactingTrash = false,
                checkingPhone = false,
                waving = false,
                timeSec = timeSec * 1.8f,
            )
            // Stolen cash bag held in hand
            drawCircle(Color(0xFFFFD54F), 3.5f, Offset(robberX + 8f, propGroundY - 20f))
            drawRect(Color(0xFF8D6E63), Offset(robberX + 6f, propGroundY - 24f), Size(7f, 9f))

            // Victim / Bystander chasing robber shouting
            drawStreetPedestrian(
                x = robberX + 38f,
                groundY = propGroundY,
                hoodieColor = Color(0xFFE53935),
                pantsColor = Color(0xFF37474F),
                skinColor = Color(0xFF8D5B3C),
                walking = true,
                interactingTrash = false,
                checkingPhone = false,
                waving = true,
                timeSec = timeSec * 1.6f,
            )

            // Street Pedestrians walking all around in both directions
            // Pedestrian 1 walking right along near sidewalk
            val pedWalkRightX = -20f + ((timeSec * 22f) % (worldW + 60f))
            drawStreetPedestrian(
                x = pedWalkRightX,
                groundY = propGroundY,
                hoodieColor = Color(0xFF1565C0),
                pantsColor = Color(0xFF263238),
                skinColor = Color(0xFF8D5B3C),
                walking = true,
                interactingTrash = false,
                checkingPhone = false,
                waving = false,
                timeSec = timeSec,
            )

            // Pedestrian 2 walking left along near sidewalk
            val pedWalkLeftX = worldW + 20f - ((timeSec * 26f) % (worldW + 60f))
            drawStreetPedestrian(
                x = pedWalkLeftX,
                groundY = propGroundY,
                hoodieColor = Color(0xFF2E7D32),
                pantsColor = Color(0xFF37474F),
                skinColor = Color(0xFFC6986F),
                walking = true,
                interactingTrash = false,
                checkingPhone = false,
                waving = false,
                timeSec = timeSec,
            )

            // Pedestrian 3 crossing street at the crosswalk
            val crosswalkY = roadTopY + 4f + ((timeSec * 8f) % (nearSidewalkY - roadTopY - 6f))
            drawStreetPedestrian(
                x = cwX + 8f,
                groundY = crosswalkY,
                hoodieColor = Color(0xFFFFB300),
                pantsColor = Color(0xFF263238),
                skinColor = Color(0xFF8D5B3C),
                walking = true,
                interactingTrash = false,
                checkingPhone = false,
                waving = false,
                timeSec = timeSec * 0.9f,
            )

            // Patrolling Beat Officer near Window 1
            val copBeatX = worldW * 0.22f + sin(timeSec * 0.42f + 1.8f) * 34f
            drawStreetCop(x = copBeatX, groundY = propGroundY, timeSec = timeSec)

            // Procedurally Generated Street NPCs (with Lakers & Dodgers fans reacting to Fires, Traffic/Crashes, Drive-Bys & Wins!)
            val proceduralNpcs = StreetLifeSimulation.resolveProceduralNpcs(
                timeSec = timeSec,
                worldW = worldW,
                farSidewalkY = farCurbY + 8f,
                nearSidewalkY = propGroundY,
                events = streetEvents,
            )
            proceduralNpcs.forEach { npc ->
                drawProceduralStreetNpc(npc = npc, timeSec = timeSec)
            }

            // Graffiti Artist across street tagging brick wall
            val taggerX = worldW * 0.88f
            drawStreetPedestrian(
                x = taggerX,
                groundY = nearSidewalkY - 6f,
                hoodieColor = Color(0xFF4527A0),
                pantsColor = Color(0xFF1E212B),
                skinColor = Color(0xFFBCAAA4),
                walking = false,
                interactingTrash = false,
                checkingPhone = false,
                waving = true,
                timeSec = timeSec * 2f,
            )
            // Spray paint mist particles on wall
            val sprayColor = if ((timeSec * 4f).toInt() % 2 == 0) Color(0xFF00E676) else Color(0xFFFF4081)
            drawCircle(sprayColor, 4.5f, Offset(taggerX + 10f, nearSidewalkY - 24f))
            drawCircle(sprayColor.copy(alpha = 0.5f), 7f, Offset(taggerX + 14f, nearSidewalkY - 24f))

            val swatX = worldW * 0.72f + sin(timeSec * 0.55f) * 32f
            drawStreetSwatTeam(leadX = swatX, groundY = propGroundY, timeSec = timeSec)

            // Live Fire Escape Outside Street Run-Back & Police Chase (visible past Window 1 -> 2 -> 3!)
            if (policeEvasion.mode == PoliceEvasionMode.FLEEING_FIRE_ESCAPE) {
                when (policeEvasion.fireEscapeStage) {
                    FireEscapeStage.DESCENDING_ESCAPE -> {
                        if (slot.index == 0) {
                            val ladderX = r.left + 12f
                            drawLine(Color(0xFF141820), Offset(ladderX - 5f, winY), Offset(ladderX - 5f, propGroundY), strokeWidth = 2.5f)
                            drawLine(Color(0xFF141820), Offset(ladderX + 5f, winY), Offset(ladderX + 5f, propGroundY), strokeWidth = 2.5f)
                            var ry = winY + 8f
                            while (ry < propGroundY - 4f) {
                                drawLine(Color(0xFF37474F), Offset(ladderX - 5f, ry), Offset(ladderX + 5f, ry), strokeWidth = 2f)
                                ry += 10f
                            }
                            val climbY = winY + 28f + policeEvasion.stageProgress * (propGroundY - winY - 28f)
                            drawOutsideRunningKrappy(
                                x = ladderX + 6f,
                                groundY = climbY,
                                shirtColor = runnerShirtColor,
                                pantsColor = runnerPantsColor,
                                hatColor = runnerHatColor,
                                sprintPhase = timeSec * 15f,
                                climbing = true,
                            )
                        }
                    }
                    FireEscapeStage.RUNNING_OUTSIDE_STREET,
                    FireEscapeStage.RETURNING_INSIDE_DOOR -> {
                        val runnerX = worldW * policeEvasion.outsideRunnerXNorm
                        val chaserX = worldW * policeEvasion.outsideChaserXNorm
                        if (policeEvasion.fireEscapeStage == FireEscapeStage.RUNNING_OUTSIDE_STREET) {
                            drawOutsideRunningKrappy(
                                x = runnerX,
                                groundY = propGroundY,
                                shirtColor = runnerShirtColor,
                                pantsColor = runnerPantsColor,
                                hatColor = runnerHatColor,
                                sprintPhase = timeSec * 19f,
                                climbing = false,
                            )
                            textCache?.measure(textMeasurer, "TO DOOR ->", 6.5f, true, Color(0xFF4ADE80))?.let { tag ->
                                val tx = runnerX - tag.size.width * 0.5f
                                val ty = propGroundY - 64f
                                drawRoundRect(Color(0xFF0A0E14).copy(alpha = 0.85f), Offset(tx - 3f, ty - 1.5f), Size(tag.size.width + 6f, tag.size.height + 3f), CornerRadius(3f, 3f))
                                drawText(tag, color = Color(0xFF4ADE80), topLeft = Offset(tx, ty))
                            }
                        }
                        drawStreetChasingCop(
                            x = chaserX,
                            groundY = propGroundY,
                            timeSec = timeSec,
                            isSwat = policeEvasion.isSwatPursuit,
                        )
                        drawStreetChasingCop(
                            x = chaserX - 38f,
                            groundY = propGroundY,
                            timeSec = timeSec + 0.4f,
                            isSwat = policeEvasion.isSwatPursuit,
                        )
                    }
                    FireEscapeStage.CAUGHT_OUTSIDE -> {
                        val caughtX = worldW * policeEvasion.outsideRunnerXNorm
                        drawStreetArrestScene(centerX = caughtX, groundY = propGroundY, timeSec = timeSec)
                    }
                    FireEscapeStage.EXITING_APT -> Unit
                }
            }

            // Event Props Outside During Events: Police Caution Tape, Cones, Flares, Evidence Markers, BearCat, Broken Glass
            if (policePerimeterEvent) {
                // Extra parked SWAT BearCat outside Window 3 on raids or high threat
                if (policeVisit?.isSwatRaid == true || scannerState.isLockedOnThreat) {
                    val bearX = worldW * 0.73f
                    drawRoundRect(Color(0xFF1B2028), Offset(bearX - 24f, nearSidewalkY - 16f), Size(48f, 16f), CornerRadius(3f, 3f))
                    drawRect(Color(0xFF37474F), Offset(bearX - 18f, nearSidewalkY - 13f), Size(14f, 6f))
                    drawCircle(Color(0xFF0A0C10), 4.5f, Offset(bearX - 14f, nearSidewalkY))
                    drawCircle(Color(0xFF0A0C10), 4.5f, Offset(bearX + 14f, nearSidewalkY))
                    val barCol = if ((timeSec * 9f).toInt() % 2 == 0) Color(0xFF2979FF) else Color(0xFFFF1744)
                    drawRect(barCol, Offset(bearX - 6f, nearSidewalkY - 19f), Size(12f, 3f))
                }

                // Orange traffic cones + metal police barricade + yellow POLICE LINE caution tape across ALL windows
                val tapeY = propGroundY - 18f
                val conePositions = listOf(0.11f, 0.25f, 0.37f, 0.51f, 0.63f, 0.77f)
                conePositions.forEach { cf ->
                    val cx = worldW * cf
                    drawRect(Color(0xFF1A1D24), Offset(cx - 5f, propGroundY - 2f), Size(10f, 2.5f))
                    val cone = Path().apply {
                        moveTo(cx - 4f, propGroundY - 2f)
                        lineTo(cx - 1.5f, tapeY - 4f)
                        lineTo(cx + 1.5f, tapeY - 4f)
                        lineTo(cx + 4f, propGroundY - 2f)
                        close()
                    }
                    drawPath(cone, Color(0xFFFF6D00))
                    drawRect(Color.White, Offset(cx - 2.3f, tapeY + 4f), Size(4.6f, 2f))
                }
                // Yellow POLICE LINE tape spanning between cones
                drawRect(Color(0xFFFFEA00).copy(alpha = 0.92f), Offset(0f, tapeY), Size(worldW, 4.5f))
                var stripeX = 0f
                while (stripeX < worldW) {
                    drawLine(Color(0xFF121318), Offset(stripeX, tapeY), Offset(stripeX + 4f, tapeY + 4.5f), strokeWidth = 1.6f)
                    stripeX += 11f
                }

                // Sputtering red/amber road flares & yellow evidence markers on asphalt/curb
                listOf(0.415f, 0.495f, 0.695f).forEachIndexed { fIdx, ff ->
                    val fx = worldW * ff
                    val fy = nearSidewalkY + 2f
                    val spark = 0.65f + 0.35f * sin(timeSec * 14f + fIdx * 2f)
                    drawRect(Color(0xFF880E4F), Offset(fx - 3f, fy - 1.5f), Size(6f, 2.5f))
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFFF5252).copy(alpha = 0.75f * spark), Color(0xFFFFAB00).copy(alpha = 0.28f), Color.Transparent), Offset(fx - 3f, fy - 1f), 14f),
                        radius = 14f,
                        center = Offset(fx - 3f, fy - 1f),
                    )
                    drawCircle(Color(0xFFFFF59D), 2f, Offset(fx - 3f, fy - 1f))
                }
                // Yellow A-frame evidence markers near arrest
                listOf(0.425f, 0.475f).forEach { ef ->
                    val ex = worldW * ef
                    drawRect(Color(0xFFFFD600), Offset(ex - 2.5f, propGroundY - 5f), Size(5f, 5f))
                }
            } else if (hasActiveEvent) {
                // Subtle orange cone + flare for minor event/weather
                val cx = worldW * 0.42f
                drawRect(Color(0xFFFF6D00), Offset(cx - 3f, propGroundY - 9f), Size(6f, 9f))
            }

            // Scattered glass shards on sidewalk below damaged windows
            if (windowCondition < 85.0) {
                allCracks.filter { it.first == slot.index }.forEach { (_, nx, _) ->
                    val gx = r.left + r.width * nx
                    for (g in -2..2) {
                        drawRect(Color(0xFFE0F7FA).copy(alpha = 0.75f), Offset(gx + g * 5f, propGroundY - 2f), Size(3f, 2f))
                    }
                }
            }

            // Animated Brick & Rock Throw FX hitting the exact struck window!
            if (hitAgeMs in 0L..2200L && lastImpactSpot.first == slot.index) {
                val p = (hitAgeMs.toFloat() / 2200f).coerceIn(0f, 1f)
                val impactX = r.left + r.width * lastImpactSpot.second
                val impactY = r.top + r.height * lastImpactSpot.third
                if (p < 0.36f) {
                    val flyP = p / 0.36f
                    val bx = (r.left + r.width * 0.45f) + (impactX - (r.left + r.width * 0.45f)) * flyP
                    val by = (propGroundY - 18f) + (impactY - (propGroundY - 18f)) * flyP - sin(flyP * PI.toFloat()) * 14f
                    rotate(degrees = flyP * 520f, pivot = Offset(bx, by)) {
                        drawRoundRect(Color(0xFFB71C1C), Offset(bx - 7f, by - 4f), Size(14f, 8f), CornerRadius(2f, 2f))
                        drawRoundRect(Color(0xFF4E1A1A), Offset(bx - 7f, by - 4f), Size(14f, 8f), CornerRadius(2f, 2f), style = Stroke(width = 1.4f))
                    }
                } else {
                    val shardP = ((p - 0.36f) / 0.64f).coerceIn(0f, 1f)
                    val alpha = (1f - shardP).coerceIn(0f, 1f)
                    for (i in 0..7) {
                        val ang = i * (PI / 4.0)
                        val dist = 5f + shardP * 32f
                        val sx = impactX + (cos(ang) * dist).toFloat()
                        val sy = impactY + (sin(ang) * dist).toFloat() + shardP * shardP * 20f
                        drawLine(Color(0xFFE0F7FA).copy(alpha = alpha), Offset(sx - 2.5f, sy - 2.5f), Offset(sx + 3f, sy + 2f), strokeWidth = 2f)
                    }
                }
            }

            // Outside Weather Effects (strictly outside window air)
            when (weather) {
                WeatherType.RAIN, WeatherType.STORM -> {
                    val isStorm = weather == WeatherType.STORM
                    val count = if (isStorm) 24 else 14
                    val speedX = if (isStorm) 175f else 110f
                    val speedY = if (isStorm) 420f else 280f
                    for (i in 0 until count) {
                        val rx = r.left + ((i * 29f + timeSec * speedX) % r.width)
                        val ry = r.top + ((i * 23f + timeSec * speedY) % r.height)
                        drawLine(
                            color = Color(0xFF81D4FA).copy(alpha = if (isStorm) 0.78f else 0.65f),
                            start = Offset(rx, ry),
                            end = Offset(rx - (if (isStorm) 7f else 3.5f), ry + (if (isStorm) 14f else 10f)),
                            strokeWidth = if (isStorm) 2f else 1.5f,
                        )
                    }
                }
                WeatherType.SMOG -> {
                    for (band in 0..2) {
                        val bandX = r.left + ((band * 60f + timeSec * (14f + band * 5f)) % (r.width + 80f)) - 60f
                        val bandY = r.top + r.height * (0.16f + band * 0.22f)
                        drawRoundRect(Color(0xFFB38B59).copy(alpha = 0.30f), Offset(bandX, bandY), Size(95f, 18f), CornerRadius(9f, 9f))
                    }
                }
                else -> Unit
            }

            // Multiple Persistent Holes & Spiderweb Cracks on this Window Pane
            val spotsOnThisWindow = allCracks.filter { it.first == slot.index }
            spotsOnThisWindow.forEachIndexed { idx, (_, nx, ny) ->
                val ix = r.left + r.width * nx
                val iy = r.top + r.height * ny
                val crackRays = listOf(
                    Offset(-24f, -18f),
                    Offset(22f, -20f),
                    Offset(28f, 10f),
                    Offset(12f, 28f),
                    Offset(-18f, 24f),
                    Offset(-30f, 4f),
                )
                crackRays.forEach { d ->
                    drawLine(Color(0xFFE0F7FA).copy(alpha = 0.85f), Offset(ix, iy), Offset(ix + d.x, iy + d.y), strokeWidth = 1.6f)
                }
                // Show jagged breach hole when damaged or on multi-hit spots
                if (windowCondition < 80.0 || idx < spotsOnThisWindow.size) {
                    val hole = Path().apply {
                        moveTo(ix - 9f, iy - 7f)
                        lineTo(ix + 5f, iy - 10f)
                        lineTo(ix + 12f, iy - 1f)
                        lineTo(ix + 7f, iy + 11f)
                        lineTo(ix - 8f, iy + 9f)
                        close()
                    }
                    drawPath(hole, Color(0xFF090D14).copy(alpha = 0.72f))
                    drawPath(hole, Color(0xFFB2EBF2), style = Stroke(width = 1.8f))
                    // Duct tape strip over jagged corner
                    drawRect(Color(0xFF90A4AE).copy(alpha = 0.82f), Offset(ix - 16f, iy - 13f), Size(14f, 4f))
                }
            }

            // Reinforced laminated security glass tint & diamond armor mesh
            if (windowReinforcedGlass) {
                drawRect(Color(0xFF4DD0E1).copy(alpha = 0.09f), Offset(r.left, r.top), r.size)
                val step = 20f
                var gx = r.left - r.height
                while (gx < r.right + r.height) {
                    drawLine(
                        Color(0xFFB2EBF2).copy(alpha = 0.16f),
                        Offset(gx, r.top),
                        Offset(gx + r.height, r.bottom),
                        strokeWidth = 1f,
                    )
                    drawLine(
                        Color(0xFFB2EBF2).copy(alpha = 0.16f),
                        Offset(gx + r.height, r.top),
                        Offset(gx, r.bottom),
                        strokeWidth = 1f,
                    )
                    gx += step
                }
                // Corner steel glass clamps
                listOf(
                    Offset(r.left + 6f, r.top + 6f),
                    Offset(r.right - 6f, r.top + 6f),
                    Offset(r.left + 6f, r.bottom - 6f),
                    Offset(r.right - 6f, r.bottom - 6f),
                ).forEach { corner ->
                    drawCircle(Color(0xFF90A4AE), 3.2f, corner)
                    drawCircle(Color(0xFF263238), 1.4f, corner)
                }
            }

            // Subtle glass sheen reflections
            drawLine(Color.White.copy(alpha = 0.11f), Offset(r.left + 12f, r.bottom - 14f), Offset(r.left + r.width * 0.42f, r.top + 10f), strokeWidth = 5f)
            drawLine(Color.White.copy(alpha = 0.06f), Offset(r.left + 26f, r.bottom - 14f), Offset(r.left + r.width * 0.54f, r.top + 10f), strokeWidth = 2.5f)
        }

        // Heavy wrought-iron security bars mounted inside the recess
        if (windowBarsInstalled) {
            val barColor = Color(0xFF1A2029)
            val barHi = Color(0xFF64748B).copy(alpha = 0.55f)
            listOf(0.28f, 0.72f).forEach { yFrac ->
                val by = r.top + r.height * yFrac
                drawLine(barColor, Offset(r.left - 2f, by), Offset(r.right + 2f, by), strokeWidth = 4.6f)
                drawLine(barHi, Offset(r.left, by - 1f), Offset(r.right, by - 1f), strokeWidth = 1.2f)
            }
            for (b in 1..4) {
                val bx = r.left + r.width * (b / 5f)
                drawLine(barColor, Offset(bx, r.top), Offset(bx, r.bottom), strokeWidth = 5.4f)
                drawLine(barHi, Offset(bx - 1f, r.top), Offset(bx - 1f, r.bottom), strokeWidth = 1.3f)
            }
        }

        // Double-Hung Apartment Window Casing, Sash Mullions, Latch & Interior Oak Sill
        val railY = r.top + r.height * 0.48f
        drawRect(Color(0xFF3D342D), Offset(r.left, r.top), r.size, style = Stroke(width = 6.5f))
        drawRect(Color(0xFF231D19), Offset(r.left + 3f, r.top + 3f), Size(r.width - 6f, r.height - 6f), style = Stroke(width = 1.6f))
        // Upper & lower sash vertical muntin
        drawLine(Color(0xFF2A2420), Offset(r.center.x, r.top), Offset(r.center.x, r.bottom), strokeWidth = 3f)
        // Double-hung meeting rail + brass sash lock
        drawRect(Color(0xFF3A312A), Offset(r.left + 2f, railY - 3f), Size(r.width - 4f, 6f))
        drawLine(Color(0xFF1A1613), Offset(r.left + 2f, railY + 3f), Offset(r.right - 2f, railY + 3f), strokeWidth = 1.4f)
        drawRect(Color(0xFFD4A03C), Offset(r.center.x - 5f, railY - 2f), Size(10f, 4f))
        // Deep oak interior sill & trim apron
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF635244), Color(0xFF3A3028)), startY = r.bottom, endY = r.bottom + 10f),
            topLeft = Offset(r.left - 9f, r.bottom),
            size = Size(r.width + 18f, 10f),
        )
        drawRect(
            color = Color(0xFF2D241E),
            topLeft = Offset(r.left - 5f, r.bottom + 10f),
            size = Size(r.width + 10f, 5f),
        )
    }
}

private fun DrawScope.drawStreetArrestScene(
    centerX: Float,
    groundY: Float,
    timeSec: Float,
) {
    val cuffMotion = sin(timeSec * 5.2f) * 2.2f
    // Suspect kneeling / hunched with cuffed hands behind back
    val sx = centerX - 10f
    drawOval(Color.Black.copy(alpha = 0.35f), Offset(sx - 8f, groundY - 2f), Size(16f, 4f))
    // Bent legs
    drawLine(Color(0xFF263238), Offset(sx - 3f, groundY - 10f), Offset(sx + 2f, groundY), strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(Color(0xFF263238), Offset(sx + 3f, groundY - 12f), Offset(sx + 7f, groundY), strokeWidth = 4.2f, cap = StrokeCap.Round)
    // Leaned red/burgundy hoodie torso
    drawRoundRect(Color(0xFF8E24AA), Offset(sx - 6f, groundY - 26f), Size(12f, 16f), CornerRadius(3f, 3f))
    // Hands behind back + shiny silver handcuffs
    drawCircle(Color(0xFFE0E0E0), 2f, Offset(sx + 6f, groundY - 17f))
    drawCircle(Color(0xFFE0E0E0), 2f, Offset(sx + 9f, groundY - 16f))
    drawCircle(Color(0xFFC6986F), 9.6f, Offset(sx - 1f, groundY - 34f))

    // Arresting LAPD Officer leaning in putting cuffs on
    val ox = centerX + 10f
    drawOval(Color.Black.copy(alpha = 0.36f), Offset(ox - 7f, groundY - 2f), Size(14f, 4f))
    val navy = Color(0xFF142038)
    drawLine(navy, Offset(ox - 2.5f, groundY - 18f), Offset(ox - 4f, groundY), strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(navy, Offset(ox + 2.5f, groundY - 18f), Offset(ox + 4f, groundY), strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawRoundRect(navy, Offset(ox - 6.5f, groundY - 36f), Size(13f, 18f), CornerRadius(3f, 3f))
    // Gold badge + duty belt
    drawCircle(Color(0xFFFFD54F), 1.6f, Offset(ox - 2.5f, groundY - 31f))
    drawRect(Color(0xFF0D1016), Offset(ox - 6.5f, groundY - 21f), Size(13f, 2.5f))
    // Officer arm reaching toward suspect cuffs
    drawLine(navy, Offset(ox - 4f, groundY - 31f), Offset(sx + 7f, groundY - 18f + cuffMotion), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawCircle(Color(0xFFDAB08E), 10f, Offset(ox, groundY - 44f))
    drawRoundRect(navy, Offset(ox - 9f, groundY - 52f), Size(18f, 7f), CornerRadius(3f, 3f))

    // Second covering officer standing to the right with notepad / flashlight
    val o2x = centerX + 27f
    drawStreetCop(x = o2x, groundY = groundY, timeSec = timeSec * 0.1f)
}

private fun DrawScope.drawMetroBusOutside(x: Float, y: Float, timeSec: Float) {
    drawOval(Color.Black.copy(alpha = 0.42f), Offset(x - 24f, y + 6f), Size(48f, 5f))
    drawRoundRect(Color(0xFFE0E5EB), Offset(x - 23f, y - 10f), Size(46f, 16f), CornerRadius(2f, 2f))
    drawRect(Color(0xFFFF6D00), Offset(x - 23f, y - 1f), Size(46f, 4f))
    for (w in 0..3) {
        drawRect(Color(0xFF263238), Offset(x - 19f + w * 9.5f, y - 7.5f), Size(7f, 4.5f))
    }
    drawRect(Color(0xFFFFB300), Offset(x + 15f, y - 8f), Size(6f, 2.5f))
    drawCircle(Color(0xFF111318), 3.2f, Offset(x - 14f, y + 6f))
    drawCircle(Color(0xFF111318), 3.2f, Offset(x + 14f, y + 6f))
    drawCircle(Color(0xFFFFF59D), 2f, Offset(x + 23f, y + 2f))
}

private fun DrawScope.drawStreetMotorcycle(x: Float, y: Float) {
    drawOval(Color.Black.copy(alpha = 0.40f), Offset(x - 10f, y + 4f), Size(20f, 4f))
    drawCircle(Color(0xFF111318), 3.2f, Offset(x - 6f, y + 3f))
    drawCircle(Color(0xFF111318), 3.2f, Offset(x + 6f, y + 3f))
    drawLine(Color(0xFF29B6F6), Offset(x - 6f, y + 1f), Offset(x + 6f, y), strokeWidth = 3.5f, cap = StrokeCap.Round)
    drawCircle(Color(0xFF1A1D24), 3.5f, Offset(x - 1f, y - 6f))
    drawCircle(Color(0xFFFFF9C4), 2.2f, Offset(x - 9f, y - 1f))
}

private fun DrawScope.drawWindowStreetCar(
    x: Float,
    y: Float,
    goingRight: Boolean,
    bodyColor: Color,
    isPoliceCruiser: Boolean = false,
    timeSec: Float = 0f,
) {
    drawOval(Color.Black.copy(alpha = 0.45f), Offset(x - 16f, y + 6f), Size(32f, 5f))
    drawRoundRect(bodyColor, Offset(x - 15f, y - 5f), Size(30f, 10f), CornerRadius(3f, 3f))
    if (isPoliceCruiser) {
        drawRect(Color.White, Offset(x - 5f, y - 5f), Size(10f, 10f))
        val lightbarCol = if ((timeSec * 8f).toInt() % 2 == 0) Color(0xFFFF1744) else Color(0xFF2979FF)
        drawRect(lightbarCol, Offset(x - 3f, y - 10.5f), Size(6f, 2.5f))
    }
    drawRoundRect(Color(0xFF90CAF9).copy(alpha = 0.72f), Offset(x - 8f, y - 9f), Size(16f, 5f), CornerRadius(2f, 2f))
    drawCircle(Color(0xFF111318), 3.2f, Offset(x - 9f, y + 5f))
    drawCircle(Color(0xFF111318), 3.2f, Offset(x + 9f, y + 5f))
    if (goingRight) {
        drawCircle(Color(0xFFFFF59D), 2f, Offset(x + 15f, y))
        drawCircle(Color(0xFFFF1744), 1.8f, Offset(x - 15f, y))
    } else {
        drawCircle(Color(0xFFFFF59D), 2f, Offset(x - 15f, y))
        drawCircle(Color(0xFFFF1744), 1.8f, Offset(x + 15f, y))
    }
}

private fun DrawScope.drawBuildingFireAndSmoke(
    bx: Float,
    roofY: Float,
    intensity: Float,
    timeSec: Float,
) {
    if (intensity <= 0.02f) return
    val flicker = 0.85f + 0.15f * sin(timeSec * 17f)
    val glowR = (26f + 22f * intensity) * flicker
    // Warm firelight wash on roof & sky
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                Color(0xFFFF6D00).copy(alpha = 0.55f * intensity),
                Color(0xFFFF1744).copy(alpha = 0.25f * intensity),
                Color.Transparent,
            ),
            center = Offset(bx, roofY - 6f),
            radius = glowR,
        ),
        radius = glowR,
        center = Offset(bx, roofY - 6f),
    )

    // Rising dark smoke plumes drifting upward
    for (s in 0..5) {
        val life = ((timeSec * 0.65f + s * 0.17f) % 1f)
        val driftX = sin(timeSec * 2.2f + s * 1.4f) * (6f + life * 10f) - life * 8f
        val sy = roofY - 8f - life * (34f + 22f * intensity)
        val sr = (5f + life * 11f) * (0.6f + 0.4f * intensity)
        val alpha = ((1f - life) * 0.55f * (0.4f + 0.6f * intensity)).coerceIn(0f, 0.65f)
        drawCircle(Color(0xFF263238).copy(alpha = alpha), sr, Offset(bx + driftX, sy))
    }

    // Flickering multi-tongue flames on roof & upper windows
    for (f in -2..2) {
        val fx = bx + f * 7.5f
        val fh = (10f + (2 - abs(f)) * 5.5f) * intensity * (0.8f + 0.25f * sin(timeSec * 19f + f * 1.8f))
        val outerFlame = Path().apply {
            moveTo(fx - 5.5f, roofY + 6f)
            lineTo(fx - 1f + sin(timeSec * 14f + f) * 2.5f, roofY - fh)
            lineTo(fx + 5.5f, roofY + 6f)
            close()
        }
        drawPath(outerFlame, if (f % 2 == 0) Color(0xFFFF3D00) else Color(0xFFFF6D00))
        val innerFlame = Path().apply {
            moveTo(fx - 2.8f, roofY + 5f)
            lineTo(fx + sin(timeSec * 18f + f) * 1.5f, roofY - fh * 0.58f)
            lineTo(fx + 2.8f, roofY + 5f)
            close()
        }
        drawPath(innerFlame, Color(0xFFFFEA00))
    }
}

private fun DrawScope.drawFoodTruckOutside(
    x: Float,
    y: Float,
    timeSec: Float,
    textMeasurer: TextMeasurer,
    textCache: CanvasTextCache? = null,
) {
    // Shadow
    drawOval(Color.Black.copy(alpha = 0.45f), Offset(x - 32f, y + 6f), Size(64f, 6f))
    // Truck body
    drawRoundRect(Color(0xFFFFF8E1), Offset(x - 30f, y - 16f), Size(54f, 22f), CornerRadius(3f, 3f))
    drawRoundRect(Color(0xFFE65100), Offset(x + 14f, y - 10f), Size(14f, 16f), CornerRadius(3f, 3f))
    drawRect(Color(0xFF90CAF9).copy(alpha = 0.78f), Offset(x + 17f, y - 8f), Size(8f, 6f))
    // Red & yellow taco/hotdog stripe
    drawRect(Color(0xFFD32F2F), Offset(x - 30f, y - 2f), Size(44f, 4f))
    drawRect(Color(0xFFFFB300), Offset(x - 30f, y + 2f), Size(44f, 2f))

    // Serving counter window + vendor silhouette inside
    drawRect(Color(0xFF1E293B), Offset(x - 22f, y - 12f), Size(28f, 9f))
    drawCircle(Color(0xFFC6986F), 3.6f, Offset(x - 8f, y - 7f))
    drawRoundRect(Color(0xFFFFFFFF), Offset(x - 12f, y - 10.5f), Size(8f, 3f), CornerRadius(1f, 1f))
    // Awning flap with warm string bulbs
    val awning = Path().apply {
        moveTo(x - 24f, y - 13f)
        lineTo(x + 8f, y - 13f)
        lineTo(x + 11f, y - 9f)
        lineTo(x - 26f, y - 9f)
        close()
    }
    drawPath(awning, Color(0xFFFF6D00))
    for (b in 0..3) {
        val bulbOn = ((timeSec * 3f).toInt() + b) % 2 == 0
        drawCircle(if (bulbOn) Color(0xFFFFEA00) else Color(0xFFFFAB40), 1.6f, Offset(x - 20f + b * 8f, y - 9f))
    }
    // Roof TACOS sign
    textCache?.measure(textMeasurer, "TACOS", 5.5f, true, Color(0xFFFFEA00))?.let { lbl ->
        val lx = x - 8f - lbl.size.width * 0.5f
        val ly = y - 24f
        drawRoundRect(Color(0xFFB71C1C), Offset(lx - 3f, ly - 1f), Size(lbl.size.width + 6f, lbl.size.height + 2f), CornerRadius(2f, 2f))
        drawText(lbl, color = Color(0xFFFFEA00), topLeft = Offset(lx, ly))
    }
    // Grill smoke rising from roof vent
    for (g in 0..2) {
        val life = ((timeSec * 0.8f + g * 0.33f) % 1f)
        drawCircle(Color(0xFFE2E8F0).copy(alpha = (1f - life) * 0.35f), 2.5f + life * 4f, Offset(x - 16f + sin(timeSec * 2f + g) * 3f, y - 18f - life * 16f))
    }
    // Wheels
    drawCircle(Color(0xFF111318), 3.6f, Offset(x - 18f, y + 6f))
    drawCircle(Color(0xFF111318), 3.6f, Offset(x + 16f, y + 6f))
}

private fun DrawScope.drawWreckedCarOutside(
    x: Float,
    y: Float,
    timeSec: Float,
) {
    drawOval(Color.Black.copy(alpha = 0.50f), Offset(x - 18f, y + 5f), Size(36f, 5f))
    rotate(degrees = -9f, pivot = Offset(x, y)) {
        // Crushed frame
        drawRoundRect(Color(0xFF37474F), Offset(x - 16f, y - 5f), Size(32f, 10f), CornerRadius(2f, 2f))
        // Popped bent hood & cracked windshield
        drawLine(Color(0xFF546E7A), Offset(x - 16f, y - 4f), Offset(x - 9f, y - 10f), strokeWidth = 3f)
        drawRoundRect(Color(0xFF607D8B).copy(alpha = 0.6f), Offset(x - 7f, y - 9f), Size(15f, 5f), CornerRadius(1.5f, 1.5f))
        drawCircle(Color(0xFF111318), 3.4f, Offset(x - 10f, y + 5f))
        drawCircle(Color(0xFF111318), 3.0f, Offset(x + 10f, y + 6f))
        // Blinking amber hazard lights
        if ((timeSec * 3.5f).toInt() % 2 == 0) {
            drawCircle(Color(0xFFFFAB00), 2.8f, Offset(x - 15f, y - 1f))
            drawCircle(Color(0xFFFFAB00), 2.8f, Offset(x + 15f, y - 1f))
        }
    }
    // Engine radiator smoke rising
    for (s in 0..3) {
        val life = ((timeSec * 0.9f + s * 0.25f) % 1f)
        drawCircle(
            Color(0xFFCFD8DC).copy(alpha = (1f - life) * 0.55f),
            3f + life * 6.5f,
            Offset(x - 12f + sin(timeSec * 3f + s) * 4f, y - 10f - life * 22f),
        )
    }
}

private fun DrawScope.drawTowTruckOutside(
    x: Float,
    y: Float,
    hooked: Boolean,
    timeSec: Float,
) {
    drawOval(Color.Black.copy(alpha = 0.45f), Offset(x - 22f, y + 6f), Size(44f, 5f))
    // Flatbed & heavy amber tow chassis facing left toward wreck
    drawRoundRect(Color(0xFFFFB300), Offset(x - 20f, y - 8f), Size(18f, 14f), CornerRadius(3f, 3f))
    drawRect(Color(0xFF90CAF9).copy(alpha = 0.8f), Offset(x - 18f, y - 6f), Size(8f, 5f))
    drawRoundRect(Color(0xFF263238), Offset(x - 2f, y - 2f), Size(22f, 8f), CornerRadius(2f, 2f))
    // Angled crane boom
    drawLine(Color(0xFFFF8F00), Offset(x + 2f, y - 2f), Offset(x + 21f, y - 16f), strokeWidth = 3.5f, cap = StrokeCap.Round)
    // Cable & hook
    if (hooked) {
        drawLine(Color(0xFFCFD8DC), Offset(x + 21f, y - 16f), Offset(x + 28f, y - 2f), strokeWidth = 1.8f)
    } else {
        drawLine(Color(0xFFCFD8DC), Offset(x + 21f, y - 16f), Offset(x + 21f, y - 6f), strokeWidth = 1.6f)
    }
    // Flashing amber beacon on cab roof
    val beacon = if ((timeSec * 7f).toInt() % 2 == 0) Color(0xFFFFEA00) else Color(0xFFFF6D00)
    drawCircle(beacon, 2.8f, Offset(x - 11f, y - 10f))
    drawCircle(Color(0xFF111318), 3.6f, Offset(x - 13f, y + 6f))
    drawCircle(Color(0xFF111318), 3.6f, Offset(x + 12f, y + 6f))
}

private fun DrawScope.drawRescueAmbulanceOutside(
    x: Float,
    y: Float,
    stretcherDeployed: Boolean,
    timeSec: Float,
) {
    drawOval(Color.Black.copy(alpha = 0.45f), Offset(x - 24f, y + 6f), Size(48f, 5f))
    // LAFD Rescue Ambulance white box + cab facing left
    drawRoundRect(Color(0xFFF8FAFC), Offset(x - 12f, y - 14f), Size(34f, 20f), CornerRadius(2.5f, 2.5f))
    drawRoundRect(Color(0xFFF8FAFC), Offset(x - 24f, y - 8f), Size(14f, 14f), CornerRadius(2.5f, 2.5f))
    drawRect(Color(0xFFD50000), Offset(x - 24f, y - 1f), Size(46f, 4f))
    drawRect(Color(0xFF64B5F6).copy(alpha = 0.8f), Offset(x - 22f, y - 6f), Size(7f, 4.5f))
    // Star/Cross emblem on side box
    drawRect(Color(0xFFD50000), Offset(x + 3f, y - 11f), Size(3f, 8f))
    drawRect(Color(0xFFD50000), Offset(x + 0.5f, y - 8.5f), Size(8f, 3f))
    // Red/White strobe bar
    val strobe = if ((timeSec * 10f).toInt() % 2 == 0) Color(0xFFFF1744) else Color.White
    drawRect(strobe, Offset(x - 14f, y - 16.5f), Size(10f, 2.5f))
    drawCircle(Color(0xFF111318), 3.5f, Offset(x - 15f, y + 6f))
    drawCircle(Color(0xFF111318), 3.5f, Offset(x + 14f, y + 6f))

    // Deployed gurney/stretcher + paramedic attending injured person
    if (stretcherDeployed) {
        val sx = x - 34f
        // Stretcher frame & orange trauma blanket
        drawLine(Color(0xFFCFD8DC), Offset(sx - 8f, y + 2f), Offset(sx + 8f, y + 2f), strokeWidth = 2.2f)
        drawLine(Color(0xFF90A4AE), Offset(sx - 5f, y + 2f), Offset(sx - 6f, y + 7f), strokeWidth = 1.6f)
        drawLine(Color(0xFF90A4AE), Offset(sx + 5f, y + 2f), Offset(sx + 6f, y + 7f), strokeWidth = 1.6f)
        drawRoundRect(Color(0xFFFF6D00), Offset(sx - 7f, y - 2f), Size(14f, 4f), CornerRadius(1.5f, 1.5f))
        // Medic leaning over stretcher
        val mx = sx - 12f
        drawRoundRect(Color(0xFF1E3A8A), Offset(mx - 4f, y - 16f), Size(8f, 16f), CornerRadius(2f, 2f))
        drawCircle(Color(0xFFDAB08E), 4.5f, Offset(mx, y - 20f))
    }
}

private fun DrawScope.drawLafdFireEngineAndStream(
    x: Float,
    y: Float,
    targetRoofX: Float,
    targetRoofY: Float,
    waterActive: Boolean,
    timeSec: Float,
) {
    drawOval(Color.Black.copy(alpha = 0.48f), Offset(x - 28f, y + 6f), Size(56f, 5.5f))
    // LAFD Fire Engine body (red + silver diamond plate + ladder rack)
    drawRoundRect(Color(0xFFD50000), Offset(x - 26f, y - 14f), Size(52f, 20f), CornerRadius(2.5f, 2.5f))
    drawRect(Color(0xFFCFD8DC), Offset(x - 6f, y - 12f), Size(14f, 12f))
    drawRect(Color(0xFF90CAF9).copy(alpha = 0.85f), Offset(x + 15f, y - 11f), Size(8f, 6f))
    // Silver extension ladder on roof rack
    drawLine(Color(0xFFE0E0E0), Offset(x - 24f, y - 16f), Offset(x + 18f, y - 16f), strokeWidth = 2.5f)
    // Bright alternating Red/Amber emergency strobes
    val fireStrobe = if ((timeSec * 11f).toInt() % 2 == 0) Color(0xFFFF1744) else Color(0xFFFFEA00)
    drawRect(fireStrobe, Offset(x + 8f, y - 17f), Size(8f, 3f))
    drawCircle(Color(0xFF111318), 3.8f, Offset(x - 16f, y + 6f))
    drawCircle(Color(0xFF111318), 3.8f, Offset(x + 16f, y + 6f))

    // Pressurized Water Cannon Arc hitting building fire!
    if (waterActive) {
        val originX = x - 2f
        val originY = y - 17f
        val midX = (originX + targetRoofX) * 0.5f
        val midY = minOf(originY, targetRoofY) - 18f + sin(timeSec * 15f) * 2.5f
        val waterArc = Path().apply {
            moveTo(originX, originY)
            quadraticTo(midX, midY, targetRoofX, targetRoofY)
        }
        drawPath(waterArc, Color(0xFF38BDF8).copy(alpha = 0.82f), style = Stroke(width = 4.2f, cap = StrokeCap.Round))
        drawPath(waterArc, Color.White.copy(alpha = 0.72f), style = Stroke(width = 1.8f, cap = StrokeCap.Round))
        // Steam & water splash bursts at impact roof
        for (w in 0..3) {
            val sx = targetRoofX + cos(timeSec * 12f + w * 1.5f) * 9f
            val sy = targetRoofY + sin(timeSec * 12f + w * 1.5f) * 6f
            drawCircle(Color(0xFFE0F7FA).copy(alpha = 0.78f), 2.8f, Offset(sx, sy))
        }
    }
}

private fun DrawScope.drawDriveByLowriderOutside(
    x: Float,
    y: Float,
    shooting: Boolean,
    timeSec: Float,
) {
    drawOval(Color.Black.copy(alpha = 0.45f), Offset(x - 18f, y + 6f), Size(36f, 5f))
    // Candy deep purple / burgundy lowrider
    drawRoundRect(Color(0xFF6A1B9A), Offset(x - 17f, y - 5f), Size(34f, 10f), CornerRadius(3f, 3f))
    drawRect(Color(0xFFCE93D8), Offset(x - 15f, y - 1f), Size(30f, 2f))
    drawRoundRect(Color(0xFF111827).copy(alpha = 0.88f), Offset(x - 9f, y - 9.5f), Size(17f, 5f), CornerRadius(2f, 2f))
    // Chrome/Gold wire wheels
    drawCircle(Color(0xFF111318), 3.4f, Offset(x - 10f, y + 5f))
    drawCircle(Color(0xFFFFD54F), 1.6f, Offset(x - 10f, y + 5f))
    drawCircle(Color(0xFF111318), 3.4f, Offset(x + 10f, y + 5f))
    drawCircle(Color(0xFFFFD54F), 1.6f, Offset(x + 10f, y + 5f))
    drawCircle(Color(0xFFFFF59D), 2f, Offset(x + 17f, y))
    drawCircle(Color(0xFFFF1744), 1.8f, Offset(x - 17f, y))

    // Muzzle flash bursts during drive-by
    if (shooting && (timeSec * 16f).toInt() % 3 != 0) {
        val mx = x - 1f
        val my = y - 10f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White, Color(0xFFFFEA00), Color(0xFFFF6D00).copy(alpha = 0.65f), Color.Transparent),
                center = Offset(mx, my),
                radius = 12f,
            ),
            radius = 12f,
            center = Offset(mx, my),
        )
    }
}

private fun DrawScope.drawLakersCelebrationConvoyOutside(
    x: Float,
    y: Float,
    timeSec: Float,
    textMeasurer: TextMeasurer,
    textCache: CanvasTextCache? = null,
) {
    val hydro = abs(sin(timeSec * 6f)) * 2.5f
    val carY = y - hydro
    drawOval(Color.Black.copy(alpha = 0.45f), Offset(x - 20f, y + 6f), Size(40f, 5f))
    // Lakers Purple & Gold Championship Convertible Lowrider
    drawRoundRect(Color(0xFF552583), Offset(x - 19f, carY - 5f), Size(38f, 10f), CornerRadius(3f, 3f))
    drawRect(Color(0xFFFDB927), Offset(x - 17f, carY - 1f), Size(34f, 2.5f))
    drawCircle(Color(0xFF111318), 3.5f, Offset(x - 11f, carY + 5f))
    drawCircle(Color(0xFFFDB927), 1.7f, Offset(x - 11f, carY + 5f))
    drawCircle(Color(0xFF111318), 3.5f, Offset(x + 11f, carY + 5f))
    drawCircle(Color(0xFFFDB927), 1.7f, Offset(x + 11f, carY + 5f))
    // Fan standing & waving Purple/Gold flag
    drawCircle(Color(0xFFC6986F), 4f, Offset(x, carY - 10f))
    val flagY = carY - 24f + sin(timeSec * 12f) * 2f
    drawLine(Color(0xFFE2E8F0), Offset(x + 4f, carY - 7f), Offset(x + 6f, flagY), strokeWidth = 1.6f)
    drawRect(Color(0xFFFDB927), Offset(x - 4f, flagY), Size(10f, 6f))
    drawRect(Color(0xFF552583), Offset(x - 4f, flagY + 3f), Size(10f, 3f))

    // Confetti & Banner pill
    for (c in 0..4) {
        val cx = x - 14f + c * 7f
        val cy = carY - 16f - abs(sin(timeSec * 8f + c)) * 8f
        drawCircle(if (c % 2 == 0) Color(0xFFFDB927) else Color(0xFF9C27B0), 1.8f, Offset(cx, cy))
    }
    textCache?.measure(textMeasurer, "LAKERS WIN!", 5.5f, true, Color(0xFFFDB927))?.let { banner ->
        val bx = x - banner.size.width * 0.5f
        val by = carY - 34f
        drawRoundRect(Color(0xFF552583).copy(alpha = 0.92f), Offset(bx - 3f, by - 1f), Size(banner.size.width + 6f, banner.size.height + 2f), CornerRadius(3f, 3f))
        drawText(banner, color = Color(0xFFFDB927), topLeft = Offset(bx, by))
    }
}

private fun DrawScope.drawProceduralStreetNpc(
    npc: ResolvedStreetNpc,
    timeSec: Float,
) {
    val def = npc.def
    val x = npc.x
    val groundY = npc.groundY
    val crouch = npc.crouchScale
    val walkSwing = if (npc.walking) sin(timeSec * 8.5f + def.phaseOffset) * 5.2f else 0f
    val bob = if (npc.walking) abs(sin(timeSec * 8.5f + def.phaseOffset)) * 2f else 0f

    drawOval(Color.Black.copy(alpha = 0.34f), Offset(x - 7f, groundY - 2f), Size(14f, 4f))
    val legH = 17f * crouch
    val torsoH = 16f * crouch
    val torsoTop = groundY - legH - torsoH - bob

    // Legs
    drawLine(def.pantsColor, Offset(x - 2.5f, groundY - legH - bob), Offset(x - 2.5f + walkSwing, groundY), strokeWidth = 3.8f, cap = StrokeCap.Round)
    drawLine(def.pantsColor, Offset(x + 2.5f, groundY - legH - bob), Offset(x + 2.5f - walkSwing, groundY), strokeWidth = 3.8f, cap = StrokeCap.Round)

    // Backpack if equipped
    if (def.hasBackpack) {
        drawRoundRect(Color(0xFF1F2937), Offset(x - 8f, torsoTop + 2f), Size(4f, torsoH * 0.75f), CornerRadius(1.5f, 1.5f))
    }

    // Shirt / Lakers or Dodgers Jersey
    drawRoundRect(def.shirtColor, Offset(x - 6f, torsoTop), Size(12f, torsoH), CornerRadius(3f, 3f))
    when (def.teamJersey) {
        StreetTeamJersey.LAKERS -> {
            val stripeCol = if (def.shirtColor == Color(0xFF552583)) Color(0xFFFDB927) else Color(0xFF552583)
            drawRect(stripeCol, Offset(x - 6f, torsoTop + torsoH * 0.35f), Size(12f, 3.2f))
        }
        StreetTeamJersey.DODGERS -> {
            val trimCol = if (def.shirtColor == Color(0xFF005A9C)) Color.White else Color(0xFF005A9C)
            drawRect(trimCol, Offset(x - 6f, torsoTop + torsoH * 0.35f), Size(12f, 3.2f))
            drawCircle(Color(0xFFEF3E42), 1.4f, Offset(x - 3f, torsoTop + torsoH * 0.2f))
        }
        StreetTeamJersey.NONE -> Unit
    }

    // Dynamic reaction animations
    when {
        npc.reaction == StreetNpcReaction.BUY_FOOD -> {
            // Holding hotdog or taco from food truck!
            drawLine(def.shirtColor, Offset(x + 5f, torsoTop + 4f), Offset(x + 10f, torsoTop + 6f), strokeWidth = 3f, cap = StrokeCap.Round)
            drawRoundRect(Color(0xFFFFB300), Offset(x + 8f, torsoTop + 2f), Size(6f, 3.5f), CornerRadius(1.5f, 1.5f))
        }
        npc.holdingPhone -> {
            drawLine(def.shirtColor, Offset(x - 4f, torsoTop + 4f), Offset(x - 9f, torsoTop + 6f), strokeWidth = 3f, cap = StrokeCap.Round)
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.85f), 2.4f, Offset(x - 9f, torsoTop + 3f))
        }
        npc.armWave -> {
            val waveY = torsoTop - 10f + sin(timeSec * 10f + def.phaseOffset) * 3.5f
            drawLine(def.shirtColor, Offset(x + 5f, torsoTop + 4f), Offset(x + 10f, waveY), strokeWidth = 3f, cap = StrokeCap.Round)
            if (npc.reaction == StreetNpcReaction.CELEBRATE_LAKERS) {
                drawLine(def.shirtColor, Offset(x - 5f, torsoTop + 4f), Offset(x - 10f, waveY), strokeWidth = 3f, cap = StrokeCap.Round)
            }
        }
        else -> {
            drawLine(def.shirtColor, Offset(x - 4f, torsoTop + 4f), Offset(x - 5.5f - walkSwing * 0.6f, torsoTop + 12f), strokeWidth = 3f, cap = StrokeCap.Round)
        }
    }

    // Double-size head + optional team cap
    val headY = torsoTop - 9f
    drawCircle(def.skinColor, 9.2f, Offset(x, headY))
    def.hatColor?.let { capCol ->
        drawRoundRect(capCol, Offset(x - 8.5f, headY - 10f), Size(17f, 6f), CornerRadius(3f, 3f))
        drawRect(capCol, Offset(x + 1f, headY - 5f), Size(10f, 2.2f))
        if (def.teamJersey == StreetTeamJersey.LAKERS) {
            drawCircle(Color(0xFFFDB927), 1.8f, Offset(x, headY - 7f))
        } else if (def.teamJersey == StreetTeamJersey.DODGERS) {
            drawCircle(Color.White, 1.8f, Offset(x, headY - 7f))
        }
    }
}

private fun DrawScope.drawStreetPedestrian(
    x: Float,
    groundY: Float,
    hoodieColor: Color,
    pantsColor: Color,
    skinColor: Color,
    walking: Boolean,
    interactingTrash: Boolean,
    checkingPhone: Boolean,
    waving: Boolean,
    timeSec: Float,
) {
    val walkSwing = if (walking) sin(timeSec * 8.5f) * 5.5f else 0f
    val bob = if (walking) abs(sin(timeSec * 8.5f)) * 2f else 0f
    drawOval(Color.Black.copy(alpha = 0.35f), Offset(x - 7f, groundY - 2f), Size(14f, 4f))
    drawLine(pantsColor, Offset(x - 2.5f, groundY - 17f - bob), Offset(x - 2.5f + walkSwing, groundY), strokeWidth = 3.8f, cap = StrokeCap.Round)
    drawLine(pantsColor, Offset(x + 2.5f, groundY - 17f - bob), Offset(x + 2.5f - walkSwing, groundY), strokeWidth = 3.8f, cap = StrokeCap.Round)
    drawRoundRect(hoodieColor, Offset(x - 6f, groundY - 32f - bob), Size(12f, 16f), CornerRadius(3f, 3f))
    when {
        checkingPhone -> {
            drawLine(hoodieColor, Offset(x - 4f, groundY - 28f), Offset(x - 9f, groundY - 25f), strokeWidth = 3f, cap = StrokeCap.Round)
            drawCircle(Color(0xFF40C4FF).copy(alpha = 0.85f), 2.4f, Offset(x - 9f, groundY - 28f))
        }
        waving -> {
            val waveY = groundY - 42f + sin(timeSec * 9f) * 3f
            drawLine(hoodieColor, Offset(x + 5f, groundY - 28f), Offset(x + 10f, waveY), strokeWidth = 3f, cap = StrokeCap.Round)
        }
        else -> {
            drawLine(hoodieColor, Offset(x - 4f, groundY - 28f - bob), Offset(x - 5.5f - walkSwing * 0.6f, groundY - 19f - bob), strokeWidth = 3f, cap = StrokeCap.Round)
        }
    }
    // Double-size head for street pedestrians
    drawCircle(skinColor, 9.6f, Offset(x, groundY - 41f - bob))
}

private fun DrawScope.drawStreetCop(
    x: Float,
    groundY: Float,
    timeSec: Float,
) {
    val walkSwing = sin(timeSec * 7.8f) * 5.2f
    val bob = abs(sin(timeSec * 7.8f)) * 1.8f
    val navy = Color(0xFF142038)
    drawOval(Color.Black.copy(alpha = 0.36f), Offset(x - 7f, groundY - 2f), Size(14f, 4f))
    drawLine(navy, Offset(x - 2.5f, groundY - 17f - bob), Offset(x - 2.5f + walkSwing, groundY), strokeWidth = 4f, cap = StrokeCap.Round)
    drawLine(navy, Offset(x + 2.5f, groundY - 17f - bob), Offset(x + 2.5f - walkSwing, groundY), strokeWidth = 4f, cap = StrokeCap.Round)
    drawRoundRect(navy, Offset(x - 6.5f, groundY - 33f - bob), Size(13f, 17f), CornerRadius(3f, 3f))
    drawRect(Color(0xFF0E1117), Offset(x - 6.5f, groundY - 20f - bob), Size(13f, 2.5f))
    drawCircle(Color(0xFFFFD54F), 1.6f, Offset(x - 2f, groundY - 29f - bob))
    // Double-size head for street cop
    drawCircle(Color(0xFFDAB08E), 9.6f, Offset(x, groundY - 41.5f - bob))
    drawRoundRect(navy, Offset(x - 9f, groundY - 49.5f - bob), Size(18f, 7f), CornerRadius(3f, 3f))
    drawRect(Color(0xFF0A0D14), Offset(x - 5.5f, groundY - 44f - bob), Size(11f, 2.5f))
}

private fun DrawScope.drawStreetSwatTeam(
    leadX: Float,
    groundY: Float,
    timeSec: Float,
) {
    listOf(0f, 16f).forEachIndexed { idx, offset ->
        val x = leadX + offset
        val walkSwing = sin(timeSec * 8.4f + idx) * 4.8f
        val bob = abs(sin(timeSec * 8.4f + idx)) * 1.8f
        val tacBlack = Color(0xFF181C24)
        drawOval(Color.Black.copy(alpha = 0.38f), Offset(x - 8f, groundY - 2f), Size(16f, 4f))
        drawLine(tacBlack, Offset(x - 2.5f, groundY - 18f - bob), Offset(x - 2.5f + walkSwing, groundY), strokeWidth = 4.2f, cap = StrokeCap.Round)
        drawLine(tacBlack, Offset(x + 2.5f, groundY - 18f - bob), Offset(x + 2.5f - walkSwing, groundY), strokeWidth = 4.2f, cap = StrokeCap.Round)
        drawRoundRect(Color(0xFF232934), Offset(x - 6.8f, groundY - 34f - bob), Size(13.6f, 17f), CornerRadius(3f, 3f))
        drawRect(Color.White.copy(alpha = 0.9f), Offset(x - 4f, groundY - 29f - bob), Size(8f, 2.5f))
        // Double-size head for SWAT team
        drawCircle(Color(0xFFC6986F), 9.2f, Offset(x, groundY - 42f - bob))
        drawRoundRect(tacBlack, Offset(x - 9f, groundY - 50.5f - bob), Size(18f, 8.5f), CornerRadius(3.5f, 3.5f))
        drawRect(Color(0xFF00B0FF).copy(alpha = 0.78f), Offset(x - 7f, groundY - 43f - bob), Size(14f, 3.6f))
    }
}

private fun DrawScope.drawOutsideRunningKrappy(
    x: Float,
    groundY: Float,
    shirtColor: Color,
    pantsColor: Color,
    hatColor: Color,
    sprintPhase: Float,
    climbing: Boolean,
) {
    val stride = sin(sprintPhase) * 8.5f
    val liftL = max(0f, sin(sprintPhase)) * 5f
    val liftR = max(0f, -sin(sprintPhase)) * 5f
    val bob = abs(sin(sprintPhase)) * 2.5f
    drawOval(Color.Black.copy(alpha = 0.36f), Offset(x - 8f, groundY - 2f), Size(16f, 4f))
    if (!climbing) {
        drawCircle(Color(0xFFCFD8DC).copy(alpha = 0.45f), 2.8f, Offset(x - 10f - (stride * 0.25f), groundY - 3f))
        drawCircle(Color(0xFFCFD8DC).copy(alpha = 0.30f), 2.2f, Offset(x - 15f, groundY - 5f))
    }
    drawLine(pantsColor, Offset(x - 2f, groundY - 17f - bob), Offset(x - 3f + stride, groundY - liftL), strokeWidth = 4f, cap = StrokeCap.Round)
    drawLine(pantsColor, Offset(x + 2f, groundY - 17f - bob), Offset(x + 3f - stride, groundY - liftR), strokeWidth = 4f, cap = StrokeCap.Round)
    drawCircle(Color.White, 2.2f, Offset(x - 3f + stride, groundY - liftL))
    drawCircle(Color.White, 2.2f, Offset(x + 3f - stride, groundY - liftR))
    val lean = if (climbing) 0f else 3.2f
    drawRoundRect(shirtColor, Offset(x - 6f + lean * 0.4f, groundY - 33f - bob), Size(12.5f, 16.5f), CornerRadius(3f, 3f))
    val armSwing = if (climbing) sin(sprintPhase * 1.2f) * 6f else -stride * 0.85f
    drawLine(shirtColor, Offset(x + lean * 0.5f, groundY - 28f - bob), Offset(x + lean + armSwing, groundY - 20f - bob), strokeWidth = 3.2f, cap = StrokeCap.Round)
    val hx = x + lean
    val hy = groundY - 42f - bob
    drawCircle(Color(0xFFDAB08E), 9.2f, Offset(hx, hy))
    drawRoundRect(hatColor, Offset(hx - 9f, hy - 10.5f), Size(18f, 6.5f), CornerRadius(3f, 3f))
    drawRect(hatColor, Offset(hx + 2f, hy - 5.5f), Size(10.5f, 2.4f))
}

private fun DrawScope.drawStreetChasingCop(
    x: Float,
    groundY: Float,
    timeSec: Float,
    isSwat: Boolean,
) {
    val walkSwing = sin(timeSec * 16.5f) * 7.8f
    val bob = abs(sin(timeSec * 16.5f)) * 2.5f
    val suitCol = if (isSwat) Color(0xFF181C24) else Color(0xFF142038)
    drawOval(Color.Black.copy(alpha = 0.38f), Offset(x - 7f, groundY - 2f), Size(15f, 4f))
    drawLine(suitCol, Offset(x - 2.5f, groundY - 17f - bob), Offset(x - 2.5f + walkSwing, groundY), strokeWidth = 4.1f, cap = StrokeCap.Round)
    drawLine(suitCol, Offset(x + 2.5f, groundY - 17f - bob), Offset(x + 2.5f - walkSwing, groundY), strokeWidth = 4.1f, cap = StrokeCap.Round)
    drawRoundRect(suitCol, Offset(x - 5.5f, groundY - 33f - bob), Size(13f, 17f), CornerRadius(3f, 3f))
    drawLine(suitCol, Offset(x + 4f, groundY - 29f - bob), Offset(x + 12f, groundY - 25f - bob), strokeWidth = 3f, cap = StrokeCap.Round)
    val strobe = if ((timeSec * 9f).toInt() % 2 == 0) Color(0xFFFF1744) else Color(0xFF2979FF)
    drawCircle(strobe, 2.4f, Offset(x - 5f, groundY - 31f - bob))
    if (isSwat) {
        drawCircle(Color(0xFFC6986F), 9.2f, Offset(x + 2f, groundY - 42f - bob))
        drawRoundRect(Color(0xFF141820), Offset(x - 7f, groundY - 50f - bob), Size(18f, 8f), CornerRadius(3.5f, 3.5f))
        drawRect(Color(0xFF00B0FF), Offset(x - 4f, groundY - 43f - bob), Size(13f, 3.4f))
    } else {
        drawCircle(Color(0xFFDAB08E), 9.4f, Offset(x + 2f, groundY - 41.5f - bob))
        drawRoundRect(suitCol, Offset(x - 7f, groundY - 49.5f - bob), Size(18f, 7f), CornerRadius(3f, 3f))
        drawRect(Color(0xFF0A0D14), Offset(x - 3f, groundY - 44f - bob), Size(11f, 2.5f))
    }
}

/**
 * Interactive Left-Side Apartment Fire Escape Window/Exit Landing & Exterior Iron Zigzag Ladder.
 */
internal fun DrawScope.drawLeftFireEscape(
    floorY: Float,
    timeSec: Float,
    policeActive: Boolean,
    evasionState: PoliceEvasionState,
    globalLight: GlobalLightProperties,
    textMeasurer: TextMeasurer,
    textCache: CanvasTextCache? = null,
    runnerShirtColor: Color = Color(0xFF181A20),
    runnerPantsColor: Color = Color(0xFF1F2633),
    runnerHatColor: Color = Color(0xFF1B1D24),
) {
    val r = PolicePursuitEngine.fireEscapeRect(floorY)
    drawRect(Color.Black.copy(alpha = 0.48f), Offset(r.left - 5f, r.top - 5f), Size(r.width + 10f, r.height + 10f))
    drawRect(Color(0xFF1E242D), Offset(r.left - 3f, r.top - 3f), Size(r.width + 6f, r.height + 6f))

    val hatchOpened = evasionState.mode == PoliceEvasionMode.FLEEING_FIRE_ESCAPE

    clipRect(left = r.left, top = r.top, right = r.right, bottom = r.bottom) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(globalLight.skyTopArgb), Color(globalLight.skyMidArgb), Color(0xFF141821)),
                startY = r.top,
                endY = r.bottom,
            ),
            topLeft = Offset(r.left, r.top),
            size = r.size,
        )
        drawRect(Color(0xFF1A1518).copy(alpha = 0.72f), Offset(r.left, r.top + r.height * 0.25f), Size(r.width * 0.34f, r.height * 0.75f))

        val landingY = r.top + r.height * 0.56f
        drawLine(Color(0xFF12161E), Offset(r.left + 8f, landingY), Offset(r.right - 14f, r.bottom + 8f), strokeWidth = 3.8f)
        drawLine(Color(0xFF12161E), Offset(r.left + 22f, landingY), Offset(r.right, r.bottom + 8f), strokeWidth = 3.2f)
        for (step in 1..5) {
            val t = step / 6f
            val sx = r.left + 8f + t * (r.width - 22f)
            val sy = landingY + t * (r.bottom - landingY + 8f)
            drawLine(Color(0xFF455A64), Offset(sx, sy), Offset(sx + 16f, sy), strokeWidth = 2.6f)
        }
        drawRect(Color(0xFF1C232D), Offset(r.left, landingY), Size(r.width, 6f))
        drawLine(Color(0xFF607D8B), Offset(r.left, landingY - 26f), Offset(r.right, landingY - 26f), strokeWidth = 3f)
        for (p in 0..5) {
            val px = r.left + 7f + p * ((r.width - 14f) / 5f)
            drawLine(Color(0xFF263238), Offset(px, landingY - 26f), Offset(px, landingY), strokeWidth = 2.4f)
        }
        drawLine(Color(0xFF161B24), Offset(r.left + 12f, landingY + 4f), Offset(r.left + 12f, r.bottom), strokeWidth = 2.6f)
        drawLine(Color(0xFF161B24), Offset(r.left + 26f, landingY + 4f), Offset(r.left + 26f, r.bottom), strokeWidth = 2.6f)
        var rungY = landingY + 12f
        while (rungY < r.bottom) {
            drawLine(Color(0xFF546E7A), Offset(r.left + 12f, rungY), Offset(r.left + 26f, rungY), strokeWidth = 2.2f)
            rungY += 12f
        }

        val sashOffset = if (hatchOpened) r.height * 0.48f else 0f
        drawRect(
            color = Color(0xFF90CAF9).copy(alpha = if (hatchOpened) 0.14f else 0.18f),
            topLeft = Offset(r.left + 2f, r.top + 2f - sashOffset),
            size = Size(r.width - 4f, r.height * 0.52f),
        )
        drawRect(
            color = Color(0xFF2A323F),
            topLeft = Offset(r.left + 2f, r.top + 2f - sashOffset),
            size = Size(r.width - 4f, r.height * 0.52f),
            style = Stroke(width = 3f),
        )
        drawRect(Color(0xFFE53935), Offset(r.left + 12f, landingY - 12f), Size(r.width - 24f, 6f))

        if (hatchOpened && evasionState.fireEscapeStage == FireEscapeStage.DESCENDING_ESCAPE) {
            val climbY = landingY - 6f + evasionState.stageProgress * (r.bottom - landingY + 12f)
            drawOutsideRunningKrappy(
                x = r.left + 22f,
                groundY = climbY,
                shirtColor = runnerShirtColor,
                pantsColor = runnerPantsColor,
                hatColor = runnerHatColor,
                sprintPhase = timeSec * 16f,
                climbing = true,
            )
        }
    }

    val alertPulse = 0.55f + 0.45f * sin(timeSec * 8f)
    val frameCol = if (policeActive) Color(0xFF00E676).copy(alpha = alertPulse) else Color(0xFF141820)
    drawRect(frameCol, Offset(r.left, r.top), r.size, style = Stroke(width = if (policeActive) 4f else 3f))

    val signCol = if (policeActive) Color(0xFF00E676) else Color(0xFFFF3D00)
    val signLabel = if (policeActive) "FLEE ESCAPE" else "FIRE ESCAPE"
    val layout = textCache?.measure(textMeasurer, signLabel, 6.5f, true, Color.White)
        ?: textMeasurer.measure(
            text = signLabel,
            style = TextStyle(color = Color.White, fontSize = 6.5.sp, fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold),
        )
    val signW = (layout.size.width + 10f).coerceAtLeast(r.width - 8f)
    val signX = r.center.x - signW * 0.5f
    val signY = (r.top - layout.size.height - 10f).coerceAtLeast(4f)
    drawRoundRect(Color(0xFF0C1016), Offset(signX, signY), Size(signW, layout.size.height + 6f), CornerRadius(3f, 3f))
    drawRoundRect(signCol, Offset(signX, signY), Size(signW, layout.size.height + 6f), CornerRadius(3f, 3f), style = Stroke(width = 1.6f))
    drawText(layout, color = signCol, topLeft = Offset(r.center.x - layout.size.width * 0.5f, signY + 3f))
}

internal fun DrawScope.drawAllApartmentFurnishings(
    ragdoll: RagdollPhysics,
    worldW: Float,
    floorY: Float,
    timeSec: Float,
    isSleeping: Boolean,
    isSittingOnChair: Boolean,
    boomboxPlaying: Boolean,
    boomboxStation: LaRadioStation,
    lightToggles: Map<HomeObjectKind, Boolean>,
    textMeasurer: TextMeasurer,
    selectedFurnitureId: String? = null,
    isEditAptMode: Boolean = false,
    fridgeStockCount: Int = 0,
    fridgeDoorPeekSec: Float = 0f,
    visibleLeft: Float = 0f,
    visibleRight: Float = worldW,
    textCache: CanvasTextCache? = null,
    lightBoost: Float = 0.55f,
) {
    val drawOrder = listOf(
        HomeObjectKind.WALL_CLOCK,
        HomeObjectKind.NEON_CLOCK,
        HomeObjectKind.STREET_SHRINE,
        HomeObjectKind.NEON_SIGN,
        HomeObjectKind.IRON_FRAME_BED,
        HomeObjectKind.FUTON,
        HomeObjectKind.AIR_MATTRESS,
        HomeObjectKind.FLOOR_LAMP,
        HomeObjectKind.SMART_TV,
        HomeObjectKind.ARCADE_TV,
        HomeObjectKind.GAMING_PC,
        HomeObjectKind.MINI_FRIDGE,
        HomeObjectKind.MICROWAVE,
        HomeObjectKind.STEREO_DECK,
        HomeObjectKind.CRATE_LAMP,
        HomeObjectKind.LAVA_LAMP,
        HomeObjectKind.POTTED_PLANT,
        HomeObjectKind.TRASH_CAN,
        HomeObjectKind.BOX_FAN,
        HomeObjectKind.ALARM_RADIO,
        HomeObjectKind.TURNTABLE,
        HomeObjectKind.BOOMBOX,
    )

    for (kind in drawOrder) {
        val st = ragdoll.homeObjects[kind] ?: continue
        val cx = st.centerX
        if (cx + kind.halfW < visibleLeft - 140f || cx - kind.halfW > visibleRight + 140f) continue
        val isLit = lightToggles[kind] ?: true
        val top = st.topY + st.bounceY
        val isGrabbed = ragdoll.grabbedObjectKind == kind || ragdoll.krappyCarriedObject == kind

        if (!kind.wallMounted) {
            val legBot = st.topY + kind.height
            val heightOff = (floorY - legBot).coerceAtLeast(0f)
            val shadowScale = (1f - heightOff / 260f).coerceIn(0.35f, 1.05f)
            drawOval(
                color = Color.Black.copy(alpha = 0.42f * shadowScale),
                topLeft = Offset(cx - kind.halfW * 1.05f * shadowScale, floorY - 5f),
                size = Size(kind.halfW * 2.1f * shadowScale, 10f),
            )
        }

        val pivotY = if (kind.wallMounted) top + kind.height * 0.5f else top + kind.height
        rotate(degrees = (st.tiltRad * 180f / PI).toFloat(), pivot = Offset(cx, pivotY)) {
            when (kind) {
                HomeObjectKind.WALL_CLOCK -> drawWallClockObj(cx, top + kind.height * 0.5f)
                HomeObjectKind.NEON_CLOCK -> drawNeonClockObj(cx, top + kind.height * 0.5f, timeSec, isLit, lightBoost)
                HomeObjectKind.STREET_SHRINE -> drawStreetShrineObj(cx, top + kind.height * 0.5f, timeSec, lightBoost)
                HomeObjectKind.NEON_SIGN -> drawNeonSignObj(cx, top, kind.halfW * 2f, kind.height, timeSec, isLit, textMeasurer, textCache, lightBoost)
                HomeObjectKind.IRON_FRAME_BED -> drawIronFrameBedObj(st, isSleeping)
                HomeObjectKind.FUTON -> drawFutonObj(st, isSleeping)
                HomeObjectKind.AIR_MATTRESS -> drawAirMattressObj(st, isSleeping)
                HomeObjectKind.FLOOR_LAMP -> drawFloorLampObj(st, timeSec, isLit, lightBoost)
                HomeObjectKind.CRATE_LAMP -> drawCrateLampObj(st, timeSec, isLit, lightBoost)
                HomeObjectKind.LAVA_LAMP -> drawLavaLampObj(st, timeSec, isLit, lightBoost)
                HomeObjectKind.POTTED_PLANT -> drawPottedPlantObj(st, timeSec)
                HomeObjectKind.TRASH_CAN -> drawTrashCanObj(st)
                HomeObjectKind.MINI_FRIDGE -> drawMiniFridgeObj(
                    st = st,
                    fridgeStockCount = fridgeStockCount,
                    fridgeDoorPeekSec = fridgeDoorPeekSec,
                    timeSec = timeSec,
                    textMeasurer = textMeasurer,
                    textCache = textCache,
                )
                HomeObjectKind.MICROWAVE -> drawMicrowaveObj(st, timeSec)
                HomeObjectKind.ARCADE_TV -> drawArcadeTvObj(st, timeSec)
                HomeObjectKind.SMART_TV -> drawSmartTvObj(st, timeSec)
                HomeObjectKind.GAMING_PC -> drawGamingPcObj(st, timeSec)
                HomeObjectKind.STEREO_DECK -> drawStereoDeckObj(st, timeSec, boomboxPlaying)
                HomeObjectKind.BOX_FAN -> drawBoxFanObj(st, timeSec)
                HomeObjectKind.ALARM_RADIO -> drawAlarmRadioObj(st, timeSec, textMeasurer, textCache)
                HomeObjectKind.TURNTABLE -> drawTurntableObj(st, timeSec)
                HomeObjectKind.BOOMBOX -> drawBoomboxObj(
                    st = st,
                    timeSec = timeSec,
                    isPlaying = boomboxPlaying || ragdoll.currentLifeActivity == RagdollPhysics.LifeActivity.VIBE_BOOMBOX,
                    station = boomboxStation,
                )
                HomeObjectKind.CHAIR -> Unit
            }
            val isSelected = selectedFurnitureId == kind.itemId
            if (isGrabbed || isSelected || isEditAptMode) {
                val frameColor = when {
                    isGrabbed -> Color(0xFFFFD54F).copy(alpha = 0.78f)
                    st.isLocked -> Color(0xFF00E5FF).copy(alpha = if (isSelected) 0.75f else 0.45f)
                    else -> Color(0xFF4ADE80).copy(alpha = if (isSelected) 0.78f else 0.45f)
                }
                drawRoundRect(
                    color = frameColor,
                    topLeft = Offset(cx - kind.halfW - 4f, top - 4f),
                    size = Size(kind.halfW * 2f + 8f, kind.height + 8f),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(width = if (isGrabbed || isSelected) 2.2f else 1.5f),
                )
            }
            if (st.isLocked || isEditAptMode) {
                drawFurnitureLockBadge(
                    x = cx + kind.halfW - 7f,
                    y = top + 7f,
                    highlighted = isSelected,
                    unlocked = !st.isLocked,
                )
            }
        }
    }

    // Broken Chair in its own dedicated renderer
    val chairState = ragdoll.homeObjects[HomeObjectKind.CHAIR]
    if (chairState != null) {
        val chairRect = ragdoll.currentChairSeatRect(worldW, floorY)
        drawBrokenDownChairObj(
            chairRect = chairRect,
            floorY = floorY,
            tiltRad = ragdoll.chairTiltRad,
            bounceY = ragdoll.chairBounceY,
            isOccupied = isSittingOnChair,
            isGrabbed = ragdoll.isChairGrabbed || ragdoll.krappyCarriedObject == HomeObjectKind.CHAIR,
            isLocked = chairState.isLocked,
            isSelected = selectedFurnitureId == HomeObjectKind.CHAIR.itemId,
            isEditAptMode = isEditAptMode,
        )
    }
}

private fun DrawScope.drawFurnitureLockBadge(
    x: Float,
    y: Float,
    highlighted: Boolean,
    unlocked: Boolean = false,
) {
    val bgCol = when {
        highlighted -> Color(0xFF00E5FF)
        unlocked -> Color(0xFF132219).copy(alpha = 0.90f)
        else -> Color(0xFF151922).copy(alpha = 0.90f)
    }
    val bodyCol = when {
        highlighted -> Color(0xFF10131A)
        unlocked -> Color(0xFF4ADE80)
        else -> Color(0xFFFFB300)
    }
    drawRoundRect(
        color = bgCol,
        topLeft = Offset(x - 8f, y - 9f),
        size = Size(16f, 18f),
        cornerRadius = CornerRadius(3f, 3f),
    )
    drawRoundRect(
        color = if (highlighted) Color.White else bodyCol,
        topLeft = Offset(x - 8f, y - 9f),
        size = Size(16f, 18f),
        cornerRadius = CornerRadius(3f, 3f),
        style = Stroke(width = 1.2f),
    )
    // Padlock shackle arc (shifted open when unlocked) & lock body
    val shackleShiftX = if (unlocked) 2.5f else 0f
    val shackleShiftY = if (unlocked) -1.5f else 0f
    drawArc(
        color = bodyCol,
        startAngle = 180f,
        sweepAngle = if (unlocked) 140f else 180f,
        useCenter = false,
        topLeft = Offset(x - 3.5f + shackleShiftX, y - 6.5f + shackleShiftY),
        size = Size(7f, 6.5f),
        style = Stroke(width = 1.6f),
    )
    drawRoundRect(
        color = bodyCol,
        topLeft = Offset(x - 4.5f, y - 2.5f),
        size = Size(9f, 7.5f),
        cornerRadius = CornerRadius(1.5f, 1.5f),
    )
    drawCircle(bgCol, 1.2f, Offset(x, y + 1f))
}

internal fun DrawScope.drawBrokenFurnitureOverlaysFromStates(
    homeObjects: Map<HomeObjectKind, HomeObjectState>,
    furnitureCondition: Map<String, Double>,
    timeSec: Float,
) {
    homeObjects.values.forEach { st ->
        val cond = furnitureCondition[st.kind.itemId] ?: 100.0
        if (cond < 65.0) {
            val pt = Offset(st.centerX, st.topY + st.kind.height * 0.45f)
            drawLine(Color(0xFF0A0C10), Offset(pt.x - 16f, pt.y - 12f), Offset(pt.x + 2f, pt.y), strokeWidth = 3f)
            drawLine(Color(0xFF0A0C10), Offset(pt.x + 2f, pt.y), Offset(pt.x - 10f, pt.y + 14f), strokeWidth = 2.6f)
            drawLine(Color(0xFFFF1744).copy(alpha = 0.78f), Offset(pt.x + 2f, pt.y), Offset(pt.x + 15f, pt.y - 8f), strokeWidth = 2.2f)
            if (cond < 45.0) {
                for (i in 0..1) {
                    val phase = (timeSec * 0.7f + i * 0.5f) % 1f
                    val sx = pt.x + sin(timeSec * 3f + i) * 7f
                    val sy = pt.y - 14f - phase * 26f
                    drawCircle(Color(0xFFB0BEC5).copy(alpha = (1f - phase) * 0.45f), 4f + phase * 6f, Offset(sx, sy))
                }
            }
        }
    }
}

private fun DrawScope.drawBrokenDownChairObj(
    chairRect: Rect,
    floorY: Float,
    tiltRad: Float,
    bounceY: Float,
    isOccupied: Boolean,
    isGrabbed: Boolean,
    isLocked: Boolean = false,
    isSelected: Boolean = false,
    isEditAptMode: Boolean = false,
) {
    val cx = chairRect.center.x
    val cy = chairRect.top + bounceY
    val legBottomY = chairRect.top + 76f
    val heightAboveFloor = (floorY - legBottomY).coerceAtLeast(0f)
    val shadowScale = (1f - heightAboveFloor / 260f).coerceIn(0.35f, 1.05f)

    drawOval(
        color = Color.Black.copy(alpha = 0.44f * shadowScale),
        topLeft = Offset(cx - 52f * shadowScale, floorY - 6f),
        size = Size(104f * shadowScale, 12f),
    )

    val pivotY = if (isGrabbed) cy + 20f else legBottomY
    rotate(degrees = (tiltRad * 180f / PI).toFloat(), pivot = Offset(cx, pivotY)) {
        drawRect(Color(0xFF3E2723), Offset(cx + 22f, cy - 68f), Size(18f, 72f))
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF795548), Color(0xFF4E342E))),
            topLeft = Offset(cx + 16f, cy - 64f),
            size = Size(20f, 64f),
        )
        drawRect(Color(0xFF1A1412), Offset(cx + 16f, cy - 64f), Size(20f, 64f), style = Stroke(width = 2f))
        drawRect(Color(0xFFB0BEC5), Offset(cx + 14f, cy - 42f), Size(23f, 10f))
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF8D6E63), Color(0xFF5D4037), Color(0xFF3E2723))),
            topLeft = Offset(chairRect.left, cy),
            size = Size(chairRect.width, 20f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRect(Color(0xFFFFD54F), Offset(chairRect.right - 26f, cy + 2f), Size(11f, 6f))
        drawRect(Color(0xFF90A4AE), Offset(chairRect.left + 14f, cy + 4f), Size(22f, 8f))
        drawRoundRect(Color(0xFF1B1614), Offset(chairRect.left, cy), Size(chairRect.width, 20f), CornerRadius(4f, 4f), style = Stroke(width = 2f))

        val springColor = if (isOccupied) Color(0xFFFFB300) else Color(0xFFB0BEC5)
        drawLine(springColor, Offset(chairRect.left + 12f, cy + 20f), Offset(chairRect.left + 6f, legBottomY), strokeWidth = 5.5f, cap = StrokeCap.Round)
        drawLine(Color(0xFF546E7A), Offset(chairRect.right - 14f, cy + 20f), Offset(chairRect.right - 6f, legBottomY), strokeWidth = 5.5f, cap = StrokeCap.Round)
        drawCircle(Color(0xFF1C2026), 4f, Offset(chairRect.left + 6f, legBottomY))
        drawCircle(Color(0xFF1C2026), 4f, Offset(chairRect.right - 6f, legBottomY))
        if (isGrabbed || isSelected || isEditAptMode) {
            val frameCol = when {
                isGrabbed -> Color(0xFFFFD54F).copy(alpha = 0.78f)
                isLocked -> Color(0xFF00E5FF).copy(alpha = if (isSelected) 0.75f else 0.45f)
                else -> Color(0xFF4ADE80).copy(alpha = if (isSelected) 0.78f else 0.45f)
            }
            drawRoundRect(
                frameCol,
                Offset(chairRect.left - 4f, cy - 66f),
                Size(chairRect.width + 8f, 146f),
                CornerRadius(6f, 6f),
                style = Stroke(width = if (isGrabbed || isSelected) 2.2f else 1.5f),
            )
        }
        if (isLocked || isEditAptMode) {
            drawFurnitureLockBadge(
                x = chairRect.right - 6f,
                y = cy - 58f,
                highlighted = isSelected,
                unlocked = !isLocked,
            )
        }
    }
}

private object CachedClockTime {
    private var lastSecondEpoch = -1L
    var hour = 4
    var minute = 20
    var second = 0

    fun refresh() {
        val nowSec = System.currentTimeMillis() / 1000L
        if (nowSec != lastSecondEpoch) {
            lastSecondEpoch = nowSec
            val cal = Calendar.getInstance()
            hour = cal.get(Calendar.HOUR)
            minute = cal.get(Calendar.MINUTE)
            second = cal.get(Calendar.SECOND)
        }
    }
}

private fun DrawScope.drawWallClockObj(cx: Float, cy: Float) {
    val r = 21f
    drawCircle(Color(0xFF263238), r + 3f, Offset(cx, cy))
    drawCircle(Color(0xFFF5F5F7), r, Offset(cx, cy))
    CachedClockTime.refresh()
    val sec = CachedClockTime.second
    val min = CachedClockTime.minute
    val hr = CachedClockTime.hour
    val minAng = ((min / 60f) * 2f * PI - PI / 2.0)
    val hrAng = (((hr + min / 60f) / 12f) * 2f * PI - PI / 2.0)
    val secAng = ((sec / 60f) * 2f * PI - PI / 2.0)
    drawLine(Color(0xFF1A1C22), Offset(cx, cy), Offset(cx + cos(hrAng).toFloat() * 9.5f, cy + sin(hrAng).toFloat() * 9.5f), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawLine(Color(0xFF1A1C22), Offset(cx, cy), Offset(cx + cos(minAng).toFloat() * 14f, cy + sin(minAng).toFloat() * 14f), strokeWidth = 2.2f, cap = StrokeCap.Round)
    drawLine(Color(0xFFE53935), Offset(cx, cy), Offset(cx + cos(secAng).toFloat() * 15f, cy + sin(secAng).toFloat() * 15f), strokeWidth = 1.4f)
    drawCircle(Color(0xFF1A1C22), 2.5f, Offset(cx, cy))
}

private fun DrawScope.drawNeonClockObj(cx: Float, cy: Float, timeSec: Float, isLit: Boolean, lightBoost: Float = 0.55f) {
    val r = 23f
    val pulse = if (isLit) 0.72f + 0.28f * sin(timeSec * 4.2f) else 0.15f
    if (isLit) {
        val glowScale = 0.55f + 0.70f * lightBoost
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFF00E5FF).copy(alpha = (0.34f * pulse * glowScale).coerceAtMost(0.65f)), Color.Transparent), Offset(cx, cy), 52f * glowScale),
            radius = 52f * glowScale,
            center = Offset(cx, cy),
        )
    }
    drawCircle(Color(0xFF121620), r, Offset(cx, cy))
    drawCircle(if (isLit) Color(0xFF00E5FF) else Color(0xFF37474F), r, Offset(cx, cy), style = Stroke(width = 3.2f))
    CachedClockTime.refresh()
    val min = CachedClockTime.minute
    val hr = CachedClockTime.hour
    val minAng = ((min / 60f) * 2f * PI - PI / 2.0)
    val hrAng = (((hr + min / 60f) / 12f) * 2f * PI - PI / 2.0)
    drawLine(Color(0xFFFFB300), Offset(cx, cy), Offset(cx + cos(hrAng).toFloat() * 10.5f, cy + sin(hrAng).toFloat() * 10.5f), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawLine(if (isLit) Color(0xFF00E5FF) else Color(0xFF78909C), Offset(cx, cy), Offset(cx + cos(minAng).toFloat() * 15f, cy + sin(minAng).toFloat() * 15f), strokeWidth = 2.2f, cap = StrokeCap.Round)
}

private fun DrawScope.drawStreetShrineObj(x: Float, y: Float, timeSec: Float, lightBoost: Float = 0.55f) {
    val glow = (0.75f + 0.25f * sin(timeSec * 3.4f)) * (0.55f + 0.75f * lightBoost)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFFB300).copy(alpha = (0.28f * glow).coerceAtMost(0.55f)), Color.Transparent), Offset(x, y), 76f),
        radius = 76f,
        center = Offset(x, y),
    )
    drawRect(Color(0xFF3E2723), Offset(x - 46f, y + 12f), Size(92f, 9f))
    drawLine(Color(0xFFFFD54F), Offset(x - 46f, y + 12f), Offset(x + 46f, y + 12f), strokeWidth = 2.2f)
    drawRoundRect(Color(0xFF1B5E20), Offset(x - 40f, y - 16f), Size(44f, 20f), CornerRadius(3f, 3f))
    drawRoundRect(Color(0xFFE0E0E0), Offset(x - 40f, y - 16f), Size(44f, 20f), CornerRadius(3f, 3f), style = Stroke(width = 1.8f))
    drawRect(Color(0xFFFFD54F), Offset(x + 16f, y - 8f), Size(16f, 18f))
    drawRect(Color(0xFFFFB300), Offset(x + 20f, y + 10f), Size(8f, 4f))
}

private fun DrawScope.drawNeonSignObj(
    cx: Float,
    top: Float,
    w: Float,
    h: Float,
    timeSec: Float,
    isLit: Boolean,
    textMeasurer: TextMeasurer,
    textCache: CanvasTextCache? = null,
    lightBoost: Float = 0.55f,
) {
    val flicker = if (isLit) 0.78f + 0.22f * sin(timeSec * 6.5f) else 0.12f
    if (isLit) {
        val glowScale = 0.50f + 0.85f * lightBoost
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFF1744).copy(alpha = (0.38f * flicker * glowScale).coerceAtMost(0.68f)), Color.Transparent), Offset(cx, top + h * 0.5f), 82f * glowScale),
            radius = 82f * glowScale,
            center = Offset(cx, top + h * 0.5f),
        )
    }
    drawRoundRect(Color(0xFF101319), Offset(cx - w * 0.5f, top), Size(w, h), CornerRadius(6f, 6f))
    drawRoundRect(
        if (isLit) Color(0xFF00E5FF).copy(alpha = flicker) else Color(0xFF37474F),
        Offset(cx - w * 0.5f, top),
        Size(w, h),
        CornerRadius(6f, 6f),
        style = Stroke(width = 2.6f),
    )
    val labelColor = if (isLit) Color(0xFFFF1744).copy(alpha = flicker) else Color(0xFF455A64)
    val label = textCache?.measure(textMeasurer, "LA NIGHTS", 9f, true, Color.White)
        ?: textMeasurer.measure(
            text = "LA NIGHTS",
            style = TextStyle(color = labelColor, fontSize = 9.sp, fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold),
        )
    drawText(
        textLayoutResult = label,
        color = labelColor,
        topLeft = Offset(cx - label.size.width * 0.5f, top + (h - label.size.height) * 0.5f),
    )
}

private fun DrawScope.drawIronFrameBedObj(st: HomeObjectState, isSleeping: Boolean) {
    val left = st.centerX - st.kind.halfW
    val top = st.topY + st.bounceY
    val w = st.kind.halfW * 2f
    val h = st.kind.height
    // Wrought-iron headboard, footboard posts & crossbars
    drawRect(Color(0xFF21252E), Offset(left + 2f, top), Size(11f, h))
    drawRect(Color(0xFF21252E), Offset(left + w - 13f, top + h * 0.26f), Size(11f, h * 0.74f))
    drawCircle(Color(0xFFB0BEC5), 5.5f, Offset(left + 7.5f, top))
    drawCircle(Color(0xFFB0BEC5), 5f, Offset(left + w - 7.5f, top + h * 0.26f))
    // Box spring steel rail + thick quilted mattress + blanket + pillows scaled to Krappy (~252w x 102h)
    drawRect(Color(0xFF37474F), Offset(left + 11f, top + h - 32f), Size(w - 22f, 12f))
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFECEFF1), Color(0xFFCFD8DC))),
        topLeft = Offset(left + 13f, top + h - 60f),
        size = Size(w - 26f, 30f),
        cornerRadius = CornerRadius(5f, 5f),
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF5C6BC0), Color(0xFF283593))),
        topLeft = Offset(left + 13f, top + h - 60f),
        size = Size(w * 0.62f, 30f),
        cornerRadius = CornerRadius(5f, 5f),
    )
    drawRoundRect(
        color = if (isSleeping) Color(0xFFFFFFFF) else Color(0xFFE0E0E0),
        topLeft = Offset(left + w - 66f, top + h - 72f),
        size = Size(48f, 16f),
        cornerRadius = CornerRadius(7f, 7f),
    )
    drawRoundRect(Color(0xFF141820), Offset(left + 13f, top + h - 60f), Size(w - 26f, 30f), CornerRadius(5f, 5f), style = Stroke(width = 2f))
}

private fun DrawScope.drawFutonObj(st: HomeObjectState, isSleeping: Boolean) {
    val left = st.centerX - st.kind.halfW
    val top = st.topY + st.bounceY
    val w = st.kind.halfW * 2f
    val h = st.kind.height
    // Short timber feet at bottom
    drawRect(Color(0xFF3E2723), Offset(left + 10f, top + h - 10f), Size(10f, 10f))
    drawRect(Color(0xFF3E2723), Offset(left + w - 20f, top + h - 10f), Size(10f, 10f))
    // Quilted futon backrest + thick seat mattress + armrests
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF5C6BC0), Color(0xFF3949AB))),
        topLeft = Offset(left + 6f, top),
        size = Size(w - 12f, h * 0.44f),
        cornerRadius = CornerRadius(7f, 7f),
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF3949AB), Color(0xFF1A237E))),
        topLeft = Offset(left, top + h * 0.34f),
        size = Size(w, h - h * 0.34f - 8f),
        cornerRadius = CornerRadius(6f, 6f),
    )
    drawRoundRect(
        color = if (isSleeping) Color(0xFFE8EAF6) else Color(0xFFC5CAE9),
        topLeft = Offset(left + w - 54f, top + 6f),
        size = Size(42f, 18f),
        cornerRadius = CornerRadius(6f, 6f),
    )
    drawRoundRect(Color(0xFF121622), Offset(left, top + h * 0.34f), Size(w, h - h * 0.34f - 8f), CornerRadius(6f, 6f), style = Stroke(width = 2f))
}

private fun DrawScope.drawAirMattressObj(st: HomeObjectState, isSleeping: Boolean) {
    val left = st.centerX - st.kind.halfW
    val top = st.topY + st.bounceY
    val w = st.kind.halfW * 2f
    val h = st.kind.height
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF00838F), Color(0xFF004D40))),
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(9f, 9f),
    )
    for (r in 1..4) {
        val rx = left + (w / 5f) * r
        drawLine(Color(0xFF006064), Offset(rx, top + 5f), Offset(rx, top + h - 5f), strokeWidth = 2.4f)
    }
    drawRoundRect(
        color = if (isSleeping) Color(0xFFE0F7FA) else Color(0xFFB2EBF2),
        topLeft = Offset(left + w - 50f, top - 8f),
        size = Size(40f, 14f),
        cornerRadius = CornerRadius(6f, 6f),
    )
    drawRoundRect(Color(0xFF0D1E22), Offset(left, top), Size(w, h), CornerRadius(9f, 9f), style = Stroke(width = 2f))
}

private fun DrawScope.drawFloorLampObj(st: HomeObjectState, timeSec: Float, isLit: Boolean, lightBoost: Float = 0.55f) {
    val x = st.centerX
    val top = st.topY + st.bounceY
    val bot = top + st.kind.height
    drawRoundRect(Color(0xFF37474F), Offset(x - 21f, bot - 10f), Size(42f, 10f), CornerRadius(3f, 3f))
    drawLine(Color(0xFF90A4AE), Offset(x, bot - 10f), Offset(x, top + 44f), strokeWidth = 5.5f)
    if (isLit) {
        val pulse = 0.88f + 0.12f * sin(timeSec * 4.5f)
        val glowScale = 0.55f + 0.80f * lightBoost
        val haloR = 135f * glowScale
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFFE082).copy(alpha = (0.46f * pulse * glowScale).coerceAtMost(0.72f)), Color.Transparent), Offset(x, top + 24f), haloR),
            radius = haloR,
            center = Offset(x, top + 24f),
        )
    }
    val shade = Path().apply {
        moveTo(x - 27f, top + 46f)
        lineTo(x + 27f, top + 46f)
        lineTo(x + 17f, top)
        lineTo(x - 17f, top)
        close()
    }
    drawPath(
        shade,
        if (isLit) Brush.verticalGradient(listOf(Color(0xFFFFECB3), Color(0xFFFFA726)), top, top + 46f)
        else Brush.verticalGradient(listOf(Color(0xFF546E7A), Color(0xFF37474F)), top, top + 46f),
    )
    drawPath(shade, Color(0xFF1A1E24), style = Stroke(width = 2.2f))
}

private fun DrawScope.drawCrateLampObj(st: HomeObjectState, timeSec: Float, isLit: Boolean, lightBoost: Float = 0.55f) {
    val x = st.centerX
    val top = st.topY + st.bounceY
    val bot = top + st.kind.height
    drawRect(Color(0xFF37474F), Offset(x - 24f, bot - 48f), Size(48f, 48f))
    drawRect(Color(0xFF263238), Offset(x - 18f, bot - 42f), Size(36f, 36f))
    drawLine(Color(0xFF90A4AE), Offset(x, bot - 48f), Offset(x, top + 30f), strokeWidth = 5.5f)
    if (isLit) {
        val flicker = 0.88f + 0.12f * sin(timeSec * 5f)
        val glowScale = 0.55f + 0.80f * lightBoost
        val haloR = 118f * glowScale
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFFE082).copy(alpha = (0.46f * flicker * glowScale).coerceAtMost(0.72f)), Color.Transparent), Offset(x, top + 16f), haloR),
            radius = haloR,
            center = Offset(x, top + 16f),
        )
    }
    val shade = Path().apply {
        moveTo(x - 23f, top + 30f)
        lineTo(x + 23f, top + 30f)
        lineTo(x + 15f, top)
        lineTo(x - 15f, top)
        close()
    }
    drawPath(
        shade,
        if (isLit) Brush.verticalGradient(listOf(Color(0xFFFFD54F), Color(0xFFE65100)), top, top + 30f)
        else Brush.verticalGradient(listOf(Color(0xFF546E7A), Color(0xFF37474F)), top, top + 30f),
    )
    drawPath(shade, Color(0xFF3E2723), style = Stroke(width = 2f))
}

private fun DrawScope.drawLavaLampObj(st: HomeObjectState, timeSec: Float, isLit: Boolean, lightBoost: Float = 0.55f) {
    val x = st.centerX
    val top = st.topY + st.bounceY
    val bot = top + st.kind.height
    drawRoundRect(Color(0xFF37474F), Offset(x - 16f, bot - 20f), Size(32f, 20f), CornerRadius(4f, 4f))
    if (isLit) {
        val glowScale = 0.50f + 0.85f * lightBoost
        val haloR = 84f * glowScale
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFE040FB).copy(alpha = (0.38f * glowScale).coerceAtMost(0.68f)), Color.Transparent), Offset(x, top + 40f), haloR),
            radius = haloR,
            center = Offset(x, top + 40f),
        )
    }
    val bottle = Path().apply {
        moveTo(x - 15f, bot - 20f)
        lineTo(x + 15f, bot - 20f)
        lineTo(x + 7f, top + 10f)
        lineTo(x - 7f, top + 10f)
        close()
    }
    drawPath(bottle, if (isLit) Color(0xFF4A148C) else Color(0xFF263238))
    if (isLit) {
        val b1y = top + 34f + sin(timeSec * 1.4f) * 16f
        val b2y = top + 48f - sin(timeSec * 1.1f) * 13f
        drawCircle(Color(0xFFFF4081), 7.5f, Offset(x - 2f, b1y))
        drawCircle(Color(0xFFFF80AB), 5.2f, Offset(x + 3f, b2y))
    }
    drawRoundRect(Color(0xFFCFD8DC), Offset(x - 8f, top), Size(16f, 10f), CornerRadius(2f, 2f))
}

private fun DrawScope.drawPottedPlantObj(st: HomeObjectState, timeSec: Float) {
    val x = st.centerX
    val top = st.topY + st.bounceY
    val bot = top + st.kind.height
    val sway = sin(timeSec * 2.2f) * 4.5f
    drawRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFFD27046), Color(0xFF9E4724)), x - 21f, x + 21f),
        topLeft = Offset(x - 21f, bot - 44f),
        size = Size(42f, 44f),
    )
    drawRect(Color(0xFF8D4021), Offset(x - 24f, bot - 49f), Size(48f, 7f))
    drawLine(Color(0xFF43A047), Offset(x, bot - 49f), Offset(x - 22f + sway, top + 18f), strokeWidth = 7f, cap = StrokeCap.Round)
    drawLine(Color(0xFF66BB6A), Offset(x, bot - 49f), Offset(x + 22f + sway, top + 12f), strokeWidth = 7f, cap = StrokeCap.Round)
    drawLine(Color(0xFF2E7D32), Offset(x, bot - 49f), Offset(x + sway * 0.6f, top + 2f), strokeWidth = 7f, cap = StrokeCap.Round)
}

private fun DrawScope.drawTrashCanObj(st: HomeObjectState) {
    val x = st.centerX
    val top = st.topY + st.bounceY
    val w = st.kind.halfW * 2f
    val h = st.kind.height
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF90A4AE), Color(0xFF607D8B), Color(0xFF455A64)), x - st.kind.halfW, x + st.kind.halfW),
        topLeft = Offset(x - st.kind.halfW + 3f, top + 13f),
        size = Size(w - 6f, h - 13f),
        cornerRadius = CornerRadius(4f, 4f),
    )
    for (r in -2..2) {
        val rx = x + r * (w * 0.14f)
        drawLine(Color(0xFF37474F), Offset(rx, top + 20f), Offset(rx, top + h - 5f), strokeWidth = 2.2f)
    }
    // Black trash bag liner peeking under metal lid
    drawRect(Color(0xFF1A1D24), Offset(x - st.kind.halfW + 1f, top + 9f), Size(w - 2f, 6f))
    drawRoundRect(Color(0xFFB0BEC5), Offset(x - st.kind.halfW - 2f, top + 4f), Size(w + 4f, 8f), CornerRadius(3f, 3f))
    drawRoundRect(Color(0xFF78909C), Offset(x - 9f, top), Size(18f, 5f), CornerRadius(2f, 2f))
    drawRoundRect(Color(0xFF1C2329), Offset(x - st.kind.halfW + 3f, top + 13f), Size(w - 6f, h - 13f), CornerRadius(4f, 4f), style = Stroke(width = 2.2f))
}

private fun DrawScope.drawMiniFridgeObj(
    st: HomeObjectState,
    fridgeStockCount: Int = 0,
    fridgeDoorPeekSec: Float = 0f,
    timeSec: Float = 0f,
    textMeasurer: TextMeasurer? = null,
    textCache: CanvasTextCache? = null,
) {
    val x = st.centerX
    val top = st.topY + st.bounceY
    val w = st.kind.halfW * 2f
    val h = st.kind.height
    val isPeeking = fridgeDoorPeekSec > 0.01f
    val freezerH = h * 0.27f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFECEFF1), Color(0xFFB0BEC5), Color(0xFF90A4AE))),
        topLeft = Offset(x - st.kind.halfW, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(5f, 5f),
    )
    drawLine(Color(0xFF455A64), Offset(x - st.kind.halfW, top + freezerH), Offset(x + st.kind.halfW, top + freezerH), strokeWidth = 2.8f)
    if (isPeeking) {
        // Cracked open chilled blue fridge interior when Krappy grabs a snack!
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF81D4FA), Color(0xFF0288D1))),
            topLeft = Offset(x - st.kind.halfW + 4f, top + freezerH + 3f),
            size = Size(w - 17f, h - freezerH - 7f),
        )
        drawLine(Color.White.copy(alpha = 0.72f), Offset(x - st.kind.halfW + 6f, top + h * 0.54f), Offset(x + st.kind.halfW - 15f, top + h * 0.54f), strokeWidth = 2.2f)
        drawLine(Color.White.copy(alpha = 0.72f), Offset(x - st.kind.halfW + 6f, top + h * 0.76f), Offset(x + st.kind.halfW - 15f, top + h * 0.76f), strokeWidth = 2.2f)
        drawRect(Color(0xFFFFCA28), Offset(x - 16f, top + h * 0.43f), Size(12f, 10f))
        drawRect(Color(0xFF76FF03), Offset(x - 1f, top + h * 0.64f), Size(8f, 12f))
        // Swung door leaf on right
        drawRect(Color(0xFFCFD8DC), Offset(x + st.kind.halfW - 13f, top + freezerH + 2f), Size(13f, h - freezerH - 4f))
    } else {
        drawRect(Color(0xFF37474F), Offset(x + st.kind.halfW - 11f, top + freezerH + 8f), Size(4.5f, 28f))
        drawRect(Color(0xFF37474F), Offset(x + st.kind.halfW - 11f, top + 8f), Size(4.5f, 18f))
        drawRect(Color(0xFFFF5252), Offset(x - 20f, top + freezerH + 18f), Size(14f, 10f))
        drawRect(Color(0xFFFFD54F), Offset(x - 10f, top + freezerH + 40f), Size(13f, 9f))
    }
    // Chilled status LED + stocked count pill
    val ledCol = if (fridgeStockCount > 0) {
        if ((timeSec * 2f).toInt() % 2 == 0) Color(0xFF00E5FF) else Color(0xFF4ADE80)
    } else {
        Color(0xFFFF5252)
    }
    drawCircle(ledCol, 3.2f, Offset(x - st.kind.halfW + 10f, top + 14f))
    if (textMeasurer != null) {
        val textStr = if (fridgeStockCount > 0) "$fridgeStockCount" else "0"
        val tintCol = if (fridgeStockCount > 0) Color(0xFF00E5FF) else Color(0xFFFF5252)
        val label = textCache?.measure(textMeasurer, textStr, 9f, true, Color.White)
            ?: textMeasurer.measure(
                text = textStr,
                style = TextStyle(color = tintCol, fontSize = 9.sp, fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold),
            )
        drawRoundRect(
            color = Color(0xFF0B0E14).copy(alpha = 0.88f),
            topLeft = Offset(x - label.size.width * 0.5f - 4f, top + 6f),
            size = Size(label.size.width + 8f, label.size.height + 4f),
            cornerRadius = CornerRadius(3f, 3f),
        )
        drawText(label, color = tintCol, topLeft = Offset(x - label.size.width * 0.5f, top + 8f))
    }
    drawRoundRect(Color(0xFF1A1D24), Offset(x - st.kind.halfW, top), Size(w, h), CornerRadius(5f, 5f), style = Stroke(width = 2.4f))
}

private fun DrawScope.drawMicrowaveObj(st: HomeObjectState, timeSec: Float) {
    val left = st.centerX - st.kind.halfW
    val top = st.topY + st.bounceY
    val w = st.kind.halfW * 2f
    val h = st.kind.height
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFECEFF1), Color(0xFFCFD8DC))),
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(4f, 4f),
    )
    drawRect(Color(0xFF161C22), Offset(left + 4f, top + 4f), Size(w * 0.56f, h - 8f))
    val glow = 0.65f + 0.35f * sin(timeSec * 3.5f)
    drawRect(Color(0xFF00E676).copy(alpha = glow), Offset(left + w * 0.66f, top + 6f), Size(w * 0.24f, 7f))
    drawCircle(Color(0xFF546E7A), 3.6f, Offset(left + w * 0.78f, top + h - 12f))
    drawRoundRect(Color(0xFF1A1D24), Offset(left, top), Size(w, h), CornerRadius(4f, 4f), style = Stroke(width = 2f))
}

private fun DrawScope.drawArcadeTvObj(st: HomeObjectState, timeSec: Float) {
    val x = st.centerX
    val top = st.topY + st.bounceY
    val w = st.kind.halfW * 2f
    val bot = top + st.kind.height
    val standH = 52f
    // Steel retro AV cart stand (bottom 52px)
    drawRoundRect(Color(0xFF37474F), Offset(x - st.kind.halfW + 6f, bot - standH), Size(w - 12f, standH), CornerRadius(4f, 4f))
    drawRect(Color(0xFF263238), Offset(x - st.kind.halfW + 12f, bot - standH + 8f), Size(w - 24f, standH - 16f))
    // CRT TV directly on stand from top+14f to bot-standH
    val tvTop = top + 14f
    val tvH = (bot - standH - tvTop).coerceAtLeast(48f)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF37474F), Color(0xFF21272E))),
        topLeft = Offset(x - st.kind.halfW, tvTop),
        size = Size(w, tvH),
        cornerRadius = CornerRadius(6f, 6f),
    )
    drawRoundRect(Color(0xFF00ACC1), Offset(x - st.kind.halfW + 6f, tvTop + 6f), Size(w - 28f, tvH - 12f), CornerRadius(4f, 4f))
    val spriteX = x - st.kind.halfW + 14f + ((timeSec * 26f) % (w - 48f).coerceAtLeast(12f))
    drawRect(Color(0xFFFFEB3B), Offset(spriteX, tvTop + tvH * 0.45f), Size(9f, 9f))
    drawCircle(Color(0xFF78909C), 4.6f, Offset(x + st.kind.halfW - 11f, tvTop + 18f))
    drawCircle(Color(0xFF78909C), 4.6f, Offset(x + st.kind.halfW - 11f, tvTop + 34f))
    drawLine(Color(0xFFB0BEC5), Offset(x - 12f, tvTop), Offset(x - 24f, top), strokeWidth = 2.4f)
    drawLine(Color(0xFFB0BEC5), Offset(x + 12f, tvTop), Offset(x + 24f, top), strokeWidth = 2.4f)
    drawRoundRect(Color(0xFF141820), Offset(x - st.kind.halfW, tvTop), Size(w, tvH), CornerRadius(6f, 6f), style = Stroke(width = 2.2f))
}

private fun DrawScope.drawSmartTvObj(st: HomeObjectState, timeSec: Float) {
    val x = st.centerX
    val top = st.topY + st.bounceY
    val w = st.kind.halfW * 2f
    val bot = top + st.kind.height
    val standH = 46f
    val pedH = 14f
    // Modern low-profile media stand + pedestal + wide 4K flatscreen resting flush on pedestal
    drawRoundRect(Color(0xFF1F242E), Offset(x - st.kind.halfW + 6f, bot - standH), Size(w - 12f, standH), CornerRadius(4f, 4f))
    drawRect(Color(0xFF37474F), Offset(x - st.kind.halfW + 12f, bot - standH + 12f), Size(w * 0.40f, 18f))
    drawRect(Color(0xFF37474F), Offset(x + 8f, bot - standH + 12f), Size(w * 0.36f, 18f))
    drawRect(Color(0xFF455A64), Offset(x - 10f, bot - standH - pedH), Size(20f, pedH))
    // 4K Screen Panel
    val screenH = (bot - standH - pedH - top).coerceAtLeast(56f)
    drawRoundRect(Color(0xFF0D1017), Offset(x - st.kind.halfW, top), Size(w, screenH), CornerRadius(5f, 5f))
    val showHue = ((timeSec * 0.35f).toInt() % 3)
    val screenBrush = when (showHue) {
        0 -> Brush.linearGradient(listOf(Color(0xFF1565C0), Color(0xFF00ACC1)))
        1 -> Brush.linearGradient(listOf(Color(0xFF6A1B9A), Color(0xFFFF4081)))
        else -> Brush.linearGradient(listOf(Color(0xFF2E7D32), Color(0xFFFFB300)))
    }
    drawRoundRect(screenBrush, Offset(x - st.kind.halfW + 5f, top + 5f), Size(w - 10f, screenH - 10f), CornerRadius(3f, 3f))
    val barW = 22f + abs(sin(timeSec * 3f)) * (w * 0.45f)
    drawRect(Color.White.copy(alpha = 0.28f), Offset(x - st.kind.halfW + 10f, top + screenH - 16f), Size(barW, 6f))
    drawRoundRect(Color(0xFF141820), Offset(x - st.kind.halfW, top), Size(w, screenH), CornerRadius(5f, 5f), style = Stroke(width = 2.2f))
}

private fun DrawScope.drawGamingPcObj(st: HomeObjectState, timeSec: Float) {
    val x = st.centerX
    val top = st.topY + st.bounceY
    val w = st.kind.halfW * 2f
    val bot = top + st.kind.height
    val deskSurfaceY = bot - 62f
    // Ergonomic steel gaming desk top & sturdy legs
    drawRect(Color(0xFF263238), Offset(x - st.kind.halfW, deskSurfaceY), Size(w, 10f))
    drawRect(Color(0xFF1A1E24), Offset(x - st.kind.halfW + 5f, deskSurfaceY + 10f), Size(8f, 52f))
    drawRect(Color(0xFF1A1E24), Offset(x + st.kind.halfW - 13f, deskSurfaceY + 10f), Size(8f, 52f))
    // Monitor stand + dual glowing monitors directly on desk
    val monH = 54f
    val monTop = (deskSurfaceY - monH - 12f).coerceAtLeast(top + 4f)
    drawRect(Color(0xFF37474F), Offset(x - 40f, deskSurfaceY - 12f), Size(8f, 12f))
    drawRect(Color(0xFF37474F), Offset(x - 2f, deskSurfaceY - 12f), Size(8f, 12f))
    drawRect(Color(0xFF00E5FF), Offset(x - st.kind.halfW + 6f, monTop), Size(38f, monH))
    drawRect(Color(0xFFE040FB), Offset(x - 14f, monTop), Size(38f, monH))
    drawRect(Color(0xFF0E1218), Offset(x - st.kind.halfW + 6f, monTop), Size(38f, monH), style = Stroke(width = 2.5f))
    drawRect(Color(0xFF0E1218), Offset(x - 14f, monTop), Size(38f, monH), style = Stroke(width = 2.5f))
    // RGB PC Tower standing directly on right side of desk
    val towerH = 62f
    drawRoundRect(Color(0xFF141820), Offset(x + 30f, deskSurfaceY - towerH), Size(26f, towerH), CornerRadius(3f, 3f))
    val rgb = if ((timeSec * 2.5f).toInt() % 2 == 0) Color(0xFF76FF03) else Color(0xFF00E5FF)
    drawCircle(rgb, 6.5f, Offset(x + 43f, deskSurfaceY - towerH + 20f))
    drawCircle(Color(0xFFFF4081), 6.5f, Offset(x + 43f, deskSurfaceY - towerH + 42f))
    drawRoundRect(Color(0xFF0A0C10), Offset(x + 30f, deskSurfaceY - towerH), Size(26f, towerH), CornerRadius(3f, 3f), style = Stroke(width = 2f))
}

private fun DrawScope.drawStereoDeckObj(st: HomeObjectState, timeSec: Float, activePulse: Boolean) {
    val x = st.centerX
    val top = st.topY + st.bounceY
    val w = st.kind.halfW * 2f
    val h = st.kind.height
    drawRoundRect(Color(0xFF1B1F27), Offset(x - st.kind.halfW, top), Size(w, h), CornerRadius(5f, 5f))
    drawLine(Color(0xFF37474F), Offset(x - st.kind.halfW + 4f, top + h * 0.44f), Offset(x + st.kind.halfW - 4f, top + h * 0.44f), strokeWidth = 2.5f)
    for (b in 0..5) {
        val amp = if (activePulse) 26f else 15f
        val level = 7f + abs(sin(timeSec * 7f + b * 1.0f)) * amp
        val barCol = if (b >= 4) Color(0xFFFF1744) else if (b >= 3) Color(0xFFFFAB00) else Color(0xFF00E676)
        drawRect(barCol, Offset(x - 27f + b * 9.5f, top + h * 0.39f - level), Size(6.5f, level))
    }
    drawCircle(Color(0xFF263238), 14f, Offset(x - 17f, top + h * 0.72f))
    drawCircle(Color(0xFF263238), 14f, Offset(x + 17f, top + h * 0.72f))
    drawCircle(Color(0xFF37474F), 5f, Offset(x - 17f, top + h * 0.72f))
    drawCircle(Color(0xFF37474F), 5f, Offset(x + 17f, top + h * 0.72f))
    drawRoundRect(Color(0xFF0E1116), Offset(x - st.kind.halfW, top), Size(w, h), CornerRadius(5f, 5f), style = Stroke(width = 2.2f))
}

private fun DrawScope.drawBoxFanObj(st: HomeObjectState, timeSec: Float) {
    val x = st.centerX
    val top = st.topY + st.bounceY
    val w = st.kind.halfW * 2f
    val h = st.kind.height
    drawRoundRect(Color(0xFF78909C), Offset(x - st.kind.halfW, top), Size(w, h), CornerRadius(5f, 5f))
    drawCircle(Color(0xFF263238), 21f, Offset(x, top + h * 0.5f))
    val angle = timeSec * 16f
    for (blade in 0..2) {
        val a = angle + blade * (2f * PI / 3f).toFloat()
        drawLine(Color(0xFFCFD8DC), Offset(x, top + h * 0.5f), Offset(x + cos(a) * 18f, top + h * 0.5f + sin(a) * 18f), strokeWidth = 4.6f, cap = StrokeCap.Round)
    }
    drawRoundRect(Color(0xFF1B242A), Offset(x - st.kind.halfW, top), Size(w, h), CornerRadius(5f, 5f), style = Stroke(width = 2.2f))
}

private fun DrawScope.drawAlarmRadioObj(
    st: HomeObjectState,
    timeSec: Float,
    textMeasurer: TextMeasurer,
    textCache: CanvasTextCache? = null,
) {
    val x = st.centerX
    val top = st.topY + st.bounceY
    val w = st.kind.halfW * 2f
    val h = st.kind.height
    drawRoundRect(Color(0xFF1B1F27), Offset(x - st.kind.halfW, top), Size(w, h), CornerRadius(4f, 4f))
    drawRect(Color(0xFF0A0D12), Offset(x - st.kind.halfW + 4f, top + 6f), Size(w - 8f, h - 12f))
    val blink = if ((timeSec * 2f).toInt() % 2 == 0) Color(0xFFFF1744) else Color(0xFFD50000)
    val digits = textCache?.measure(textMeasurer, "04:20", 8.5f, true, Color.White)
        ?: textMeasurer.measure(
            text = "04:20",
            style = TextStyle(color = blink, fontSize = 8.5.sp, fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold),
        )
    drawText(digits, color = blink, topLeft = Offset(x - digits.size.width * 0.5f, top + (h - digits.size.height) * 0.5f))
}

private fun DrawScope.drawTurntableObj(st: HomeObjectState, timeSec: Float) {
    val x = st.centerX
    val top = st.topY + st.bounceY
    val w = st.kind.halfW * 2f
    val h = st.kind.height
    // Tall flight-case stand + dual-turntable mixer top scaled to 84x112
    drawRoundRect(Color(0xFF263238), Offset(x - st.kind.halfW + 5f, top + 28f), Size(w - 10f, h - 28f), CornerRadius(4f, 4f))
    drawRoundRect(Color(0xFF37474F), Offset(x - st.kind.halfW, top), Size(w, 30f), CornerRadius(4f, 4f))
    drawCircle(Color(0xFF101216), 11.5f, Offset(x - 19f, top + 15f))
    drawCircle(Color(0xFF101216), 11.5f, Offset(x + 19f, top + 15f))
    val armAngle = timeSec * 4f
    drawCircle(Color(0xFFFF5252), 3.6f, Offset(x - 19f + cos(armAngle) * 4f, top + 15f + sin(armAngle) * 4f))
    drawCircle(Color(0xFF00E5FF), 3.6f, Offset(x + 19f - cos(armAngle) * 4f, top + 15f + sin(armAngle) * 4f))
    drawRoundRect(Color(0xFF0E1116), Offset(x - st.kind.halfW, top), Size(w, 30f), CornerRadius(4f, 4f), style = Stroke(width = 2f))
}

private fun DrawScope.drawBoomboxObj(
    st: HomeObjectState,
    timeSec: Float,
    isPlaying: Boolean,
    station: LaRadioStation,
) {
    val x = st.centerX
    val top = st.topY + st.bounceY
    val w = st.kind.halfW * 2f
    val h = st.kind.height
    val accent = parseHexColor(station.accentColorHex)

    if (isPlaying) {
        drawCircle(
            brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.25f), Color.Transparent), Offset(x, top + h * 0.45f), 70f),
            radius = 70f,
            center = Offset(x, top + h * 0.45f),
        )
    }
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF607D8B), Color(0xFF37474F))),
        topLeft = Offset(x - st.kind.halfW, top + 10f),
        size = Size(w, h - 10f),
        cornerRadius = CornerRadius(5f, 5f),
    )
    // Chrome handle
    drawRect(Color(0xFFB0BEC5), Offset(x - st.kind.halfW + 8f, top), Size(w - 16f, 10f), style = Stroke(width = 3.2f))
    val wooferPulse = if (isPlaying) 1.8f * abs(sin(timeSec * 9f)) else 0f
    drawCircle(Color(0xFF1C2329), 13.5f + wooferPulse, Offset(x - 23f, top + h * 0.60f))
    drawCircle(Color(0xFF37474F), 6f, Offset(x - 23f, top + h * 0.60f))
    drawCircle(Color(0xFF1C2329), 13.5f + wooferPulse, Offset(x + 23f, top + h * 0.60f))
    drawCircle(Color(0xFF37474F), 6f, Offset(x + 23f, top + h * 0.60f))
    // Center cassette deck + LA Radio LED tuner bar
    drawRect(Color(0xFF12161E), Offset(x - 7f, top + 18f), Size(14f, 22f))
    val ledLevel = if (isPlaying) (sin(timeSec * 8f) * 0.5f + 0.5f) else 0.15f
    drawRect(accent, Offset(x - 5f, top + 34f - ledLevel * 11f), Size(10f, 5f + ledLevel * 11f))

    if (isPlaying) {
        val floatProgress = (timeSec * 0.7f) % 1f
        val noteX = x + sin(timeSec * 4.5f) * 15f
        val noteY = top - 6f - floatProgress * 36f
        val noteAlpha = (1f - floatProgress).coerceIn(0f, 1f)
        drawCircle(accent.copy(alpha = noteAlpha), 4.5f, Offset(noteX, noteY))
        drawLine(accent.copy(alpha = noteAlpha), Offset(noteX + 4f, noteY), Offset(noteX + 4f, noteY - 12f), strokeWidth = 2.4f)
        drawLine(accent.copy(alpha = noteAlpha), Offset(noteX + 4f, noteY - 12f), Offset(noteX + 11f, noteY - 8.5f), strokeWidth = 2.6f)
    }
}

internal fun DrawScope.drawApartmentBricks(
    bricks: List<ApartmentBrick>,
    floorY: Float,
) {
    bricks.forEach { b ->
        if (b.state == BrickFlightState.ON_FLOOR || b.state == BrickFlightState.FLYING_IN) {
            val h = (floorY - b.y).coerceAtLeast(0f)
            val s = (1f - h / 200f).coerceIn(0.35f, 1f)
            drawOval(Color.Black.copy(alpha = 0.36f * s), Offset(b.x - 13f * s, floorY - 3.5f), Size(26f * s, 7f))
        }
        rotate(degrees = b.rotDeg, pivot = Offset(b.x, b.y)) {
            drawRoundRect(Color(0xFFB71C1C), Offset(b.x - 12f, b.y - 6.5f), Size(24f, 13f), CornerRadius(2.5f, 2.5f))
            drawRect(Color(0xFF8E1313), Offset(b.x - 7f, b.y - 3.5f), Size(6f, 3.5f))
            drawRect(Color(0xFF8E1313), Offset(b.x + 2f, b.y - 3.5f), Size(6f, 3.5f))
            drawRoundRect(Color(0xFF1A0E0E), Offset(b.x - 12f, b.y - 6.5f), Size(24f, 13f), CornerRadius(2.5f, 2.5f), style = Stroke(width = 1.8f))
            if (b.state == BrickFlightState.HELD_BY_PLAYER) {
                drawRoundRect(Color(0xFFFFD54F), Offset(b.x - 14f, b.y - 8.5f), Size(28f, 17f), CornerRadius(3f, 3f), style = Stroke(width = 2f))
            }
        }
    }
}

internal fun DrawScope.drawApartmentFoodObjects(
    foods: List<ApartmentFoodObject>,
    floorY: Float,
) {
    foods.forEach { f ->
        if (f.state == FoodObjState.ON_FLOOR || f.state == FoodObjState.FLYING) {
            val h = (floorY - f.y).coerceAtLeast(0f)
            val s = (1f - h / 220f).coerceIn(0.35f, 1f)
            drawOval(Color.Black.copy(alpha = 0.34f * s), Offset(f.x - 14f * s, floorY - 3.5f), Size(28f * s, 7f))
        }
        rotate(degrees = f.rotDeg, pivot = Offset(f.x, f.y)) {
            drawConsumablePixelSprite(
                itemId = f.itemId,
                center = Offset(f.x, f.y),
                sizePx = 32f,
            )
            if (f.state == FoodObjState.HELD_BY_PLAYER) {
                drawRoundRect(
                    color = Color(0xFF4ADE80),
                    topLeft = Offset(f.x - 18f, f.y - 18f),
                    size = Size(36f, 36f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 2f),
                )
            }
        }
    }
}

internal fun DrawScope.drawNightEmissiveLightPools(
    ragdoll: RagdollPhysics,
    lightToggles: Map<HomeObjectKind, Boolean>,
    globalLight: GlobalLightProperties,
    timeSec: Float,
    isSleeping: Boolean,
    visibleLeft: Float,
    visibleRight: Float,
) {
    val boost = globalLight.indoorLampBoost
    if (boost < 0.35f) return
    val sleepDamp = if (isSleeping) 0.42f else 1.0f
    val nightStrength = ((boost - 0.30f) / 0.70f).coerceIn(0f, 1f) * sleepDamp

    val emissiveSpecs = listOf(
        Triple(HomeObjectKind.FLOOR_LAMP, Color(0xFFFFD54F), 165f),
        Triple(HomeObjectKind.CRATE_LAMP, Color(0xFFFFB74D), 140f),
        Triple(HomeObjectKind.LAVA_LAMP, Color(0xFFE040FB), 108f),
        Triple(HomeObjectKind.NEON_SIGN, Color(0xFFFF1744), 130f),
        Triple(HomeObjectKind.NEON_CLOCK, Color(0xFF00E5FF), 88f),
        Triple(HomeObjectKind.STREET_SHRINE, Color(0xFFFFCA28), 112f),
        Triple(HomeObjectKind.SMART_TV, Color(0xFF40C4FF), 135f),
        Triple(HomeObjectKind.ARCADE_TV, Color(0xFF00ACC1), 105f),
        Triple(HomeObjectKind.GAMING_PC, Color(0xFF00E5FF), 120f),
    )

    for ((kind, glowColor, baseRadius) in emissiveSpecs) {
        val st = ragdoll.homeObjects[kind] ?: continue
        val isLit = lightToggles[kind] ?: true
        if (!isLit) continue
        val cx = st.centerX
        if (cx + baseRadius < visibleLeft || cx - baseRadius > visibleRight) continue
        val cy = st.topY + st.bounceY + kind.height * 0.35f
        val pulse = 0.90f + 0.10f * sin(timeSec * 3.8f + kind.ordinal)
        val radius = baseRadius * (0.78f + 0.35f * nightStrength)
        val alpha = (0.28f * nightStrength * pulse).coerceIn(0f, 0.34f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(glowColor.copy(alpha = alpha), Color.Transparent),
                center = Offset(cx, cy),
                radius = radius,
            ),
            radius = radius,
            center = Offset(cx, cy),
        )
    }
}


