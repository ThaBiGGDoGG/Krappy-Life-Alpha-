package com.example.ui.ragdoll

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
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import com.example.simulation.NpcActorActivity
import com.example.simulation.NpcActorRole
import com.example.simulation.NpcLiveActor
import com.example.simulation.RagdollPhysics
import com.example.ui.components.parseHexColor
import com.example.ui.theme.SilkscreenFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin

class CanvasTextCache {
    private val map = HashMap<String, TextLayoutResult>(64)

    fun measure(
        textMeasurer: TextMeasurer,
        text: String,
        fontSizeSp: Float,
        bold: Boolean = true,
        color: Color = Color.White,
        maxWidthPx: Int = Int.MAX_VALUE,
    ): TextLayoutResult {
        val key = "$text|$fontSizeSp|$bold|${color.value}|$maxWidthPx"
        return map[key] ?: run {
            if (map.size >= 96) map.clear()
            val measured = if (maxWidthPx == Int.MAX_VALUE) {
                textMeasurer.measure(
                    text = text,
                    style = TextStyle(
                        color = color,
                        fontSize = fontSizeSp.sp,
                        fontFamily = SilkscreenFamily,
                        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                    ),
                )
            } else {
                textMeasurer.measure(
                    text = text,
                    style = TextStyle(
                        color = color,
                        fontSize = fontSizeSp.sp,
                        fontFamily = SilkscreenFamily,
                        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                    ),
                    constraints = Constraints(maxWidth = maxWidthPx.coerceAtLeast(100)),
                )
            }
            map[key] = measured
            measured
        }
    }
}

internal val NPC_SKIN_TONES = listOf(
    Color(0xFFDAB08E),
    Color(0xFFC6986F),
    Color(0xFF8D5B3C),
    Color(0xFF5A3825),
)

internal fun skinShadeOf(skin: Color): Color = Color(
    red = (skin.red * 0.78f).coerceIn(0f, 1f),
    green = (skin.green * 0.76f).coerceIn(0f, 1f),
    blue = (skin.blue * 0.74f).coerceIn(0f, 1f),
    alpha = skin.alpha,
)

/**
 * Renders any 15-node [RagdollPhysics] NPC (Neighbor, LAPD Officer, Det. Aluotto, SWAT, Dasher)
 * using the exact same articulated 3D ragdoll anatomy, proportions, shading, and animations as Krappy.
 */
