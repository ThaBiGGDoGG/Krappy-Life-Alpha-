package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import kotlinx.coroutines.delay
import kotlin.math.sin

val WILLY_SPEECH_LINES = listOf(
    "FILM THE POLICE! IT'S YOUR 1ST AMENDMENT RIGHT!",
    "WE'RE STREAMING LIVE TO 18,000 VIEWERS!",
    "WHO IS THE WATCH COMMANDER AT HOLLYWOOD DIVISION?!",
    "WHAT'S YOUR BADGE NUMBER, OFFICER?!",
    "KEEP YOUR HANDS VISIBLE, KRAPPY! I GOT THE CAM ON YOU!",
    "RECORDING ON PUBLIC PROPERTY AT WILCOX & SUNSET!",
)

/**
 * Pixel-art portrait for Willy G ("Streets LA" / William Good) in KRAPPY style.
 */
@Composable
fun WillyGPortrait(
    modifier: Modifier = Modifier,
    sizeDp: Int = 54,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "WillyPortraitRec")
    val recPulse by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "RecLed",
    )

    Canvas(
        modifier = modifier
            .size(sizeDp.dp)
            .background(Color(0xFF0F172A), RoundedCornerShape(4.dp))
            .border(1.5.dp, RainCyan, RoundedCornerShape(4.dp)),
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.48f
        val cy = h * 0.56f
        val outline = Color(0xFF0A0C10)

        // Stocky Dark Street Hoodie Shoulders + highlight + thick outline
        val torsoTop = cy + h * 0.14f
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF283446), Color(0xFF151C28))),
            topLeft = Offset(cx - w * 0.44f, torsoTop),
            size = Size(w * 0.88f, h * 0.34f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(cx - w * 0.44f, torsoTop),
            size = Size(w * 0.88f, h * 0.34f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 2.4f),
        )

        // Rounded-rect Head with gradient skin & thick outline
        val headW = w * 0.54f
        val headH = h * 0.45f
        val headX = cx - headW * 0.5f
        val headY = cy - h * 0.26f
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFFDDA87E), Color(0xFFB58059))),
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

        // Full Salt-and-Pepper Dark Beard & Mustache Path + outline + silver highlights
        val beard = Path().apply {
            moveTo(headX - w * 0.02f, headY + headH * 0.48f)
            lineTo(headX + headW + w * 0.02f, headY + headH * 0.48f)
            lineTo(headX + headW - w * 0.04f, headY + headH * 1.10f)
            lineTo(cx, headY + headH * 1.18f)
            lineTo(headX + w * 0.04f, headY + headH * 1.10f)
            close()
        }
        drawPath(beard, Color(0xFF252936))
        drawPath(beard, outline, style = Stroke(width = 2f))
        // Salt-and-pepper beard streaks
        drawRect(Color(0xFF94A3B8), Offset(cx - w * 0.16f, headY + headH * 0.72f), Size(w * 0.07f, h * 0.06f))
        drawRect(Color(0xFF94A3B8), Offset(cx + w * 0.08f, headY + headH * 0.76f), Size(w * 0.07f, h * 0.06f))
        drawRect(Color(0xFFCBD5E1), Offset(cx - w * 0.04f, headY + headH * 0.88f), Size(w * 0.08f, h * 0.05f))

        // Dark Sunglasses with thick frame & white diagonal lens glint (KRAPPY glasses motif)
        drawRoundRect(
            color = Color(0xFF0A0C10),
            topLeft = Offset(headX + w * 0.02f, headY + headH * 0.25f),
            size = Size(headW * 0.44f, h * 0.12f),
            cornerRadius = CornerRadius(3f, 3f),
        )
        drawRoundRect(
            color = Color(0xFF0A0C10),
            topLeft = Offset(cx + w * 0.02f, headY + headH * 0.25f),
            size = Size(headW * 0.44f, h * 0.12f),
            cornerRadius = CornerRadius(3f, 3f),
        )
        drawLine(Color(0xFF0A0C10), Offset(cx - w * 0.04f, headY + headH * 0.31f), Offset(cx + w * 0.04f, headY + headH * 0.31f), strokeWidth = 2.4f)
        drawLine(Color.White.copy(alpha = 0.36f), Offset(headX + w * 0.06f, headY + headH * 0.27f), Offset(headX + w * 0.14f, headY + headH * 0.36f), strokeWidth = 1.8f)
        drawLine(Color.White.copy(alpha = 0.36f), Offset(cx + w * 0.06f, headY + headH * 0.27f), Offset(cx + w * 0.14f, headY + headH * 0.36f), strokeWidth = 1.8f)

        // Low-Worn Dark Baseball Cap with outline & brim
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF282F3C), Color(0xFF141820))),
            topLeft = Offset(headX - w * 0.04f, headY - h * 0.14f),
            size = Size(headW + w * 0.08f, h * 0.22f),
            cornerRadius = CornerRadius(8f, 8f),
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(headX - w * 0.04f, headY - h * 0.14f),
            size = Size(headW + w * 0.08f, h * 0.22f),
            cornerRadius = CornerRadius(8f, 8f),
            style = Stroke(width = 2.2f),
        )
        drawRoundRect(
            color = Color(0xFF0B0E14),
            topLeft = Offset(headX - w * 0.08f, headY + h * 0.04f),
            size = Size(headW + w * 0.18f, h * 0.065f),
            cornerRadius = CornerRadius(3f, 3f),
        )

        // Handheld Smartphone Gimbal Rig + Pulsing Red Recording LED
        drawRoundRect(
            color = Color(0xFF1E293B),
            topLeft = Offset(w * 0.77f, cy - h * 0.26f),
            size = Size(w * 0.15f, h * 0.24f),
            cornerRadius = CornerRadius(3f, 3f),
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(w * 0.77f, cy - h * 0.26f),
            size = Size(w * 0.15f, h * 0.24f),
            cornerRadius = CornerRadius(3f, 3f),
            style = Stroke(width = 1.8f),
        )
        drawCircle(
            color = NeonRed.copy(alpha = recPulse),
            radius = w * 0.045f,
            center = Offset(w * 0.845f, cy - h * 0.20f),
        )
    }
}

