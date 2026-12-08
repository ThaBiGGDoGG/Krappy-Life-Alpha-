package com.example.ui.ragdoll

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SilkscreenFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class EmotionCueType {
    ANGRY_VEIN,
    ANGRY_BANG,
    SAD_TEAR,
    SAD_CLOUD,
    DIZZY_STAR,
    HAPPY_SPARK,
    IMPACT_DUST,
}

data class EmotionParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var ageSec: Float,
    val maxLifeSec: Float,
    val size: Float,
    val type: EmotionCueType,
    val gravityScale: Float = 0f,
    val seed: Float = 0f,
) {
    val alpha: Float
        get() = (1f - (ageSec / maxLifeSec)).coerceIn(0f, 1f)
}

data class FloatingDamageNumber(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var ageSec: Float,
    val maxLifeSec: Float,
    val text: String,
    val color: Color,
) {
    val alpha: Float
        get() {
            val t = (ageSec / maxLifeSec).coerceIn(0f, 1f)
            return if (t > 0.65f) ((1f - t) / 0.35f).coerceIn(0f, 1f) else 1f
        }
}

/**
 * Manages short-lived pixel-art emotional, impact cues, and floating damage numbers
 * above characters during pokes, drags, throws, collisions, and doorway hits.
 */
class RagdollEmotionSystem(private val random: Random = Random.Default) {

    val particles = ArrayList<EmotionParticle>(64)
    val damageNumbers = ArrayList<FloatingDamageNumber>(24)

    fun spawnDamageNumber(
        origin: Offset,
        amountText: String,
        color: Color = Color(0xFFFF2A3C),
        spreadX: Float = 22f,
    ) {
        if (amountText.isBlank()) return
        if (damageNumbers.size >= 24) {
            damageNumbers.removeAt(0)
        }
        damageNumbers.add(
            FloatingDamageNumber(
                x = origin.x + randomSpread(spreadX),
                y = origin.y - 34f,
                vx = randomSpread(28f),
                vy = -88f - random.nextFloat() * 24f,
                ageSec = 0f,
                maxLifeSec = 1.15f,
                text = amountText,
                color = color,
            )
        )
    }

    fun spawnPokeBurst(
        origin: Offset,
        happiness: Double,
        energy: Double,
    ) {
        val dmgColor = if (happiness < 45.0 || energy < 25.0) Color(0xFFFF2A3C) else Color(0xFFFF9F1C)
        val dmgText = if (happiness < 35.0 || energy < 20.0) "-3" else "-1"
        spawnDamageNumber(origin = origin, amountText = dmgText, color = dmgColor)
        when {
            happiness < 45.0 || energy < 25.0 -> {
                // Angry / irritable reaction to poking at low mood
                addParticle(
                    x = origin.x + randomSpread(22f),
                    y = origin.y - 36f,
                    vx = randomSpread(28f),
                    vy = -48f,
                    maxLifeSec = 0.85f,
                    size = 14f,
                    type = EmotionCueType.ANGRY_VEIN,
                )
                addParticle(
                    x = origin.x + randomSpread(26f),
                    y = origin.y - 44f,
                    vx = randomSpread(35f),
                    vy = -65f,
                    maxLifeSec = 0.75f,
                    size = 13f,
                    type = EmotionCueType.ANGRY_BANG,
                )
                if (happiness < 30.0) {
                    repeat(3) {
                        addParticle(
                            x = origin.x + randomSpread(18f),
                            y = origin.y - 8f,
                            vx = randomSpread(70f),
                            vy = -45f - random.nextFloat() * 30f,
                            maxLifeSec = 0.8f,
                            size = 8f,
                            type = EmotionCueType.SAD_TEAR,
                            gravityScale = 1.1f,
                        )
                    }
                }
            }
            else -> {
                // Playful upbeat sparks
                repeat(4) {
                    val angle = it * (PI / 2.0) + random.nextDouble() * 0.5
                    addParticle(
                        x = origin.x + (cos(angle) * 20).toFloat(),
                        y = origin.y - 24f + (sin(angle) * 14).toFloat(),
                        vx = (cos(angle) * 55).toFloat(),
                        vy = -45f + (sin(angle) * 25).toFloat(),
                        maxLifeSec = 0.7f,
                        size = 9f,
                        type = EmotionCueType.HAPPY_SPARK,
                    )
                }
            }
        }
    }

