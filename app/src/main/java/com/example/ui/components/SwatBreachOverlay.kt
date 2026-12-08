package com.example.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.simulation.PoliceVisitState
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

/**
 * Pixel-art portrait for LAPD SWAT Team Leader Detective Patrick Aluotto in KRAPPY style.
 */
@Composable
fun DetPatrickAluottoPortrait(
    modifier: Modifier = Modifier,
    sizeDp: Int = 64,
    isBreaching: Boolean = false,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "AluottoSignal")
    val handPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Restart,
        ),
        label = "AluottoHand",
    )

    Canvas(
        modifier = modifier
            .size(sizeDp.dp)
            .background(Color(0xFF0A0F1D), RoundedCornerShape(4.dp))
            .border(2.dp, NeonRed, RoundedCornerShape(4.dp)),
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.56f
        val outline = Color(0xFF0A0C10)

        // Dark Navy SWAT Uniform Shoulders with left highlight & outline
        val torsoTop = cy + h * 0.12f
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF283548), Color(0xFF151C28))),
            topLeft = Offset(cx - w * 0.44f, torsoTop),
            size = Size(w * 0.88f, h * 0.36f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(cx - w * 0.44f, torsoTop),
            size = Size(w * 0.88f, h * 0.36f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 2.6f),
        )

        // Heavy Ballistic Plate Carrier Vest with outline
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF18202C), Color(0xFF0B0F17))),
            topLeft = Offset(cx - w * 0.35f, torsoTop + h * 0.02f),
            size = Size(w * 0.70f, h * 0.34f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(cx - w * 0.35f, torsoTop + h * 0.02f),
            size = Size(w * 0.70f, h * 0.34f),
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(width = 2f),
        )

        // "LAPD SWAT" Stencil Patch Bar
        drawRect(
            color = Color(0xFFE2E8F0),
            topLeft = Offset(cx - w * 0.24f, torsoTop + h * 0.06f),
            size = Size(w * 0.48f, h * 0.055f),
        )
        // Gold Detective Shield Badge with outline
        drawOval(
            color = Color(0xFFFFD54F),
            topLeft = Offset(cx - w * 0.24f, torsoTop + h * 0.14f),
            size = Size(w * 0.13f, h * 0.16f),
        )
        drawOval(
            color = outline,
            topLeft = Offset(cx - w * 0.24f, torsoTop + h * 0.14f),
            size = Size(w * 0.13f, h * 0.16f),
            style = Stroke(width = 1.5f),
        )

        // Shoulder Radio Wire + Mic Headset
        drawLine(
            color = outline,
            start = Offset(cx + w * 0.30f, torsoTop + h * 0.08f),
            end = Offset(cx + w * 0.21f, cy - h * 0.06f),
            strokeWidth = 3f,
            cap = StrokeCap.Round,
        )
        drawRoundRect(
            color = Color(0xFF334155),
            topLeft = Offset(cx + w * 0.17f, cy - h * 0.09f),
            size = Size(w * 0.11f, h * 0.08f),
            cornerRadius = CornerRadius(2f, 2f),
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(cx + w * 0.17f, cy - h * 0.09f),
            size = Size(w * 0.11f, h * 0.08f),
            cornerRadius = CornerRadius(2f, 2f),
            style = Stroke(width = 1.5f),
        )

        // Rounded-rect Angular Head with gradient skin & thick outline
        val headW = w * 0.50f
        val headH = h * 0.43f
        val headX = cx - headW * 0.5f
        val headY = cy - h * 0.26f
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFFE3BA94), Color(0xFFBC8D65))),
            topLeft = Offset(headX, headY),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(9f, 9f),
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(headX, headY),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(9f, 9f),
            style = Stroke(width = 2.6f),
        )

        // Light Tactical Stubble on Jaw
        drawRoundRect(
            color = Color(0xFF5D534C).copy(alpha = 0.35f),
            topLeft = Offset(headX + w * 0.04f, headY + headH * 0.56f),
            size = Size(headW - w * 0.08f, headH * 0.36f),
            cornerRadius = CornerRadius(5f, 5f),
        )

        // Sharp Focused Eyes (sclera, dark pupils, white specular glints, fierce angled brows)
        val eyeY = headY + headH * 0.46f
        drawLine(Color(0xFF2B211E), Offset(cx - w * 0.17f, eyeY - h * 0.09f), Offset(cx - w * 0.04f, eyeY - h * 0.06f), strokeWidth = 2.6f, cap = StrokeCap.Round)
        drawLine(Color(0xFF2B211E), Offset(cx + w * 0.04f, eyeY - h * 0.06f), Offset(cx + w * 0.17f, eyeY - h * 0.09f), strokeWidth = 2.6f, cap = StrokeCap.Round)
        drawCircle(Color.White, w * 0.052f, Offset(cx - w * 0.105f, eyeY))
        drawCircle(Color.White, w * 0.052f, Offset(cx + w * 0.105f, eyeY))
        drawCircle(Color(0xFF1E293B), w * 0.030f, Offset(cx - w * 0.105f, eyeY))
        drawCircle(Color(0xFF1E293B), w * 0.030f, Offset(cx + w * 0.105f, eyeY))
        drawCircle(Color.White, w * 0.013f, Offset(cx - w * 0.115f, eyeY - h * 0.014f))
        drawCircle(Color.White, w * 0.013f, Offset(cx + w * 0.095f, eyeY - h * 0.014f))

        // Firm tactical mouth
        drawLine(Color(0xFF54372B), Offset(cx - w * 0.08f, headY + headH * 0.78f), Offset(cx + w * 0.08f, headY + headH * 0.76f), strokeWidth = 2.2f, cap = StrokeCap.Round)

        // Cropped Military Taper Dark Brown Hair beneath helmet
        drawRoundRect(
            color = Color(0xFF3A2620),
            topLeft = Offset(headX - w * 0.02f, headY - h * 0.06f),
            size = Size(headW + w * 0.04f, h * 0.12f),
            cornerRadius = CornerRadius(5f, 5f),
        )

        // SWAT Ballistic Helmet with outline & Flipped-up Tactical Goggles with diagonal lens glint
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF222A38), Color(0xFF0E131C))),
            topLeft = Offset(cx - w * 0.30f, headY - h * 0.18f),
            size = Size(w * 0.60f, h * 0.18f),
            cornerRadius = CornerRadius(8f, 8f),
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(cx - w * 0.30f, headY - h * 0.18f),
            size = Size(w * 0.60f, h * 0.18f),
            cornerRadius = CornerRadius(8f, 8f),
            style = Stroke(width = 2.4f),
        )
        drawRoundRect(
            color = Color(0xFF0284C7).copy(alpha = 0.88f),
            topLeft = Offset(cx - w * 0.23f, headY - h * 0.13f),
            size = Size(w * 0.46f, h * 0.075f),
            cornerRadius = CornerRadius(3f, 3f),
        )
        drawLine(
            color = Color.White.copy(alpha = 0.38f),
            start = Offset(cx - w * 0.18f, headY - h * 0.12f),
            end = Offset(cx - w * 0.08f, headY - h * 0.06f),
            strokeWidth = 2f,
        )

        // Commanding Hand-Signal Animation (if breaching)
        if (isBreaching) {
            val signalOffset = sin(handPulse) * 4f
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(w * 0.77f, cy - h * 0.18f + signalOffset),
                size = Size(w * 0.15f, h * 0.22f),
                cornerRadius = CornerRadius(4f, 4f),
            )
            drawRoundRect(
                color = outline,
                topLeft = Offset(w * 0.77f, cy - h * 0.18f + signalOffset),
                size = Size(w * 0.15f, h * 0.22f),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 2f),
            )
        }
    }
}

