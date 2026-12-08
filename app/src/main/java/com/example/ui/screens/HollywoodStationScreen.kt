package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.CharacterVoiceProfile
import com.example.model.KrappySave
import com.example.ui.components.PixelPanel
import com.example.ui.components.WillyGRoamingBar
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import kotlin.math.sin

@Composable
fun DetRobertRandPortrait(
    animPulse: Float = 0f,
    modifier: Modifier = Modifier,
    sizeDp: Int = 56,
) {
    Canvas(
        modifier = modifier
            .size(sizeDp.dp)
            .background(Color(0xFF0F172A), RoundedCornerShape(4.dp))
            .border(1.5.dp, RainCyan, RoundedCornerShape(4.dp)),
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.56f
        val outline = Color(0xFF0A0C10)

        // Navy uniform torso + left highlight + outline
        val torsoTop = cy + h * 0.14f
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF223659), Color(0xFF142138))),
            topLeft = Offset(cx - w * 0.42f, torsoTop),
            size = Size(w * 0.84f, h * 0.34f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(cx - w * 0.42f, torsoTop),
            size = Size(w * 0.84f, h * 0.34f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 2.4f),
        )
        // White undershirt crew neck
        val collar = Path().apply {
            moveTo(cx - w * 0.14f, torsoTop)
            lineTo(cx + w * 0.14f, torsoTop)
            lineTo(cx, torsoTop + h * 0.12f)
            close()
        }
        drawPath(collar, Color(0xFFE2E8F0))
        // Silver Detective Shield Badge
        drawOval(Color(0xFFCBD5E1), Offset(cx - w * 0.28f, torsoTop + h * 0.08f), Size(w * 0.13f, h * 0.16f))
        drawOval(outline, Offset(cx - w * 0.28f, torsoTop + h * 0.08f), Size(w * 0.13f, h * 0.16f), style = Stroke(width = 1.4f))

        // Rounded-rect head with gradient skin & thick outline
        val headW = w * 0.52f
        val headH = h * 0.46f
        val headX = cx - headW * 0.5f
        val headY = cy - headH * 0.62f
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFFE7C19E), Color(0xFFC4946E))),
            topLeft = Offset(headX, headY),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(9f, 9f),
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(headX, headY),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(9f, 9f),
            style = Stroke(width = 2.4f),
        )

        // Parted dirty-blonde / light-brown hair + highlight
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFC07A3E), Color(0xFF8C5324))),
            topLeft = Offset(headX - w * 0.03f, headY - h * 0.07f),
            size = Size(headW + w * 0.06f, h * 0.19f),
            cornerRadius = CornerRadius(8f, 8f),
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(headX - w * 0.03f, headY - h * 0.07f),
            size = Size(headW + w * 0.06f, h * 0.19f),
            cornerRadius = CornerRadius(8f, 8f),
            style = Stroke(width = 2f),
        )
        drawLine(Color(0xFFE6A15C), Offset(cx - w * 0.08f, headY - h * 0.02f), Offset(cx + w * 0.14f, headY - h * 0.03f), strokeWidth = 1.8f, cap = StrokeCap.Round)

        // Eyes with white sclera, dark pupils, specular glints & light-brown brows
        val eyeY = headY + headH * 0.46f
        val lookShift = sin(animPulse) * 0.8f
        drawLine(Color(0xFF7C4A21), Offset(cx - w * 0.17f, eyeY - h * 0.09f), Offset(cx - w * 0.04f, eyeY - h * 0.08f), strokeWidth = 2.4f, cap = StrokeCap.Round)
        drawLine(Color(0xFF7C4A21), Offset(cx + w * 0.04f, eyeY - h * 0.08f), Offset(cx + w * 0.17f, eyeY - h * 0.09f), strokeWidth = 2.4f, cap = StrokeCap.Round)
        drawCircle(Color.White, w * 0.055f, Offset(cx - w * 0.11f, eyeY))
        drawCircle(Color.White, w * 0.055f, Offset(cx + w * 0.11f, eyeY))
        drawCircle(Color(0xFF1E293B), w * 0.032f, Offset(cx - w * 0.11f + lookShift, eyeY))
        drawCircle(Color(0xFF1E293B), w * 0.032f, Offset(cx + w * 0.11f + lookShift, eyeY))
        drawCircle(Color.White, w * 0.014f, Offset(cx - w * 0.12f, eyeY - h * 0.015f))
        drawCircle(Color.White, w * 0.014f, Offset(cx + w * 0.10f, eyeY - h * 0.015f))

        // Serious straight mouth & nose hint
        drawLine(Color(0xFFA77552), Offset(cx, eyeY + h * 0.02f), Offset(cx - 1.5f, eyeY + h * 0.11f), strokeWidth = 1.6f)
        drawLine(Color(0xFF5D3A2A), Offset(cx - w * 0.08f, headY + headH * 0.78f), Offset(cx + w * 0.08f, headY + headH * 0.78f), strokeWidth = 2.2f, cap = StrokeCap.Round)
    }
}