    fun spawnThrowBurst(
        origin: Offset,
        happiness: Double,
        energy: Double,
        highSpeed: Boolean,
    ) {
        val countScale = if (highSpeed) 2 else 1
        spawnDamageNumber(
            origin = origin,
            amountText = if (highSpeed) "-5" else "-2",
            color = if (highSpeed) Color(0xFFFF2A3C) else Color(0xFFFF9F1C),
        )
        if (happiness < 45.0 || energy < 25.0) {
            // Low mood + thrown -> prominent angry & sad emotional cue burst
            repeat(2 * countScale) {
                addParticle(
                    x = origin.x + randomSpread(30f),
                    y = origin.y - 32f + randomSpread(16f),
                    vx = randomSpread(85f),
                    vy = -70f - random.nextFloat() * 45f,
                    maxLifeSec = 1.05f,
                    size = 15f,
                    type = if (it % 2 == 0) EmotionCueType.ANGRY_VEIN else EmotionCueType.ANGRY_BANG,
                )
            }
            repeat(3 * countScale) {
                addParticle(
                    x = origin.x + randomSpread(24f),
                    y = origin.y - 10f + randomSpread(12f),
                    vx = randomSpread(110f),
                    vy = -65f - random.nextFloat() * 55f,
                    maxLifeSec = 0.95f,
                    size = 9f,
                    type = EmotionCueType.SAD_TEAR,
                    gravityScale = 1.35f,
                )
            }
            addParticle(
                x = origin.x,
                y = origin.y - 52f,
                vx = randomSpread(20f),
                vy = -32f,
                maxLifeSec = 1.1f,
                size = 22f,
                type = EmotionCueType.SAD_CLOUD,
            )
        } else {
            // Normal/high mood throw -> dizzy arcade stars + sparks
            repeat(2 * countScale) {
                addParticle(
                    x = origin.x + randomSpread(26f),
                    y = origin.y - 34f,
                    vx = randomSpread(95f),
                    vy = -75f - random.nextFloat() * 40f,
                    maxLifeSec = 0.85f,
                    size = 11f,
                    type = if (highSpeed) EmotionCueType.DIZZY_STAR else EmotionCueType.HAPPY_SPARK,
                    gravityScale = 0.45f,
                )
            }
        }
    }

    fun spawnImpactBurst(
        origin: Offset,
        strength: Float,
        happiness: Double,
        energy: Double,
        damageOrigin: Offset = origin,
    ) {
        val dmg = (strength * 0.65f).roundToInt().coerceIn(1, 24)
        if (strength > 6.5f) {
            spawnDamageNumber(
                origin = damageOrigin,
                amountText = "-$dmg",
                color = if (dmg >= 10) Color(0xFFFF2A3C) else Color(0xFFFFB300),
            )
        }
        val dustCount = if (strength > 14f) 6 else 3
        repeat(dustCount) {
            addParticle(
                x = origin.x + randomSpread(20f),
                y = origin.y + randomSpread(10f),
                vx = randomSpread(120f),
                vy = -30f - random.nextFloat() * 55f,
                maxLifeSec = 0.55f,
                size = 8f + random.nextFloat() * 4f,
                type = EmotionCueType.IMPACT_DUST,
            )
        }
        if (strength > 11f) {
            addParticle(
                x = origin.x + randomSpread(16f),
                y = origin.y - 18f,
                vx = randomSpread(65f),
                vy = -80f,
                maxLifeSec = 0.85f,
                size = 12f,
                type = EmotionCueType.DIZZY_STAR,
                gravityScale = 0.5f,
            )
        }
        if (happiness < 45.0 || energy < 25.0) {
            addParticle(
                x = origin.x + randomSpread(20f),
                y = origin.y - 24f,
                vx = randomSpread(75f),
                vy = -75f,
                maxLifeSec = 0.95f,
                size = 14f,
                type = if (happiness < 30.0) EmotionCueType.SAD_TEAR else EmotionCueType.ANGRY_VEIN,
                gravityScale = if (happiness < 30.0) 1.2f else 0f,
            )
        }
    }

    fun spawnDragTrickle(
        origin: Offset,
        happiness: Double,
        energy: Double,
    ) {
        if (happiness >= 45.0 && energy >= 25.0) return
        val cue = when {
            happiness < 30.0 -> EmotionCueType.SAD_TEAR
            else -> EmotionCueType.ANGRY_VEIN
        }
        addParticle(
            x = origin.x + randomSpread(26f),
            y = origin.y - 26f,
            vx = randomSpread(40f),
            vy = if (cue == EmotionCueType.SAD_TEAR) -20f else -42f,
            maxLifeSec = 0.65f,
            size = if (cue == EmotionCueType.SAD_TEAR) 8f else 12f,
            type = cue,
            gravityScale = if (cue == EmotionCueType.SAD_TEAR) 1.1f else 0f,
        )
    }

    fun step(dtSec: Float) {
        val dt = dtSec.coerceIn(0f, 0.05f)
        val iter = particles.listIterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.ageSec += dt
            if (p.ageSec >= p.maxLifeSec) {
                iter.remove()
                continue
            }
            p.vy += 240f * p.gravityScale * dt
            p.vx *= 0.96f
            p.x += p.vx * dt
            p.y += p.vy * dt
        }