/**
 * Flashing red/white/blue cruiser lightbar + downward strobe wash rendered across the upper area
 * of the gameplay window during police visits & SWAT raids. Non-interactive so canvas touches pass through.
 */
@Composable
fun PoliceUpperLightsOverlay(
    visible: Boolean,
    isSwatRaid: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    val transition = rememberInfiniteTransition(label = "PoliceUpperWindowLights")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSwatRaid) 360 else 560),
            repeatMode = RepeatMode.Restart,
        ),
        label = "PoliceStrobePhase",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isSwatRaid) 56.dp else 44.dp)
            .testTag("police_upper_window_lights"),
    ) {
        val w = size.width
        val h = size.height
        val redActive = phase < 0.48f
        val blueActive = phase >= 0.50f
        val whiteFlash = phase in 0.44f..0.54f || (isSwatRaid && phase in 0.90f..1.0f)

        val redAlpha = if (redActive) (if (isSwatRaid) 0.95f else 0.78f) else 0.18f
        val blueAlpha = if (blueActive) (if (isSwatRaid) 0.95f else 0.78f) else 0.18f

        // Upper window strobe wash cones
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFF1744).copy(alpha = redAlpha * 0.42f),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = h,
            ),
            topLeft = Offset.Zero,
            size = Size(w * 0.52f, h),
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF2979FF).copy(alpha = blueAlpha * 0.42f),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = h,
            ),
            topLeft = Offset(w * 0.48f, 0f),
            size = Size(w * 0.52f, h),
        )

        if (whiteFlash) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = h * 0.72f,
                ),
                topLeft = Offset.Zero,
                size = Size(w, h * 0.72f),
            )
        }

        // Radial flare pods anchored across the upper window edge
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFF1744).copy(alpha = redAlpha * 0.65f), Color.Transparent),
                center = Offset(w * 0.18f, 6f),
                radius = w * 0.28f,
            ),
            radius = w * 0.28f,
            center = Offset(w * 0.18f, 6f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF2979FF).copy(alpha = blueAlpha * 0.65f), Color.Transparent),
                center = Offset(w * 0.82f, 6f),
                radius = w * 0.28f,
            ),
            radius = w * 0.28f,
            center = Offset(w * 0.82f, 6f),
        )

        // Top cruiser lightbar LED segments
        val barH = 7.dp.toPx().coerceAtMost(h * 0.25f)
        drawRect(Color(0xFF0A0D14).copy(alpha = 0.82f), Offset.Zero, Size(w, barH + 2f))
        val segmentCount = 6
        val segW = w / segmentCount
        for (i in 0 until segmentCount) {
            val segColor = when {
                i == 2 || i == 3 -> if (whiteFlash) Color.White else if (i == 2) Color(0xFFFF1744).copy(alpha = redAlpha * 0.65f) else Color(0xFF2979FF).copy(alpha = blueAlpha * 0.65f)
                i < 2 -> Color(0xFFFF1744).copy(alpha = redAlpha)
                else -> Color(0xFF2979FF).copy(alpha = blueAlpha)
            }
            drawRoundRect(
                color = segColor,
                topLeft = Offset(i * segW + 4f, 1.5f),
                size = Size((segW - 8f).coerceAtLeast(4f), barH - 2f),
                cornerRadius = CornerRadius(3f, 3f),
            )
        }
    }
}