@Composable
fun HollywoodStationScreen(
    save: KrappySave,
    onBuyIntel: () -> Unit,
    onPayFines: () -> Unit,
    onTurnIn: () -> Unit,
    onWillyGIntel: () -> Unit = {},
    onWillyGShoutout: () -> Unit = {},
    onSpeakNpcLine: (String, CharacterVoiceProfile) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "RandAnim")
    val animPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "RandPulse",
    )

    val spokenRandLine = when {
        save.karma < 0L -> "I've got your sheet right here, Krappy. One more slip on Wilcox Ave and you're doing hard time."
        save.coins > 200L -> "Stacking cash around Hollywood? Keep your nose clean and stay off the boulevard."
        else -> "Hollywood Division front desk. State your business, citizen. No loitering in the lobby."
    }
    val detectiveLine = "DET. ROBERT RAND: '$spokenRandLine'"

    LaunchedEffect(spokenRandLine) {
        onSpeakNpcLine(spokenRandLine, CharacterVoiceProfile.DET_RAND)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PixelPanel(borderColor = RainCyan) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Default.LocalPolice, contentDescription = null, tint = RainCyan)
                    Text(
                        text = "HOLLYWOOD POLICE STATION (1358 N. WILCOX)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ChalkWhite,
                    )
                }
                Text(
                    text = "DESK: DET. ROBERT RAND",
                    style = MaterialTheme.typography.labelSmall,
                    color = RainCyan,
                )
            }
        }

        // Sidewalk outside 1358 N. Wilcox: Willy G Cop-Watching
        WillyGRoamingBar(
            locationName = "1358 N. WILCOX AVE",
            onAskPoliceActivity = onWillyGIntel,
            onStreamShoutout = onWillyGShoutout,
            onSpeakVoice = { line -> onSpeakNpcLine(line, CharacterVoiceProfile.WILLY_G) },
        )

        // Front Lobby Canvas featuring Detective Robert Rand behind counter (KRAPPY art style)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .border(2.dp, BorderPixel, RoundedCornerShape(8.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val outline = Color(0xFF0A0C10)

                // Station Lobby Background Gradient & wall trim
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF0B111E), Color(0xFF172336), Color(0xFF28374D)),
                        startY = 0f,
                        endY = h,
                    ),
                    size = size,
                )
                // LAPD Hollywood Division wall plaque
                drawRoundRect(Color(0xFF142138), Offset(w * 0.08f, h * 0.12f), Size(w * 0.26f, h * 0.18f), CornerRadius(6f, 6f))
                drawRoundRect(outline, Offset(w * 0.08f, h * 0.12f), Size(w * 0.26f, h * 0.18f), CornerRadius(6f, 6f), style = Stroke(width = 2.4f))
                drawCircle(Color(0xFFEAB308), 10f, Offset(w * 0.21f, h * 0.21f))

                // Detective Robert Rand Sprite behind counter (KRAPPY thick-outlined style)
                val rx = w * 0.5f
                val ry = h * 0.36f
                val idleBob = sin(animPulse * 2f) * 2f

                // Shoulders & Navy Uniform Torso with left highlight & thick outline
                val torsoTop = ry + 16f + idleBob
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF223659), Color(0xFF142138))),
                    topLeft = Offset(rx - 36f, torsoTop),
                    size = Size(72f, 68f),
                    cornerRadius = CornerRadius(10f, 10f),
                )
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(rx - 36f, torsoTop),
                    size = Size(72f, 68f),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = 2.8f),
                )
                // White crew undershirt
                val vCollar = Path().apply {
                    moveTo(rx - 14f, torsoTop)
                    lineTo(rx + 14f, torsoTop)
                    lineTo(rx, torsoTop + 24f)
                    close()
                }
                drawPath(vCollar, Color(0xFFF1F5F9))
                // Shoulder radio mic & clip
                drawRoundRect(Color(0xFF1E293B), Offset(rx + 22f, torsoTop + 8f), Size(12f, 16f), CornerRadius(3f, 3f))
                drawRoundRect(outline, Offset(rx + 22f, torsoTop + 8f), Size(12f, 16f), CornerRadius(3f, 3f), style = Stroke(width = 1.8f))
                // Silver Detective Shield Badge on Left Chest
                drawOval(Color(0xFFCBD5E1), Offset(rx - 26f, torsoTop + 16f), Size(14f, 18f))
                drawOval(outline, Offset(rx - 26f, torsoTop + 16f), Size(14f, 18f), style = Stroke(width = 1.8f))

                // Rounded-rect Head with gradient skin & thick outline
                val hw = 50f
                val hh = 48f
                val headX = rx - hw * 0.5f
                val headY = ry - 32f + idleBob
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFE7C19E), Color(0xFFC4946E))),
                    topLeft = Offset(headX, headY),
                    size = Size(hw, hh),
                    cornerRadius = CornerRadius(11f, 11f),
                )
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(headX, headY),
                    size = Size(hw, hh),
                    cornerRadius = CornerRadius(11f, 11f),
                    style = Stroke(width = 2.8f),
                )
                // Parted dirty-blonde / light-brown hair + highlight
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFC07A3E), Color(0xFF8C5324))),
                    topLeft = Offset(headX - 3f, headY - 8f),
                    size = Size(hw + 6f, 20f),
                    cornerRadius = CornerRadius(9f, 9f),
                )
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(headX - 3f, headY - 8f),
                    size = Size(hw + 6f, 20f),
                    cornerRadius = CornerRadius(9f, 9f),
                    style = Stroke(width = 2.4f),
                )
                drawLine(Color(0xFFE6A15C), Offset(rx - 10f, headY - 1f), Offset(rx + 16f, headY - 2f), strokeWidth = 2.2f, cap = StrokeCap.Round)

                // Crisp Eyes (white sclera, dark pupils glancing toward monitor, white glints, angled brows)
                val eyeY = headY + 23f
                val glance = sin(animPulse) * 1.4f
                drawLine(Color(0xFF7C4A21), Offset(rx - 16f, eyeY - 9f), Offset(rx - 4f, eyeY - 7.5f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(Color(0xFF7C4A21), Offset(rx + 4f, eyeY - 7.5f), Offset(rx + 16f, eyeY - 9f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawCircle(Color.White, 5f, Offset(rx - 10f, eyeY))
                drawCircle(Color.White, 5f, Offset(rx + 10f, eyeY))
                drawCircle(Color(0xFF1E293B), 2.8f, Offset(rx - 10f + glance, eyeY))
                drawCircle(Color(0xFF1E293B), 2.8f, Offset(rx + 10f + glance, eyeY))
                drawCircle(Color.White, 1.2f, Offset(rx - 11f, eyeY - 1.2f))
                drawCircle(Color.White, 1.2f, Offset(rx + 9f, eyeY - 1.2f))
                // Nose + firm mouth
                drawLine(Color(0xFFA77552), Offset(rx, eyeY + 2f), Offset(rx - 2f, eyeY + 10f), strokeWidth = 2f)
                drawLine(Color(0xFF5D3A2A), Offset(rx - 8f, headY + 38f), Offset(rx + 8f, headY + 38f), strokeWidth = 2.4f, cap = StrokeCap.Round)

                // Front Desk Counter with outline
                drawRect(
                    color = Color(0xFF1E293B),
                    topLeft = Offset(w * 0.14f, h * 0.58f),
                    size = Size(w * 0.72f, h * 0.36f),
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF64748B), Color(0xFF475569))),
                    topLeft = Offset(w * 0.12f, h * 0.55f),
                    size = Size(w * 0.76f, h * 0.06f),
                    cornerRadius = CornerRadius(4f, 4f),
                )
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(w * 0.12f, h * 0.55f),
                    size = Size(w * 0.76f, h * 0.06f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 2.4f),
                )

                // Desk Computer Monitor with outline & cyan CAD glow
                val monitorGlow = 0.72f + 0.28f * sin(animPulse * 3f)
                drawRoundRect(
                    color = Color(0xFF090D16),
                    topLeft = Offset(rx + 56f, h * 0.39f),
                    size = Size(54f, 36f),
                    cornerRadius = CornerRadius(4f, 4f),
                )
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(rx + 56f, h * 0.39f),
                    size = Size(54f, 36f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 2.2f),
                )
                drawRect(
                    color = RainCyan.copy(alpha = monitorGlow),
                    topLeft = Offset(rx + 60f, h * 0.39f + 4f),
                    size = Size(46f, 28f),
                )
                // Case file folder on counter
                drawRoundRect(Color(0xFFD6B98C), Offset(rx - 95f, h * 0.50f), Size(38f, 12f), CornerRadius(2f, 2f))
                drawRoundRect(outline, Offset(rx - 95f, h * 0.50f), Size(38f, 12f), CornerRadius(2f, 2f), style = Stroke(width = 1.8f))
            }
        }

        // Dialogue Box with Detective Robert Rand Portrait
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = BrickDark,
            border = androidx.compose.foundation.BorderStroke(1.5.dp, RainCyan),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DetRobertRandPortrait(animPulse = animPulse, sizeDp = 56)
                Text(
                    text = detectiveLine,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = ChalkWhite,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Desk Interaction Buttons
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Button(
                onClick = onBuyIntel,
                colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
                modifier = Modifier.fillMaxWidth().height(42.dp),
            ) {
                Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("BUY SCANNER INTEL ($50)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }
            Button(
                onClick = onPayFines,
                colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                modifier = Modifier.fillMaxWidth().height(42.dp),
            ) {
                Text("PAY OFF FINES / LOWER HEAT ($100)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }
            Button(
                onClick = onTurnIn,
                colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = ChalkWhite),
                modifier = Modifier.fillMaxWidth().height(42.dp),
            ) {
                Text("TURN YOURSELF IN (SERVE JAIL TIME)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