/**
 * Interactive Roaming NPC Willy G sidewalk bar with live generated voice lines,
 * livestream viewer tally, and dialogue modal.
 */
@Composable
fun WillyGRoamingBar(
    locationName: String,
    onAskPoliceActivity: () -> Unit,
    onStreamShoutout: () -> Unit,
    onSpeakVoice: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showDialog by remember { mutableStateOf(false) }
    var speechIndex by remember { mutableIntStateOf(0) }

    val infiniteTransition = rememberInfiniteTransition(label = "WillyGRec")
    val recAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "RecBlink",
    )

    LaunchedEffect(Unit) {
        while (true) {
            delay(5000L)
            speechIndex = (speechIndex + 1) % WILLY_SPEECH_LINES.size
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(AsphaltBlack)
            .border(1.5.dp, BodegaGreen, RoundedCornerShape(6.dp))
            .clickable {
                onSpeakVoice(WILLY_SPEECH_LINES[speechIndex])
                showDialog = true
            }
            .padding(8.dp)
            .testTag("willy_g_roaming_bar"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WillyGPortrait(sizeDp = 48)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "WILLY G (STREETS LA)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BodegaGreen,
                    )
                    Row(
                        modifier = Modifier
                            .background(Color(0xFF161A1D))
                            .border(1.dp, NeonRed, RoundedCornerShape(2.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(NeonRed.copy(alpha = recAlpha), CircleShape),
                        )
                        Text("LIVE", style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = NeonRed)
                        Icon(Icons.Default.Visibility, contentDescription = null, tint = ChalkWhite, modifier = Modifier.size(9.dp))
                        Text("18.4K", style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.sp), color = ChalkWhite)
                    }
                }

                Text(
                    text = "LIVE VOICE STREAM • TAP TO HEAR & CHAT",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = RainCyan,
                )
            }

            IconButton(
                onClick = {
                    speechIndex = (speechIndex + 1) % WILLY_SPEECH_LINES.size
                    onSpeakVoice(WILLY_SPEECH_LINES[speechIndex])
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("btn_willy_speak"),
            ) {
                Icon(
                    imageVector = Icons.Default.Campaign,
                    contentDescription = "Hear Willy G Voice Line",
                    tint = BodegaGreen,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }

    if (showDialog) {
        WillyGDialogueDialog(
            locationName = locationName,
            onAskPoliceActivity = {
                onAskPoliceActivity()
                showDialog = false
            },
            onStreamShoutout = {
                onStreamShoutout()
                showDialog = false
            },
            onDismiss = { showDialog = false },
        )
    }
}

@Composable
fun WillyGDialogueDialog(
    locationName: String,
    onAskPoliceActivity: () -> Unit,
    onStreamShoutout: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = BrickDark,
            border = androidx.compose.foundation.BorderStroke(2.dp, BodegaGreen),
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp)
                .testTag("willy_g_dialogue_modal"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WillyGPortrait(sizeDp = 42)
                        Column {
                            Text("WILLY G (FILM THE POLICE LA)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = BodegaGreen)
                            Text("PATROLLING: $locationName", style = MaterialTheme.typography.labelSmall, color = RainCyan)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ChalkWhite)
                    }
                }

                Surface(
                    color = AsphaltBlack,
                    shape = RoundedCornerShape(4.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderPixel),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "\"Yo KRAPPY! Willy G here live on YouTube and TikTok. We hold public servants accountable on these Hollywood streets. Officers think twice when the camera's rolling! What's the move?\"",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                        color = ChalkWhite,
                        modifier = Modifier.padding(10.dp),
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(
                        onClick = onAskPoliceActivity,
                        colors = ButtonDefaults.buttonColors(containerColor = RainCyan, contentColor = AsphaltBlack),
                        modifier = Modifier.fillMaxWidth().height(42.dp).testTag("btn_willy_intel"),
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ASK ABOUT POLICE ACTIVITY (FREE TIP)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }

                    Button(
                        onClick = onStreamShoutout,
                        colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                        modifier = Modifier.fillMaxWidth().height(42.dp).testTag("btn_willy_shoutout"),
                    ) {
                        Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("STREAM SHOUTOUT (+CRED & KARMA)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}