/**
 * Compact flashing red/white/blue cruiser LED strip placed at the top edge of Police/SWAT popups.
 */
@Composable
fun PoliceCruiserLightbarStrip(
    isSwatRaid: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "PopupCruiserLightbar")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSwatRaid) 340 else 520),
            repeatMode = RepeatMode.Restart,
        ),
        label = "PopupCruiserPhase",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .background(Color(0xFF090C12))
            .testTag("police_popup_lightbar_strip"),
    ) {
        val w = size.width
        val h = size.height
        val redOn = phase < 0.48f
        val blueOn = phase >= 0.50f
        val centerStrobe = phase in 0.44f..0.54f || (isSwatRaid && phase >= 0.90f)

        val segW = w / 5f
        val redColor = Color(0xFFFF1744).copy(alpha = if (redOn) 1f else 0.22f)
        val blueColor = Color(0xFF2979FF).copy(alpha = if (blueOn) 1f else 0.22f)
        val midColor = if (centerStrobe) Color.White else Color(0xFF334155)

        drawRect(redColor, Offset(0f, 0f), Size(segW * 2f - 2f, h))
        drawRect(midColor, Offset(segW * 2f + 1f, 0f), Size(segW - 2f, h))
        drawRect(blueColor, Offset(segW * 3f + 2f, 0f), Size(segW * 2f - 2f, h))
    }
}

/**
 * Tactical SWAT Raid & Breach Overlay commanding operations by Det. Patrick Aluotto
 */