        val dmgIter = damageNumbers.listIterator()
        while (dmgIter.hasNext()) {
            val d = dmgIter.next()
            d.ageSec += dt
            if (d.ageSec >= d.maxLifeSec) {
                dmgIter.remove()
                continue
            }
            d.vy *= 0.94f
            d.vx *= 0.95f
            d.x += d.vx * dt
            d.y += d.vy * dt
        }
    }

    fun draw(scope: DrawScope, textMeasurer: TextMeasurer, textCache: CanvasTextCache? = null) {
        with(scope) {
            val safeMaxWidth = size.width.coerceAtLeast(100f).toInt()
            for (p in particles) {
                val a = p.alpha
                when (p.type) {
                    EmotionCueType.ANGRY_VEIN -> drawAngryVein(Offset(p.x, p.y), p.size, a)
                    EmotionCueType.ANGRY_BANG -> {
                        val bangColor = Color(0xFFFF3B30).copy(alpha = a)
                        if (textCache != null) {
                            val bangMeasured = textCache.measure(
                                textMeasurer = textMeasurer,
                                text = "!?",
                                fontSizeSp = 14f,
                                bold = true,
                                color = Color(0xFFFF3B30),
                                maxWidthPx = safeMaxWidth,
                            )
                            drawText(
                                textLayoutResult = bangMeasured,
                                color = bangColor,
                                topLeft = Offset(p.x - bangMeasured.size.width * 0.5f, p.y - p.size * 0.6f),
                            )
                        } else {
                            val bangMeasured = textMeasurer.measure(
                                text = "!?",
                                style = TextStyle(
                                    color = bangColor,
                                    fontSize = 14.sp,
                                    fontFamily = SilkscreenFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                constraints = Constraints(maxWidth = safeMaxWidth),
                            )
                            drawText(
                                textLayoutResult = bangMeasured,
                                topLeft = Offset(p.x - bangMeasured.size.width * 0.5f, p.y - p.size * 0.6f),
                            )
                        }
                    }
                    EmotionCueType.SAD_TEAR -> drawSadTear(Offset(p.x, p.y), p.size, a)
                    EmotionCueType.SAD_CLOUD -> drawSadCloud(Offset(p.x, p.y), p.size, a)
                    EmotionCueType.DIZZY_STAR -> drawPixelStar(Offset(p.x, p.y), p.size, Color(0xFFFFC107).copy(alpha = a))
                    EmotionCueType.HAPPY_SPARK -> drawPixelStar(Offset(p.x, p.y), p.size, Color(0xFF4CAF50).copy(alpha = a))
                    EmotionCueType.IMPACT_DUST -> {
                        drawRect(
                            color = Color(0xFFB0BEC5).copy(alpha = a * 0.65f),
                            topLeft = Offset(p.x - p.size * 0.5f, p.y - p.size * 0.5f),
                            size = Size(p.size, p.size),
                        )
                    }
                }
            }
            for (d in damageNumbers) {
                val a = d.alpha
                val measured = textCache?.measure(
                    textMeasurer = textMeasurer,
                    text = d.text,
                    fontSizeSp = 15f,
                    bold = true,
                    color = d.color,
                    maxWidthPx = safeMaxWidth,
                ) ?: textMeasurer.measure(
                    text = d.text,
                    style = TextStyle(
                        color = d.color.copy(alpha = a),
                        fontSize = 15.sp,
                        fontFamily = SilkscreenFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    constraints = Constraints(maxWidth = safeMaxWidth),
                )
                val outlineMeasured = textCache?.measure(
                    textMeasurer = textMeasurer,
                    text = d.text,
                    fontSizeSp = 15f,
                    bold = true,
                    color = Color(0xFF0A0C10),
                    maxWidthPx = safeMaxWidth,
                ) ?: textMeasurer.measure(
                    text = d.text,
                    style = TextStyle(
                        color = Color(0xFF0A0C10).copy(alpha = a),
                        fontSize = 15.sp,
                        fontFamily = SilkscreenFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    constraints = Constraints(maxWidth = safeMaxWidth),
                )
                val tx = d.x - measured.size.width * 0.5f
                val ty = d.y - measured.size.height * 0.5f
                val outlineOffsets = arrayOf(
                    Offset(-2f, 0f),
                    Offset(2f, 0f),
                    Offset(0f, -2f),
                    Offset(0f, 2f),
                )
                val outlineTint = Color(0xFF0A0C10).copy(alpha = a)
                val textTint = d.color.copy(alpha = a)
                for (off in outlineOffsets) {
                    drawText(
                        textLayoutResult = outlineMeasured,
                        color = outlineTint,
                        topLeft = Offset(tx + off.x, ty + off.y),
                    )
                }
                drawText(
                    textLayoutResult = measured,
                    color = textTint,
                    topLeft = Offset(tx, ty),
                )
            }
        }
    }

    private fun DrawScope.drawAngryVein(center: Offset, size: Float, alpha: Float) {
        val c = Color(0xFFFF3B30).copy(alpha = alpha)
        val arm = size * 0.48f
        val gap = size * 0.16f
        val stroke = 2.8f
        // Four inward pixel corners forming a classic anime/arcade anger cross
        drawLine(c, Offset(center.x - arm, center.y - gap), Offset(center.x - gap, center.y - gap), stroke, StrokeCap.Square)
        drawLine(c, Offset(center.x - gap, center.y - gap), Offset(center.x - gap, center.y - arm), stroke, StrokeCap.Square)

        drawLine(c, Offset(center.x + arm, center.y - gap), Offset(center.x + gap, center.y - gap), stroke, StrokeCap.Square)
        drawLine(c, Offset(center.x + gap, center.y - gap), Offset(center.x + gap, center.y - arm), stroke, StrokeCap.Square)

        drawLine(c, Offset(center.x - arm, center.y + gap), Offset(center.x - gap, center.y + gap), stroke, StrokeCap.Square)
        drawLine(c, Offset(center.x - gap, center.y + gap), Offset(center.x - gap, center.y + arm), stroke, StrokeCap.Square)

        drawLine(c, Offset(center.x + arm, center.y + gap), Offset(center.x + gap, center.y + gap), stroke, StrokeCap.Square)
        drawLine(c, Offset(center.x + gap, center.y + gap), Offset(center.x + gap, center.y + arm), stroke, StrokeCap.Square)
    }

    private fun DrawScope.drawSadTear(center: Offset, size: Float, alpha: Float) {
        val fill = Color(0xFF4FC3F7).copy(alpha = alpha)
        val border = Color(0xFF0D47A1).copy(alpha = alpha)
        val drop = Path().apply {
            moveTo(center.x, center.y - size * 0.7f)
            lineTo(center.x + size * 0.52f, center.y + size * 0.15f)
            lineTo(center.x + size * 0.35f, center.y + size * 0.65f)
            lineTo(center.x - size * 0.35f, center.y + size * 0.65f)
            lineTo(center.x - size * 0.52f, center.y + size * 0.15f)
            close()
        }
        drawPath(drop, fill)
        drawPath(drop, border, style = Stroke(width = 1.8f))
    }

    private fun DrawScope.drawSadCloud(center: Offset, size: Float, alpha: Float) {
        val gloom = Color(0xFF607D8B).copy(alpha = alpha * 0.85f)
        val outline = Color(0xFF263238).copy(alpha = alpha)
        drawRoundRect(
            color = gloom,
            topLeft = Offset(center.x - size * 0.85f, center.y - size * 0.38f),
            size = Size(size * 1.7f, size * 0.76f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(center.x - size * 0.85f, center.y - size * 0.38f),
            size = Size(size * 1.7f, size * 0.76f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 2f),
        )
        // Little gloomy squiggle drops beneath cloud
        val dropColor = Color(0xFF81D4FA).copy(alpha = alpha)
        drawRect(dropColor, Offset(center.x - 8f, center.y + size * 0.48f), Size(3f, 6f))
        drawRect(dropColor, Offset(center.x + 4f, center.y + size * 0.52f), Size(3f, 6f))
    }

    private fun DrawScope.drawPixelStar(center: Offset, size: Float, color: Color) {
        val half = size * 0.55f
        drawLine(color, Offset(center.x - half, center.y), Offset(center.x + half, center.y), strokeWidth = 2.6f)
        drawLine(color, Offset(center.x, center.y - half), Offset(center.x, center.y + half), strokeWidth = 2.6f)
        drawRect(Color.White.copy(alpha = color.alpha * 0.8f), Offset(center.x - 2f, center.y - 2f), Size(4f, 4f))
    }

    private fun addParticle(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        maxLifeSec: Float,
        size: Float,
        type: EmotionCueType,
        gravityScale: Float = 0f,
    ) {
        if (particles.size >= 64) {
            particles.removeAt(0)
        }
        particles.add(
            EmotionParticle(
                x = x,
                y = y,
                vx = vx,
                vy = vy,
                ageSec = 0f,
                maxLifeSec = maxLifeSec,
                size = size,
                type = type,
                gravityScale = gravityScale,
                seed = random.nextFloat(),
            )
        )
    }

    private fun randomSpread(halfRange: Float): Float =
        (random.nextFloat() * 2f - 1f) * halfRange
}