internal fun DrawScope.drawNpcRagdoll3D(
    ragdoll: RagdollPhysics,
    floorY: Float,
    role: NpcActorRole,
    displayName: String,
    primaryColor: Color,
    accentColor: Color,
    skinToneIdx: Int,
    hatStyle: String,
    isAluotto: Boolean = false,
    seedId: Long = 0L,
    deliveryBagAccentHex: String? = null,
    isHoldingCarryingObj: Boolean = false,
    timeSec: Float,
    textMeasurer: TextMeasurer,
    showNamePill: Boolean = true,
    textCache: CanvasTextCache? = null,
) {
    if (ragdoll.nodes.size != 15) return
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

    val outlineColor = Color(0xFF0A0C10)
    val skin = if (isAluotto) {
        Color(0xFFDFB595)
    } else {
        NPC_SKIN_TONES[skinToneIdx.coerceIn(0, NPC_SKIN_TONES.lastIndex)]
    }
    val skinShade = skinShadeOf(skin)
    val isFlailing = ragdoll.isGrabbed() || ragdoll.currentSpeed() > 7.5f

    // Ground shadow matched to Krappy
    val shadowScale = (1f - ((floorY - pelvis.y) / 360f)).coerceIn(0.3f, 1.1f)
    drawOval(
        brush = Brush.radialGradient(
            listOf(Color.Black.copy(alpha = 0.48f * shadowScale), Color.Transparent),
            center = Offset(pelvis.x, floorY),
            radius = 50f * shadowScale,
        ),
        topLeft = Offset(pelvis.x - 48f * shadowScale, floorY - 9f),
        size = Size(96f * shadowScale, 18f),
    )

    // 1. Articulated 3D Legs + Role-styled Sneakers/Boots (identical bone structure to Krappy)
    val (pantsColor, pantsAccent) = when {
        isAluotto -> Color(0xFF232830) to Color(0xFF3A414E)
        role == NpcActorRole.POLICE -> Color(0xFF142138) to Color(0xFF223659)
        role == NpcActorRole.SWAT -> Color(0xFF1A1E26) to Color(0xFF2E3543)
        role == NpcActorRole.DASHER -> Color(0xFF263238) to Color(0xFF455A64)
        else -> Color(0xFF1F2633) to Color(0xFF39465E)
    }
    val isBaggy = role == NpcActorRole.NEIGHBOR && (seedId % 2L == 0L)
    val thighThick = if (isBaggy) 26f else 24f
    val shinThick = if (isBaggy) 24f else 22f
    draw3DLimb(lHip, lKn, thighThick, pantsColor, pantsAccent, outlineColor)
    draw3DLimb(lKn, lFt, shinThick, pantsColor, pantsAccent, outlineColor)
    draw3DLimb(rHip, rKn, thighThick, pantsColor, pantsAccent, outlineColor)
    draw3DLimb(rKn, rFt, shinThick, pantsColor, pantsAccent, outlineColor)

    if (role == NpcActorRole.SWAT) {
        drawRoundRect(Color(0xFF0E1016), Offset(lKn.x - 10f, lKn.y - 8f), Size(20f, 16f), CornerRadius(5f, 5f))
        drawRoundRect(Color(0xFF0E1016), Offset(rKn.x - 10f, rKn.y - 8f), Size(20f, 16f), CornerRadius(5f, 5f))
    } else if (role == NpcActorRole.NEIGHBOR && seedId % 3L == 1L) {
        drawLine(accentColor, lHip, lFt, strokeWidth = 3f)
        drawLine(accentColor, rHip, rFt, strokeWidth = 3f)
    }

    val (shoeColor, shoeAccent) = when (role) {
        NpcActorRole.POLICE, NpcActorRole.SWAT -> Color(0xFF14161D) to Color(0xFF37474F)
        NpcActorRole.DASHER -> Color(0xFFECEFF1) to primaryColor
        NpcActorRole.NEIGHBOR -> Color(0xFF262B36) to accentColor
    }
    draw3DSneaker(
        foot = lFt,
        knee = lKn,
        primary = shoeColor,
        accent = shoeAccent,
        outline = outlineColor,
        steelToe = role == NpcActorRole.SWAT,
        goldTrim = isAluotto,
    )
    draw3DSneaker(
        foot = rFt,
        knee = rKn,
        primary = shoeColor,
        accent = shoeAccent,
        outline = outlineColor,
        steelToe = role == NpcActorRole.SWAT,
        goldTrim = isAluotto,
    )

    // 2. Left Arm (sleeve + forearm/glove)
    val sleeveColor = when {
        isAluotto -> Color(0xFF2B313B)
        role == NpcActorRole.SWAT -> Color(0xFF1A1E26)
        role == NpcActorRole.POLICE -> Color(0xFF142138)
        else -> primaryColor
    }
    val sleeveAccent = when {
        isAluotto -> Color(0xFF3E4654)
        role == NpcActorRole.SWAT -> Color(0xFF2D3544)
        role == NpcActorRole.POLICE -> Color(0xFF223659)
        else -> accentColor
    }
    draw3DLimb(lSh, lEl, 19f, sleeveColor, sleeveAccent, outlineColor)
    when (role) {
        NpcActorRole.SWAT -> drawCharacterForearm(lEl, lHa, Color(0xFF1B2028), Color(0xFF0E1116), Color(0xFF14161C), outlineColor, gloved = true)
        NpcActorRole.POLICE -> drawCharacterForearm(lEl, lHa, sleeveColor, sleeveAccent, skin, outlineColor, gloved = false)
        NpcActorRole.DASHER -> drawCharacterForearm(lEl, lHa, sleeveColor, sleeveAccent, skin, outlineColor, gloved = false)
        NpcActorRole.NEIGHBOR -> {
            if (seedId % 2L == 0L) {
                draw3DLimb(lEl, lHa, 18f, sleeveColor, sleeveAccent, outlineColor)
                drawCircle(skinShade, 10f, lHa)
                drawCircle(skin, 8.5f, lHa)
                drawCircle(outlineColor, 9.5f, lHa, style = Stroke(width = 2.4f))
            } else {
                drawTattooedForearm(lEl, lHa, skin, skinShade, outlineColor)
            }
        }
    }

    // 3. Angled 3D Torso (64f wide, identical silhouette & bevel highlight to Krappy)
    val torsoAngle = atan2(pelvis.y - neck.y, pelvis.x - neck.x) * 180f / PI.toFloat() - 90f
    val torsoMid = Offset((neck.x + pelvis.x) * 0.5f, (neck.y + pelvis.y) * 0.5f)
    rotate(degrees = torsoAngle, pivot = torsoMid) {
        val tw = if (role == NpcActorRole.SWAT) 68f else 64f
        val th = hypot(pelvis.x - neck.x, pelvis.y - neck.y).coerceIn(55f, 92f)
        val topLeft = Offset(torsoMid.x - tw * 0.5f, torsoMid.y - th * 0.5f)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(sleeveColor, sleeveColor.copy(alpha = 0.92f), Color(0xFF0A0B0F)),
                startX = topLeft.x,
                endX = topLeft.x + tw,
            ),
            topLeft = topLeft,
            size = Size(tw, th),
            cornerRadius = CornerRadius(9f, 9f),
        )
        drawRect(
            color = Color.White.copy(alpha = 0.13f),
            topLeft = Offset(topLeft.x + 5f, topLeft.y + 4f),
            size = Size(13f, th - 8f),
        )

        when {
            isAluotto -> {
                val collar = Path().apply {
                    moveTo(torsoMid.x - 12f, topLeft.y)
                    lineTo(torsoMid.x + 12f, topLeft.y)
                    lineTo(torsoMid.x, topLeft.y + 34f)
                    close()
                }
                drawPath(collar, Color(0xFFF3F5F8))
                drawLine(Color(0xFF1B2E4B), Offset(torsoMid.x, topLeft.y + 6f), Offset(torsoMid.x, topLeft.y + 42f), strokeWidth = 6f)
                drawOval(Color(0xFFFFD54F), Offset(torsoMid.x - 22f, topLeft.y + 18f), Size(12f, 15f))
                drawOval(Color(0xFF1A237E), Offset(torsoMid.x - 19f, topLeft.y + 22f), Size(6f, 6f))
                drawOval(outlineColor, Offset(torsoMid.x - 22f, topLeft.y + 18f), Size(12f, 15f), style = Stroke(width = 1.6f))
                drawRect(Color(0xFF161312), Offset(topLeft.x + 2f, topLeft.y + th - 14f), Size(tw - 4f, 8f))
                drawRect(Color(0xFFCFD8DC), Offset(torsoMid.x - 4f, topLeft.y + th - 13f), Size(8f, 6f))
            }
            role == NpcActorRole.SWAT -> {
                drawRoundRect(Color(0xFF101318), Offset(topLeft.x + 6f, topLeft.y + 7f), Size(tw - 12f, th - 24f), CornerRadius(5f, 5f))
                drawRect(Color(0xFF2C3340), Offset(topLeft.x + 10f, topLeft.y + 36f), Size(18f, 15f))
                drawRect(Color(0xFF2C3340), Offset(topLeft.x + tw - 28f, topLeft.y + 36f), Size(18f, 15f))
                val swatTag = textCache?.measure(textMeasurer, "SWAT", 8.5f, true, Color.White)
                    ?: textMeasurer.measure(
                        text = "SWAT",
                        style = TextStyle(color = Color.White, fontSize = 8.5.sp, fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold),
                    )
                drawText(swatTag, topLeft = Offset(torsoMid.x - swatTag.size.width * 0.5f, topLeft.y + 14f))
                drawRect(Color(0xFF0E1015), Offset(topLeft.x + 2f, topLeft.y + th - 14f), Size(tw - 4f, 9f))
            }
            role == NpcActorRole.POLICE -> {
                drawOval(Color(0xFFFFD54F), Offset(torsoMid.x - 21f, topLeft.y + 16f), Size(11f, 14f))
                drawOval(outlineColor, Offset(torsoMid.x - 21f, topLeft.y + 16f), Size(11f, 14f), style = Stroke(width = 1.6f))
                drawRect(Color(0xFFE0E0E0), Offset(torsoMid.x + 7f, topLeft.y + 19f), Size(15f, 5.5f))
                drawRect(Color(0xFF13151B), Offset(topLeft.x + 1f, topLeft.y + th - 14f), Size(tw - 2f, 10f))
                drawRect(Color(0xFFFFD54F), Offset(torsoMid.x - 5f, topLeft.y + th - 13f), Size(10f, 8f))
            }
            role == NpcActorRole.DASHER -> {
                drawRect(Color.White.copy(alpha = 0.92f), Offset(topLeft.x + 4f, topLeft.y + th * 0.28f), Size(tw - 8f, 7f))
                drawLine(Color(0xFFE0E0E0), Offset(torsoMid.x, topLeft.y + 4f), Offset(torsoMid.x, topLeft.y + th - 6f), strokeWidth = 2.5f)
            }
            else -> {
                // Streetwear hoodie / jacket with chest stripe, drawstrings & kangaroo pocket
                drawRect(accentColor, Offset(topLeft.x + 2f, topLeft.y + th * 0.30f), Size(tw - 4f, 6.5f))
                drawLine(Color(0xFFE0E0E0), Offset(torsoMid.x - 7f, topLeft.y + 3f), Offset(torsoMid.x - 7f, topLeft.y + 20f), strokeWidth = 2.2f)
                drawLine(Color(0xFFE0E0E0), Offset(torsoMid.x + 7f, topLeft.y + 3f), Offset(torsoMid.x + 7f, topLeft.y + 20f), strokeWidth = 2.2f)
                drawRoundRect(
                    Color.Black.copy(alpha = 0.22f),
                    Offset(torsoMid.x - 18f, topLeft.y + th * 0.56f),
                    Size(36f, 20f),
                    CornerRadius(4f, 4f),
                )
            }
        }

        drawRoundRect(
            color = outlineColor,
            topLeft = topLeft,
            size = Size(tw, th),
            cornerRadius = CornerRadius(9f, 9f),
            style = Stroke(width = 3f),
        )
    }

    // 4. Right Arm (matches left arm style)
    draw3DLimb(rSh, rEl, 19f, sleeveColor, sleeveAccent, outlineColor)
    when (role) {
        NpcActorRole.SWAT -> drawCharacterForearm(rEl, rHa, Color(0xFF1B2028), Color(0xFF0E1116), Color(0xFF14161C), outlineColor, gloved = true)
        NpcActorRole.POLICE -> drawCharacterForearm(rEl, rHa, sleeveColor, sleeveAccent, skin, outlineColor, gloved = false)
        NpcActorRole.DASHER -> drawCharacterForearm(rEl, rHa, sleeveColor, sleeveAccent, skin, outlineColor, gloved = false)
        NpcActorRole.NEIGHBOR -> {
            if (seedId % 2L == 0L) {
                draw3DLimb(rEl, rHa, 18f, sleeveColor, sleeveAccent, outlineColor)
                drawCircle(skinShade, 10f, rHa)
                drawCircle(skin, 8.5f, rHa)
                drawCircle(outlineColor, 9.5f, rHa, style = Stroke(width = 2.4f))
            } else {
                drawTattooedForearm(rEl, rHa, skin, skinShade, outlineColor)
            }
        }
    }

    // Held props anchored directly to ragdoll hands!
    when {
        role == NpcActorRole.SWAT && !isHoldingCarryingObj -> {
            val midX = (lHa.x + rHa.x) * 0.5f
            val midY = (lHa.y + rHa.y) * 0.5f
            drawRoundRect(Color(0xFF11141B), Offset(midX - 36f, midY - 9f), Size(72f, 17f), CornerRadius(5f, 5f))
            drawRect(Color(0xFF37474F), Offset(midX - 36f, midY - 9f), Size(11f, 17f))
            drawRoundRect(outlineColor, Offset(midX - 36f, midY - 9f), Size(72f, 17f), CornerRadius(5f, 5f), style = Stroke(width = 2f))
        }
        role == NpcActorRole.POLICE && !isAluotto && !isHoldingCarryingObj -> {
            val flashDir = if (ragdoll.lookDirectionBias >= 0f) 1f else -1f
            val beamLen = 96f
            val flashAngle = sin(timeSec * 2.5f) * 0.16f
            val beam = Path().apply {
                moveTo(lHa.x + flashDir * 6f, lHa.y)
                lineTo(lHa.x + flashDir * beamLen, lHa.y + sin(flashAngle) * 20f - 20f)
                lineTo(lHa.x + flashDir * beamLen, lHa.y + sin(flashAngle) * 20f + 20f)
                close()
            }
            drawPath(
                beam,
                Brush.horizontalGradient(
                    listOf(Color(0xFFFFF9C4).copy(alpha = 0.24f), Color.Transparent),
                    startX = lHa.x,
                    endX = lHa.x + flashDir * beamLen,
                ),
            )
            drawRect(Color(0xFF8D6E63), Offset(rHa.x - 8f, rHa.y - 10f), Size(15f, 19f))
        }
        role == NpcActorRole.DASHER -> {
            val bagColor = deliveryBagAccentHex?.let { parseHexColor(it) } ?: accentColor
            drawRoundRect(bagColor, Offset(lHa.x - 16f, lHa.y - 4f), Size(32f, 30f), CornerRadius(5f, 5f))
            drawLine(Color.White, Offset(lHa.x - 12f, lHa.y + 6f), Offset(lHa.x + 12f, lHa.y + 6f), strokeWidth = 3.5f)
            drawRoundRect(outlineColor, Offset(lHa.x - 16f, lHa.y - 4f), Size(32f, 30f), CornerRadius(5f, 5f), style = Stroke(width = 2.2f))
        }
    }

    // 5. Angled 3D Head (exact 56x54 size, shading, blinking eyes, gaze, facial hair & hats as Krappy!)
    val headAngle = atan2(neck.y - head.y, neck.x - head.x) * 180f / PI.toFloat() - 90f
    rotate(degrees = headAngle, pivot = head) {
        val hw = 112f
        val hh = 108f
        val hTop = Offset(head.x - hw * 0.5f, head.y - hh * 0.5f)

        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(skin, skin, skinShade),
                startX = hTop.x,
                endX = hTop.x + hw,
            ),
            topLeft = hTop,
            size = Size(hw, hh),
            cornerRadius = CornerRadius(12f, 12f),
        )
        drawOval(Color.White.copy(alpha = 0.14f), Offset(hTop.x + 8f, hTop.y + 10f), Size(18f, 10f))
        drawRoundRect(outlineColor, hTop, Size(hw, hh), CornerRadius(12f, 12f), style = Stroke(width = 3f))

        val eyeY = head.y - 4f
        val lx = head.x - 11f
        val rx = head.x + 11f
        val isBlinking = !isFlailing && ((timeSec + seedId * 0.7f) % 4.1f) < 0.13f
        val pupilGazeX = ragdoll.lookDirectionBias * 2.4f

        if (isBlinking) {
            drawLine(outlineColor, Offset(lx - 5f, eyeY), Offset(lx + 5f, eyeY), strokeWidth = 3f)
            drawLine(outlineColor, Offset(rx - 5f, eyeY), Offset(rx + 5f, eyeY), strokeWidth = 3f)
        } else {
            drawCircle(Color.White, 5.2f, Offset(lx, eyeY))
            drawCircle(Color.White, 5.2f, Offset(rx, eyeY))
            drawCircle(outlineColor, 2.8f, Offset(lx + pupilGazeX, eyeY))
            drawCircle(outlineColor, 2.8f, Offset(rx + pupilGazeX, eyeY))
            drawCircle(Color.White, 1.0f, Offset(lx + pupilGazeX - 1f, eyeY - 1f))
            drawCircle(Color.White, 1.0f, Offset(rx + pupilGazeX - 1f, eyeY - 1f))
        }

        // Eyebrows & Nose bridge
        val browColor = if (isAluotto || hatStyle == "NONE") Color(0xFF2D2724) else Color(0xFF1F222A)
        val browTilt = if (role == NpcActorRole.POLICE || isAluotto) 2.2f else 0f
        drawLine(browColor, Offset(lx - 6f, eyeY - 10f - browTilt), Offset(lx + 5f, eyeY - 10f + browTilt), strokeWidth = 3f)
        drawLine(browColor, Offset(rx - 5f, eyeY - 10f + browTilt), Offset(rx + 6f, eyeY - 10f - browTilt), strokeWidth = 3f)
        drawLine(skinShade, Offset(head.x, eyeY + 1f), Offset(head.x - 1.5f, eyeY + 9f), strokeWidth = 2f)

        // Character-specific facial looks, glasses, hair & hats
        when {
            isAluotto -> {
                // Salt-and-pepper parted hair + silver temples + square jaw stubble + smirk
                val hairTop = hTop.y - 6f
                drawRoundRect(Color(0xFF3A3330), Offset(head.x - hw * 0.52f, hairTop), Size(hw * 1.04f, 18f), CornerRadius(9f, 9f))
                drawLine(Color(0xFF8E949E), Offset(head.x - 22f, hairTop + 8f), Offset(head.x - 22f, head.y - 5f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                drawLine(Color(0xFF8E949E), Offset(head.x + 22f, hairTop + 8f), Offset(head.x + 22f, head.y - 5f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                drawLine(Color(0xFF6B6562), Offset(head.x - 9f, hairTop + 5f), Offset(head.x + 15f, hairTop + 4f), strokeWidth = 2.2f)
                drawRoundRect(Color(0xFF6F6C6B).copy(alpha = 0.28f), Offset(head.x - 18f, head.y + 9f), Size(36f, 13f), CornerRadius(6f, 6f))
                drawLine(Color(0xFF4A3128), Offset(head.x - 7f, head.y + 13f), Offset(head.x + 6f, head.y + 11.5f), strokeWidth = 2.6f, cap = StrokeCap.Round)
            }
            role == NpcActorRole.SWAT -> {
                // Tactical balaclava + glowing cyan ballistic visor + heavy helmet
                drawRoundRect(Color(0xFF141820), Offset(head.x - 26f, head.y + 3f), Size(52f, 24f), CornerRadius(8f, 8f))
                drawRoundRect(Color(0xFF141820), Offset(head.x - 30f, head.y - 38f), Size(60f, 25f), CornerRadius(12f, 12f))
                drawRoundRect(Color(0xFF263238), Offset(head.x - 24f, head.y - 13f), Size(48f, 14f), CornerRadius(4f, 4f))
                drawRect(Color(0xFF00B0FF).copy(alpha = 0.80f), Offset(head.x - 20f, head.y - 10f), Size(18f, 9f))
                drawRect(Color(0xFF00B0FF).copy(alpha = 0.80f), Offset(head.x + 2f, head.y - 10f), Size(18f, 9f))
                drawRoundRect(outlineColor, Offset(head.x - 30f, head.y - 38f), Size(60f, 25f), CornerRadius(12f, 12f), style = Stroke(width = 2.6f))
            }
            role == NpcActorRole.POLICE -> {
                // Aviator sunglasses with lens glint + trim mustache + LAPD peaked cap
                drawRect(Color(0xFF141824).copy(alpha = 0.90f), Offset(lx - 9f, eyeY - 7f), Size(18f, 13f))
                drawRect(Color(0xFF141824).copy(alpha = 0.90f), Offset(rx - 9f, eyeY - 7f), Size(18f, 13f))
                drawLine(Color.White.copy(alpha = 0.25f), Offset(lx - 6f, eyeY - 5f), Offset(lx - 2f, eyeY + 4f), strokeWidth = 1.5f)
                drawLine(Color.White.copy(alpha = 0.25f), Offset(rx - 6f, eyeY - 5f), Offset(rx - 2f, eyeY + 4f), strokeWidth = 1.5f)
                drawRect(outlineColor, Offset(lx - 9f, eyeY - 7f), Size(18f, 13f), style = Stroke(width = 2.6f))
                drawRect(outlineColor, Offset(rx - 9f, eyeY - 7f), Size(18f, 13f), style = Stroke(width = 2.6f))
                drawLine(outlineColor, Offset(lx + 9f, eyeY - 2f), Offset(rx - 9f, eyeY - 2f), strokeWidth = 2.6f)
                drawRoundRect(Color(0xFF2D2520), Offset(head.x - 10f, head.y + 8f), Size(20f, 4.5f), CornerRadius(2f, 2f))
                drawLine(Color(0xFF4A3228), Offset(head.x - 6f, head.y + 15f), Offset(head.x + 6f, head.y + 15f), strokeWidth = 2.4f)

                drawRoundRect(Color(0xFF142138), Offset(head.x - 29f, head.y - 45f), Size(58f, 26f), CornerRadius(12f, 12f))
                drawRoundRect(Color(0xFF0A0D14), Offset(head.x - 32f, head.y - 23f), Size(64f, 7f), CornerRadius(3f, 3f))
                drawCircle(Color(0xFFFFD54F), 4.5f, Offset(head.x, head.y - 33f))
                drawRoundRect(outlineColor, Offset(head.x - 29f, head.y - 45f), Size(58f, 26f), CornerRadius(12f, 12f), style = Stroke(width = 2.6f))
            }
            role == NpcActorRole.DASHER -> {
                // Upbeat smile + earpiece headset + Door Smash cap
                drawArc(
                    color = Color(0xFF3A2C24),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(head.x - 9f, head.y + 7f),
                    size = Size(18f, 10f),
                    style = Stroke(width = 2.8f, cap = StrokeCap.Round),
                )
                drawRoundRect(Color(0xFF263238), Offset(head.x + 24f, head.y - 10f), Size(8f, 16f), CornerRadius(3f, 3f))
                drawLine(Color(0xFF263238), Offset(head.x + 26f, head.y + 4f), Offset(head.x + 12f, head.y + 11f), strokeWidth = 2f)
                drawEquippedHat(head, hw, "hat_snapback", primaryColor, Color(0xFFB71C1C), outlineColor)
            }
            else -> {
                // Neighbor individualized looks (hair, facial hair, shades & streetwear hats built like Krappy!)
                when {
                    displayName.contains("GLADYS", ignoreCase = true) -> {
                        // Silver-streaked curly crown hair + pearl earrings + warm smile
                        for (c in -2..2) {
                            drawCircle(Color(0xFF4E4A52), 11f, Offset(head.x + c * 10f, head.y - 24f))
                        }
                        drawCircle(Color(0xFFE0E0E0), 3.2f, Offset(head.x - 27f, head.y + 5f))
                        drawCircle(Color(0xFFE0E0E0), 3.2f, Offset(head.x + 27f, head.y + 5f))
                    }
                    displayName.contains("TINA", ignoreCase = true) -> {
                        // Sleek dark braids peeking under beanie + gold hoop earrings
                        drawLine(Color(0xFF181920), Offset(head.x - 24f, head.y - 14f), Offset(head.x - 27f, head.y + 20f), strokeWidth = 5f, cap = StrokeCap.Round)
                        drawLine(Color(0xFF181920), Offset(head.x + 24f, head.y - 14f), Offset(head.x + 27f, head.y + 20f), strokeWidth = 5f, cap = StrokeCap.Round)
                        drawCircle(Color(0xFFFFD54F), 4f, Offset(head.x - 27f, head.y + 6f), style = Stroke(width = 2f))
                        drawCircle(Color(0xFFFFD54F), 4f, Offset(head.x + 27f, head.y + 6f), style = Stroke(width = 2f))
                    }
                    displayName.contains("RAY", ignoreCase = true) -> {
                        // Salt-and-pepper goatee + laid-back shades
                        drawRoundRect(Color(0xFF787E88), Offset(head.x - 14f, head.y + 8f), Size(28f, 16f), CornerRadius(6f, 6f))
                        drawRect(Color(0xFF181C26), Offset(lx - 8f, eyeY - 6f), Size(16f, 11f))
                        drawRect(Color(0xFF181C26), Offset(rx - 8f, eyeY - 6f), Size(16f, 11f))
                        drawLine(outlineColor, Offset(lx + 8f, eyeY - 2f), Offset(rx - 8f, eyeY - 2f), strokeWidth = 2.4f)
                    }
                    else -> {
                        // Crisp fade goatee / chin beard + chain/grin
                        drawRoundRect(Color(0xFF1E2028), Offset(head.x - 11f, head.y + 10f), Size(22f, 14f), CornerRadius(5f, 5f))
                    }
                }
                drawLine(Color(0xFF3A2C24), Offset(head.x - 7f, head.y + 13f), Offset(head.x + 7f, head.y + 13f), strokeWidth = 2.6f)

                val mappedHat = when (hatStyle) {
                    "BEANIE" -> "hat_beanie"
                    "BUCKET" -> "hat_bucket"
                    "DURAG" -> "hat_durag"
                    "CAP" -> "hat_snapback"
                    else -> null
                }
                if (mappedHat != null) {
                    drawEquippedHat(head, hw, mappedHat, primaryColor, accentColor, outlineColor)
                }
            }
        }
    }

    if (showNamePill) {
        val tag = textCache?.measure(textMeasurer, displayName, 8f, true, Color.White)
            ?: textMeasurer.measure(
                text = displayName,
                style = TextStyle(color = Color.White, fontSize = 8.sp, fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold),
            )
        val tx = head.x - tag.size.width * 0.5f
        val ty = head.y - 66f
        drawRoundRect(
            color = Color(0xFF0B0E14).copy(alpha = 0.86f),
            topLeft = Offset(tx - 4f, ty - 2f),
            size = Size(tag.size.width + 8f, tag.size.height + 4f),
            cornerRadius = CornerRadius(3f, 3f),
        )
        drawText(tag, topLeft = Offset(tx, ty))
    }
}

internal fun DrawScope.drawNpcLiveActor3D(
    actor: NpcLiveActor,
    floorY: Float,
    timeSec: Float,
    textMeasurer: TextMeasurer,
    textCache: CanvasTextCache? = null,
) {
    drawNpcRagdoll3D(
        ragdoll = actor.ragdoll,
        floorY = floorY,
        role = actor.role,
        displayName = actor.displayName,
        primaryColor = parseHexColor(actor.primaryHex),
        accentColor = parseHexColor(actor.accentHex),
        skinToneIdx = actor.skinToneIdx,
        hatStyle = actor.hatStyle,
        isAluotto = actor.isAluotto,
        seedId = actor.actorKey.hashCode().toLong(),
        isHoldingCarryingObj = actor.carriedObjectKind != null,
        timeSec = timeSec,
        textMeasurer = textMeasurer,
        showNamePill = true,
        textCache = textCache,
    )
}

internal fun DrawScope.draw3DLimb(
    a: Offset,
    b: Offset,
    thickness: Float,
    color: Color,
    accent: Color,
    outline: Color,
) {
    val angle = atan2(b.y - a.y, b.x - a.x) * 180f / PI.toFloat() - 90f
    val len = hypot(b.x - a.x, b.y - a.y)
    rotate(degrees = angle, pivot = a) {
        drawRoundRect(color, Offset(a.x - thickness * 0.5f, a.y), Size(thickness, len), CornerRadius(6f, 6f))
        drawRect(accent.copy(alpha = 0.28f), Offset(a.x - thickness * 0.42f, a.y + 3f), Size(thickness * 0.30f, (len - 6f).coerceAtLeast(1f)))
        drawRect(Color.Black.copy(alpha = 0.22f), Offset(a.x + thickness * 0.18f, a.y + 3f), Size(thickness * 0.26f, (len - 6f).coerceAtLeast(1f)))
        drawRoundRect(outline, Offset(a.x - thickness * 0.5f, a.y), Size(thickness, len), CornerRadius(6f, 6f), style = Stroke(width = 2.5f))
    }
}

internal fun DrawScope.drawCharacterForearm(
    elbow: Offset,
    hand: Offset,
    sleeveColor: Color,
    sleeveAccent: Color,
    handSkin: Color,
    outline: Color,
    gloved: Boolean = false,
) {
    val handShade = skinShadeOf(handSkin)
    val armColor = if (gloved) sleeveColor else sleeveColor
    draw3DLimb(elbow, hand, 18f, armColor, sleeveAccent, outline)
    drawCircle(handShade, 10f, hand)
    drawCircle(handSkin, 8.5f, hand)
    drawCircle(outline, 9.5f, hand, style = Stroke(width = 2.5f))
}

internal fun DrawScope.drawTattooedForearm(
    elbow: Offset,
    hand: Offset,
    skin: Color,
    shade: Color,
    outline: Color,
) {
    val angle = atan2(hand.y - elbow.y, hand.x - elbow.x) * 180f / PI.toFloat() - 90f
    val len = hypot(hand.x - elbow.x, hand.y - elbow.y)
    rotate(degrees = angle, pivot = elbow) {
        drawRoundRect(skin, Offset(elbow.x - 9f, elbow.y), Size(18f, len), CornerRadius(6f, 6f))
        drawRect(shade.copy(alpha = 0.45f), Offset(elbow.x + 2f, elbow.y + 2f), Size(6f, (len - 4f).coerceAtLeast(1f)))
        // Forearm tattoos
        drawRect(Color(0xFF1E222B), Offset(elbow.x - 5f, elbow.y + len * 0.3f), Size(10f, 5f))
        drawRect(Color(0xFF1E222B), Offset(elbow.x - 4f, elbow.y + len * 0.55f), Size(8f, 4f))
        drawRoundRect(outline, Offset(elbow.x - 9f, elbow.y), Size(18f, len), CornerRadius(6f, 6f), style = Stroke(width = 2.5f))
        // Shaded hand with knuckle ink
        drawCircle(shade, 10f, Offset(elbow.x, elbow.y + len))
        drawCircle(skin, 8.5f, Offset(elbow.x, elbow.y + len))
        drawCircle(outline, 9.5f, Offset(elbow.x, elbow.y + len), style = Stroke(width = 2.5f))
    }
}

internal fun DrawScope.draw3DSneaker(
    foot: Offset,
    knee: Offset,
    primary: Color,
    accent: Color,
    outline: Color,
    steelToe: Boolean = false,
    goldTrim: Boolean = false,
) {
    val dir = if (foot.x >= knee.x) 1f else -1f
    val x = foot.x - (if (dir > 0) 12f else 22f)
    val y = foot.y - 10f
    drawRoundRect(primary, Offset(x, y), Size(34f, 18f), CornerRadius(6f, 6f))
    drawRect(accent, Offset(x + 2f, y + 6f), Size(30f, 4f))
    if (steelToe) {
        val toeX = if (dir > 0) x + 22f else x
        drawRoundRect(Color(0xFFCFD8DC), Offset(toeX, y + 2f), Size(12f, 11f), CornerRadius(4f, 4f))
    }
    if (goldTrim) {
        drawCircle(Color(0xFFFFD54F), 2.2f, Offset(x + 12f, y + 3f))
        drawCircle(Color(0xFFFFD54F), 2.2f, Offset(x + 18f, y + 3f))
        drawCircle(Color(0xFFFFD54F), 2.2f, Offset(x + 24f, y + 3f))
    }
    drawRect(Color.White, Offset(x, y + 12f), Size(34f, 6f))
    drawRect(Color(0xFF37474F), Offset(x + 6f, y + 13.5f), Size(9f, 3f))
    drawRoundRect(outline, Offset(x, y), Size(34f, 18f), CornerRadius(6f, 6f), style = Stroke(width = 2.5f))
}

internal fun DrawScope.drawEquippedHat(
    head: Offset,
    hw: Float,
    hatId: String,
    hatColor: Color,
    hatAccent: Color,
    outlineColor: Color,
) {
    when (hatId) {
        "hat_crown" -> {
            val crown = Path().apply {
                moveTo(head.x - 24f, head.y - 20f)
                lineTo(head.x - 26f, head.y - 44f)
                lineTo(head.x - 10f, head.y - 31f)
                lineTo(head.x, head.y - 48f)
                lineTo(head.x + 10f, head.y - 31f)
                lineTo(head.x + 26f, head.y - 44f)
                lineTo(head.x + 24f, head.y - 20f)
                close()
            }
            drawPath(crown, hatColor)
            drawPath(crown, outlineColor, style = Stroke(width = 3f))
            drawCircle(hatAccent, 4f, Offset(head.x, head.y - 28f))
        }
        "hat_studded_beanie" -> {
            drawRoundRect(hatColor, Offset(head.x - hw * 0.52f, head.y - 44f), Size(hw * 1.04f, 26f), CornerRadius(14f, 14f))
            drawRoundRect(hatAccent, Offset(head.x - hw * 0.54f, head.y - 26f), Size(hw * 1.08f, 10f), CornerRadius(4f, 4f))
            for (s in -2..2) {
                drawCircle(Color(0xFFE0E6ED), 2.5f, Offset(head.x + s * 10f, head.y - 21f))
                drawCircle(outlineColor, 2.5f, Offset(head.x + s * 10f, head.y - 21f), style = Stroke(width = 1f))
            }
            drawRoundRect(outlineColor, Offset(head.x - hw * 0.52f, head.y - 44f), Size(hw * 1.04f, 28f), CornerRadius(14f, 14f), style = Stroke(width = 2.8f))
        }
        "hat_beanie" -> {
            drawRoundRect(hatColor, Offset(head.x - hw * 0.52f, head.y - 44f), Size(hw * 1.04f, 26f), CornerRadius(14f, 14f))
            drawRoundRect(hatAccent, Offset(head.x - hw * 0.54f, head.y - 26f), Size(hw * 1.08f, 10f), CornerRadius(4f, 4f))
            drawRoundRect(outlineColor, Offset(head.x - hw * 0.52f, head.y - 44f), Size(hw * 1.04f, 28f), CornerRadius(14f, 14f), style = Stroke(width = 2.8f))
        }
        "hat_bucket" -> {
            drawRoundRect(hatColor, Offset(head.x - 26f, head.y - 42f), Size(52f, 22f), CornerRadius(8f, 8f))
            drawRoundRect(hatAccent, Offset(head.x - 38f, head.y - 23f), Size(76f, 9f), CornerRadius(4f, 4f))
            drawRoundRect(outlineColor, Offset(head.x - 38f, head.y - 23f), Size(76f, 9f), CornerRadius(4f, 4f), style = Stroke(width = 2.5f))
        }
        "hat_durag" -> {
            drawRoundRect(hatColor, Offset(head.x - 28f, head.y - 34f), Size(56f, 20f), CornerRadius(11f, 11f))
            drawLine(hatAccent, Offset(head.x - 25f, head.y - 25f), Offset(head.x + 25f, head.y - 25f), strokeWidth = 2.2f)
            drawLine(hatColor, Offset(head.x - 25f, head.y - 16f), Offset(head.x - 33f, head.y + 4f), strokeWidth = 5f, cap = StrokeCap.Round)
            drawLine(hatColor, Offset(head.x - 21f, head.y - 16f), Offset(head.x - 28f, head.y + 2f), strokeWidth = 4f, cap = StrokeCap.Round)
            drawRoundRect(outlineColor, Offset(head.x - 28f, head.y - 34f), Size(56f, 20f), CornerRadius(11f, 11f), style = Stroke(width = 2.4f))
        }
        "hat_fitted_gold" -> {
            drawRoundRect(hatColor, Offset(head.x - 29f, head.y - 46f), Size(58f, 28f), CornerRadius(14f, 14f))
            drawRoundRect(hatAccent, Offset(head.x - 33f, head.y - 24f), Size(66f, 9f), CornerRadius(4f, 4f))
            drawCircle(hatAccent, 5f, Offset(head.x, head.y - 34f))
            drawRoundRect(outlineColor, Offset(head.x - 29f, head.y - 46f), Size(58f, 28f), CornerRadius(14f, 14f), style = Stroke(width = 2.8f))
        }
        "hat_snapback" -> {
            drawRoundRect(hatColor, Offset(head.x - 29f, head.y - 45f), Size(58f, 26f), CornerRadius(10f, 10f))
            drawRoundRect(hatAccent, Offset(head.x - 36f, head.y - 23f), Size(72f, 7f), CornerRadius(2f, 2f))
            drawCircle(hatAccent, 3.5f, Offset(head.x, head.y - 36f))
            drawRoundRect(outlineColor, Offset(head.x - 29f, head.y - 45f), Size(58f, 26f), CornerRadius(10f, 10f), style = Stroke(width = 2.8f))
        }
        else -> {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(hatColor.copy(alpha = 0.9f), hatColor)),
                topLeft = Offset(head.x - 29f, head.y - 46f),
                size = Size(58f, 28f),
                cornerRadius = CornerRadius(14f, 14f),
            )
            drawRoundRect(hatColor, Offset(head.x - 33f, head.y - 24f), Size(66f, 9f), CornerRadius(4f, 4f))
            drawLine(hatAccent.copy(alpha = 0.5f), Offset(head.x - 28f, head.y - 20f), Offset(head.x + 28f, head.y - 20f), strokeWidth = 2f)
            val shield = Path().apply {
                moveTo(head.x - 8f, head.y - 42f)
                lineTo(head.x + 8f, head.y - 42f)
                lineTo(head.x + 7f, head.y - 31f)
                lineTo(head.x, head.y - 26f)
                lineTo(head.x - 7f, head.y - 31f)
                close()
            }
            drawPath(shield, hatAccent)
            drawPath(shield, outlineColor, style = Stroke(width = 2f))
            drawRoundRect(outlineColor, Offset(head.x - 29f, head.y - 46f), Size(58f, 28f), CornerRadius(14f, 14f), style = Stroke(width = 2.8f))
        }
    }
}