@Composable
fun SwatBreachOverlay(
    visit: PoliceVisitState,
    screenShakeAndFlashEnabled: Boolean,
    onBarricade: () -> Unit,
    onHideCloset: () -> Unit,
    onSurrender: () -> Unit,
    onEvadeFireEscape: () -> Unit,
    modifier: Modifier = Modifier,
    compactMode: Boolean = false,
) {
    val flashAlpha = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "SwatAlarm")
    val strobeColor by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(400),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "SwatStrobe",
    )

    // Flashbang effect when breach occurs or time runs out
    LaunchedEffect(visit.secondsRemaining, visit.kickedDoorIn) {
        if (screenShakeAndFlashEnabled && (visit.kickedDoorIn || visit.secondsRemaining <= 2)) {
            flashAlpha.snapTo(0.85f)
            flashAlpha.animateTo(0f, animationSpec = tween(600))
        }
    }

    val outerPad = if (compactMode) 6.dp else 8.dp
    val sectionGap = if (compactMode) 5.dp else 7.dp
    val buttonGap = if (compactMode) 6.dp else 8.dp

    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AsphaltBlack.copy(alpha = 0.96f))
                .padding(outerPad)
                .testTag("swat_raid_overlay"),
            verticalArrangement = Arrangement.spacedBy(sectionGap),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(sectionGap),
            ) {
                // RED SWAT ALERT BANNER WITH MEGAPHONE WARNING
                Surface(
                    color = NeonRed.copy(alpha = strobeColor * 0.35f),
                    shape = RoundedCornerShape(4.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, NeonRed),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = if (compactMode) 4.dp else 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = NeonRed,
                                modifier = Modifier.size(if (compactMode) 16.dp else 18.dp),
                            )
                            Text(
                                text = "LAPD SWAT • DET. ALUOTTO",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (compactMode) 10.5.sp else 11.5.sp,
                                ),
                                color = ChalkWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "BREACH ${visit.secondsRemaining}s",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = if (compactMode) 11.sp else 12.sp,
                            ),
                            color = NeonRed,
                            maxLines = 1,
                        )
                    }
                }

                // Portrait and Megaphone Dialogue
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DetPatrickAluottoPortrait(
                        sizeDp = if (compactMode) 46 else 56,
                        isBreaching = true,
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Default.Campaign,
                                contentDescription = null,
                                tint = NeonRed,
                                modifier = Modifier.size(if (compactMode) 14.dp else 15.dp),
                            )
                            Text(
                                text = "MEGAPHONE WARNING:",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (compactMode) 9.5.sp else 10.5.sp,
                                ),
                                color = NeonRed,
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = "\"LAPD SWAT! DETECTIVE PATRICK ALUOTTO! OPEN UP OR WE'RE BREACHING!\"",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = if (compactMode) 10.5.sp else 11.5.sp,
                                lineHeight = if (compactMode) 13.5.sp else 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = ChalkWhite,
                        )
                    }
                }
            }

            // TACTICAL COUNTER-ACTION BUTTONS (2x2 grid with 48dp touch targets)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(buttonGap),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(buttonGap),
                ) {
                    Button(
                        onClick = onBarricade,
                        colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("swat_btn_barricade"),
                    ) {
                        Icon(Icons.Default.DoorFront, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "BARRICADE",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }

                    Button(
                        onClick = onHideCloset,
                        colors = ButtonDefaults.buttonColors(containerColor = RainCyan, contentColor = AsphaltBlack),
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("swat_btn_hide"),
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "HIDE / EVADE",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(buttonGap),
                ) {
                    Button(
                        onClick = onSurrender,
                        colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("swat_btn_surrender"),
                    ) {
                        Text(
                            text = "COOPERATE",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }

                    Button(
                        onClick = onEvadeFireEscape,
                        colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = ChalkWhite),
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("swat_btn_fire_escape"),
                    ) {
                        Text(
                            text = "FIRE ESCAPE",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                }
            }
        }

        // Full Screen Flashbang Overlay (when enabled)
        if (screenShakeAndFlashEnabled && flashAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.White.copy(alpha = flashAlpha.value)),
            )
        }
    }
}
