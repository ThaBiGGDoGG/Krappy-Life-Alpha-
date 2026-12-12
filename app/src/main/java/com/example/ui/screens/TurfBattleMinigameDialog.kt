package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.TerritoryBlockDefinition
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.RainCyan
import com.example.ui.theme.StreetAmber
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private data class TurfTarget(
    val id: Long,
    val xFrac: Float,
    val yFrac: Float,
    val radiusPx: Float,
    val isRivalEnforcer: Boolean,
    val colorHex: String,
    val lifeSec: Float = 2.4f,
    var ageSec: Float = 0f,
    var isHit: Boolean = false,
)

private data class TurfParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var color: Color,
    var life: Float = 1.0f,
)

@Composable
fun TurfBattleMinigameDialog(
    blockDef: TerritoryBlockDefinition,
    onDismiss: () -> Unit,
    onVictory: (Int) -> Unit,
) {
    var captureProgress by remember { mutableFloatStateOf(0f) } // 0..1f
    var timeRemainingSec by remember { mutableFloatStateOf(30f) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var isGameOver by remember { mutableStateOf(false) }
    var isVictory by remember { mutableStateOf(false) }

    val targets = remember { mutableStateListOf<TurfTarget>() }
    val particles = remember { mutableStateListOf<TurfParticle>() }

    val primColor = remember(blockDef) { parseHexColor(blockDef.primaryColorHex) }
    val secColor = remember(blockDef) { parseHexColor(blockDef.secondaryColorHex) }

    // Game Loop
    LaunchedEffect(isGameOver) {
        if (isGameOver) return@LaunchedEffect
        var lastNanos = System.nanoTime()
        var nextSpawnTimer = 0.5f

        while (!isGameOver) {
            withFrameNanos { nowNanos ->
                val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                lastNanos = nowNanos

                // Countdown timer
                timeRemainingSec = (timeRemainingSec - dt).coerceAtLeast(0f)
                if (timeRemainingSec <= 0f && !isGameOver) {
                    isGameOver = true
                    isVictory = captureProgress >= 0.70f // Captured if at least 70%
                    if (isVictory) {
                        onVictory(score)
                    }
                }

                // Spawn targets (spray spots and rival enforcers)
                nextSpawnTimer -= dt
                if (nextSpawnTimer <= 0f && targets.size < 6) {
                    nextSpawnTimer = Random.nextFloat() * 0.5f + 0.45f
                    val isEnforcer = Random.nextFloat() < 0.40f
                    targets.add(
                        TurfTarget(
                            id = System.nanoTime(),
                            xFrac = Random.nextFloat() * 0.76f + 0.12f,
                            yFrac = Random.nextFloat() * 0.65f + 0.18f,
                            radiusPx = if (isEnforcer) 44f else 36f,
                            isRivalEnforcer = isEnforcer,
                            colorHex = if (isEnforcer) "#FF1744" else blockDef.primaryColorHex,
                        ),
                    )
                }

                // Age targets
                val iter = targets.iterator()
                while (iter.hasNext()) {
                    val t = iter.next()
                    t.ageSec += dt
                    if (t.isHit || t.ageSec >= t.lifeSec) {
                        iter.remove()
                    }
                }

                // Update particles
                val pIter = particles.iterator()
                while (pIter.hasNext()) {
                    val p = pIter.next()
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.life -= dt * 2.2f
                    if (p.life <= 0f) {
                        pIter.remove()
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .heightIn(max = 720.dp)
                .padding(vertical = 8.dp)
                .border(2.dp, BorderPixel, RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF0F121A),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(primColor)
                                .border(1.dp, ChalkWhite, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Turf Battle",
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "TURF WAR: ${blockDef.name.uppercase()}",
                                style = MaterialTheme.typography.titleMedium,
                                color = ChalkWhite,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "Vs ${blockDef.rivalGangName} (${blockDef.rivalBossName})",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrimsonGlow,
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_turf_battle"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Battle",
                            tint = ChalkWhite,
                        )
                    }
                }

                // Status Bar: Time, Control %, Score, Combo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF191D28))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "TIME LEFT",
                            style = MaterialTheme.typography.labelSmall,
                            color = AshGrey,
                        )
                        Text(
                            text = "${timeRemainingSec.toInt()}s",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (timeRemainingSec <= 5f) CrimsonGlow else StreetAmber,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "TURF CONTROL",
                            style = MaterialTheme.typography.labelSmall,
                            color = AshGrey,
                        )
                        Text(
                            text = "${(captureProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (captureProgress >= 0.7f) BodegaGreen else RainCyan,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "SCORE / SPREE",
                            style = MaterialTheme.typography.labelSmall,
                            color = AshGrey,
                        )
                        Text(
                            text = "$score (${combo}x)",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChalkWhite,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }

                // Territory Progress Bar
                LinearProgressIndicator(
                    progress = { captureProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = BodegaGreen,
                    trackColor = Color(0xFF281E1E),
                )

                // Interactive Battle Alleyway Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(2.dp, BorderPixel, RoundedCornerShape(10.dp))
                        .background(Color(0xFF141722))
                        .pointerInput(isGameOver) {
                            if (!isGameOver) {
                                detectTapGestures { tapOffset ->
                                    val hitTarget = targets.firstOrNull { t ->
                                        val cx = size.width * t.xFrac
                                        val cy = size.height * t.yFrac
                                        hypot(tapOffset.x - cx, tapOffset.y - cy) <= t.radiusPx * 1.35f
                                    }

                                    if (hitTarget != null) {
                                        hitTarget.isHit = true
                                        combo += 1
                                        val multiplier = (1 + combo / 3).coerceAtMost(5)
                                        score += (if (hitTarget.isRivalEnforcer) 40 else 25) * multiplier

                                        val progressDelta = if (hitTarget.isRivalEnforcer) 0.10f else 0.08f
                                        captureProgress = (captureProgress + progressDelta).coerceAtMost(1f)

                                        // Spawn particles
                                        val cx = size.width * hitTarget.xFrac
                                        val cy = size.height * hitTarget.yFrac
                                        for (i in 0 until 12) {
                                            val ang = Random.nextFloat() * 6.28f
                                            val spd = Random.nextFloat() * 280f + 120f
                                            particles.add(
                                                TurfParticle(
                                                    x = cx,
                                                    y = cy,
                                                    vx = kotlin.math.cos(ang) * spd,
                                                    vy = kotlin.math.sin(ang) * spd,
                                                    color = if (hitTarget.isRivalEnforcer) Color(0xFFFF1744) else primColor,
                                                ),
                                            )
                                        }

                                        // Check immediate 100% win
                                        if (captureProgress >= 1f && !isGameOver) {
                                            isGameOver = true
                                            isVictory = true
                                            onVictory(score)
                                        }
                                    } else {
                                        // Miss resets combo
                                        combo = 0
                                    }
                                }
                            }
                        }
                        .testTag("turf_battle_canvas"),
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        // Brick wall alleyway backdrop
                        val brickH = size.height / 10f
                        val brickW = size.width / 5f
                        for (r in 0..10) {
                            val y = r * brickH
                            drawLine(Color(0xFF221612), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                            val shift = if (r % 2 == 0) 0f else brickW * 0.5f
                            for (c in -1..6) {
                                val x = c * brickW + shift
                                drawLine(Color(0xFF221612), Offset(x, y), Offset(x, y + brickH), strokeWidth = 1.2f)
                            }
                        }

                        // Grimy street shadows and alley ambient gradient
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent, Color.Black.copy(alpha = 0.75f)),
                            ),
                        )

                        // Draw active targets
                        targets.forEach { target ->
                            val cx = size.width * target.xFrac
                            val cy = size.height * target.yFrac
                            val frac = (1f - (target.ageSec / target.lifeSec)).coerceIn(0f, 1f)

                            if (target.isRivalEnforcer) {
                                // Draw Rival Enforcer (Red neon skull node)
                                drawCircle(
                                    color = Color(0xFFFF1744).copy(alpha = 0.28f),
                                    radius = target.radiusPx * 1.25f,
                                    center = Offset(cx, cy),
                                )
                                drawCircle(
                                    color = Color(0xFFFF1744),
                                    radius = target.radiusPx,
                                    center = Offset(cx, cy),
                                )
                                // Crossbones / X mark
                                drawLine(
                                    color = Color.Black,
                                    start = Offset(cx - 12f, cy - 12f),
                                    end = Offset(cx + 12f, cy + 12f),
                                    strokeWidth = 4f,
                                )
                                drawLine(
                                    color = Color.Black,
                                    start = Offset(cx + 12f, cy - 12f),
                                    end = Offset(cx - 12f, cy + 12f),
                                    strokeWidth = 4f,
                                )
                                // Timer ring
                                drawCircle(
                                    color = Color.White,
                                    radius = target.radiusPx * frac,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 2.5f),
                                )
                            } else {
                                // Draw Spray Tag Node
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(primColor.copy(alpha = 0.45f), Color.Transparent),
                                        center = Offset(cx, cy),
                                        radius = target.radiusPx * 1.35f,
                                    ),
                                    radius = target.radiusPx * 1.35f,
                                    center = Offset(cx, cy),
                                )
                                drawCircle(
                                    color = primColor,
                                    radius = target.radiusPx,
                                    center = Offset(cx, cy),
                                )
                                drawCircle(
                                    color = Color.Black.copy(alpha = 0.4f),
                                    radius = target.radiusPx * 0.65f,
                                    center = Offset(cx, cy),
                                )
                                // Timer ring
                                drawCircle(
                                    color = StreetAmber,
                                    radius = target.radiusPx * frac,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 2.5f),
                                )
                            }
                        }

                        // Draw burst particles
                        particles.forEach { p ->
                            drawCircle(
                                color = p.color.copy(alpha = p.life.coerceIn(0f, 1f)),
                                radius = 4f * p.life,
                                center = Offset(p.x, p.y),
                            )
                        }
                    }

                    // Game Over / Victory Overlay
                    if (isGameOver) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color.Black.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (isVictory) "TURF CAPTURED!" else "TURF WAR DEFEAT",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = if (isVictory) BodegaGreen else CrimsonGlow,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = if (isVictory) {
                                        "You routed ${blockDef.rivalGangName}! Block is yours!"
                                    } else {
                                        "Rival gang pushed back. Re-gear and try again!"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChalkWhite,
                                )
                                Text(
                                    text = "Final Score: $score",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StreetAmber,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = onDismiss,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isVictory) BodegaGreen else StreetAmber,
                                        contentColor = AsphaltBlack,
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_close_turf_results"),
                                ) {
                                    Text(
                                        text = if (isVictory) "CLAIM TURF & REVENUE" else "RETURN TO MAP",
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                        }
                    }
                }

                // Instructions footer
                Text(
                    text = "TAP spray nodes to tag turf! TAP rival red skulls to bust rivals! Hit 100% control to secure the block!",
                    style = MaterialTheme.typography.bodySmall,
                    color = AshGrey,
                )
            }
        }
    }
}
