package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideIn
import androidx.compose.animation.slideOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SouthEast
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.simulation.MoralAlignment
import com.example.simulation.MoralChoice
import com.example.simulation.MoralDilemmaState
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ConcreteSurface
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.NeonRed
import com.example.ui.theme.PixelCrtAmber
import com.example.ui.theme.PixelCrtGreen
import com.example.ui.theme.PixelMoralBenevolent
import com.example.ui.theme.PixelMoralHustle
import com.example.ui.theme.PixelMoralRuthless
import com.example.ui.theme.PixelNeonCyan
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber

/**
 * Interactive Moral Survival Dilemma Notification Card System.
 * Freezes idle progress while open, prompting the player to weigh high-stakes moral choices,
 * survival trade-offs, and tangible rewards before resuming street life.
 */
@Composable
fun MoralDilemmaCardOverlay(
    state: MoralDilemmaState?,
    onSelectChoice: (String) -> Unit,
    onDismissOrResume: () -> Unit,
    modifier: Modifier = Modifier,
    topClearance: Dp = 12.dp,
) {
    if (state == null) return

    var isMinimized by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "dilemma_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.70f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    BackHandler(enabled = !isMinimized) {
        isMinimized = true
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compactMode = maxHeight < 520.dp || maxWidth < 380.dp
        val maxPopupWidth = (maxWidth - 16.dp).coerceAtLeast(260.dp).coerceAtMost(460.dp)
        val maxPopupHeight = (maxHeight - topClearance - 16.dp).coerceAtLeast(240.dp)

        // Expanded Interactive Dilemma Card (Centered Modal)
        AnimatedVisibility(
            visible = !isMinimized,
            enter = slideIn(
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                initialOffset = { size -> IntOffset(x = 0, y = -size.height / 2) },
            ) + scaleIn(
                initialScale = 0.90f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            ) + fadeIn(animationSpec = tween(durationMillis = 200)),
            exit = slideOut(
                animationSpec = tween(durationMillis = 240, easing = FastOutLinearInEasing),
                targetOffset = { size -> IntOffset(x = 0, y = -size.height / 2) },
            ) + scaleOut(
                targetScale = 0.90f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
                animationSpec = tween(durationMillis = 240, easing = FastOutLinearInEasing),
            ) + fadeOut(animationSpec = tween(durationMillis = 180)),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 8.dp, vertical = topClearance),
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = maxPopupWidth)
                    .fillMaxWidth(0.96f)
                    .heightIn(max = maxPopupHeight)
                    .shadow(elevation = 16.dp, shape = RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(AsphaltBlack)
                    .border(2.dp, StreetAmber.copy(alpha = pulseAlpha), RoundedCornerShape(8.dp))
                    .testTag("dilemma_overlay_card"),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // 1. TOP HEADER STRIP WITH PAUSE INDICATOR
                    DilemmaHeaderStrip(
                        dilemmaTitle = state.dilemma.title,
                        isResolved = state.isResolved,
                        pulseAlpha = pulseAlpha,
                        onMinimize = { isMinimized = true },
                        compactMode = compactMode,
                    )

                    // 2. SCROLLABLE DILEMMA BODY & CHOICES
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = if (compactMode) 10.dp else 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Location & Subject Badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = state.dilemma.locationLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                ),
                                color = PixelNeonCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Surface(
                                color = BrickDark,
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, BorderPixel),
                            ) {
                                Text(
                                    text = state.dilemma.victimOrNpc,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                    ),
                                    color = StreetAmber,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }

                        // Lore Description Box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ConcreteSurface, RoundedCornerShape(6.dp))
                                .border(1.dp, SteelPanel, RoundedCornerShape(6.dp))
                                .padding(if (compactMode) 8.dp else 12.dp),
                        ) {
                            Text(
                                text = state.dilemma.loreDescription,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = if (compactMode) 12.sp else 13.5.sp,
                                    lineHeight = if (compactMode) 16.sp else 19.sp,
                                    color = ChalkWhite,
                                ),
                            )
                        }

                        // Urgent Dilemma Question Banner
                        if (!state.isResolved) {
                            Text(
                                text = state.dilemma.urgentQuestion,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (compactMode) 11.5.sp else 12.5.sp,
                                ),
                                color = StreetAmber,
                            )
                        }

                        // Interactive Choices or Resolved Breakdown
                        if (!state.isResolved) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                state.dilemma.choices.forEach { choice ->
                                    MoralChoiceCard(
                                        choice = choice,
                                        onClick = { onSelectChoice(choice.id) },
                                        compactMode = compactMode,
                                    )
                                }
                            }
                        } else {
                            // Resolved Screen Breakdown
                            DilemmaResolvedView(
                                state = state,
                                onResume = onDismissOrResume,
                                compactMode = compactMode,
                            )
                        }
                    }
                }
            }
        }

        // Minimized Heads-Up Notification Pill (Anchored at Top when collapsed)
        AnimatedVisibility(
            visible = isMinimized,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topClearance, start = 12.dp, end = 12.dp),
        ) {
            MinimizedDilemmaPill(
                dilemmaTitle = state.dilemma.title,
                isResolved = state.isResolved,
                pulseAlpha = pulseAlpha,
                onReopen = { isMinimized = false },
            )
        }
    }
}

@Composable
private fun DilemmaHeaderStrip(
    dilemmaTitle: String,
    isResolved: Boolean,
    pulseAlpha: Float,
    onMinimize: () -> Unit,
    compactMode: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BrickDark)
                .border(BorderStroke(1.dp, BorderPixel))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (isResolved) Icons.Default.CheckCircle else Icons.Default.PauseCircle,
                    contentDescription = null,
                    tint = if (isResolved) BodegaGreen else NeonRed.copy(alpha = pulseAlpha),
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (isResolved) "DILEMMA RESOLVED" else "MORAL SURVIVAL DILEMMA",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (compactMode) 9.5.sp else 11.sp,
                    ),
                    color = if (isResolved) BodegaGreen else NeonRed,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!isResolved) {
                    Surface(
                        color = NeonRed.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(3.dp),
                        border = BorderStroke(1.dp, NeonRed.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = "PAUSED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.5.sp,
                            ),
                            color = NeonRed,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
            }

            IconButton(
                onClick = onMinimize,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("btn_minimize_dilemma"),
            ) {
                Icon(
                    imageVector = Icons.Default.SouthEast,
                    contentDescription = "Minimize Dilemma Card",
                    tint = ChalkWhite,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Animated Danger/Warning Stripe
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(if (isResolved) BodegaGreen else StreetAmber.copy(alpha = pulseAlpha)),
        )
    }
}

@Composable
private fun MoralChoiceCard(
    choice: MoralChoice,
    onClick: () -> Unit,
    compactMode: Boolean,
) {
    val accentColor = when (choice.alignment) {
        MoralAlignment.BENEVOLENT -> PixelMoralBenevolent
        MoralAlignment.RUTHLESS -> PixelMoralRuthless
        MoralAlignment.HUSTLE -> PixelMoralHustle
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(ConcreteSurface)
            .border(1.5.dp, accentColor.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(if (compactMode) 10.dp else 12.dp)
            .testTag("dilemma_choice_btn_${choice.id}"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = choice.alignment.badge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.5.sp,
                    ),
                    color = accentColor,
                )
                Text(
                    text = choice.actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compactMode) 11.5.sp else 13.sp,
                    ),
                    color = ChalkWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = "CONSEQUENCES: ${choice.consequencePreview}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compactMode) 10.sp else 11.sp,
                ),
                color = AshGrey,
            )
        }
    }
}

@Composable
private fun DilemmaResolvedView(
    state: MoralDilemmaState,
    onResume: () -> Unit,
    compactMode: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ConcreteSurface, RoundedCornerShape(6.dp))
                .border(1.5.dp, BodegaGreen, RoundedCornerShape(6.dp))
                .padding(if (compactMode) 10.dp else 14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = BodegaGreen,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "OUTCOME RECORDED",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp,
                        ),
                        color = BodegaGreen,
                    )
                }

                Text(
                    text = state.resolutionNarration ?: "Your choice echoed across 6th Street.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = if (compactMode) 12.sp else 13.sp,
                        lineHeight = if (compactMode) 16.sp else 18.sp,
                        color = ChalkWhite,
                    ),
                )

                if (!state.statusBanner.isNullOrBlank()) {
                    Text(
                        text = state.statusBanner,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                        ),
                        color = StreetAmber,
                    )
                }
            }
        }

        Button(
            onClick = onResume,
            colors = ButtonDefaults.buttonColors(
                containerColor = BodegaGreen,
                contentColor = AsphaltBlack,
            ),
            shape = MaterialTheme.shapes.small,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("dilemma_confirm_resume_btn"),
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "RESUME STREET LIFE (UNPAUSE IDLE)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MinimizedDilemmaPill(
    dilemmaTitle: String,
    isResolved: Boolean,
    pulseAlpha: Float,
    onReopen: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .shadow(elevation = 10.dp, shape = RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(BrickDark.copy(alpha = 0.98f))
            .border(1.5.dp, if (isResolved) BodegaGreen else NeonRed.copy(alpha = pulseAlpha), RoundedCornerShape(14.dp))
            .clickable(onClick = onReopen)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("dilemma_minimize_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (isResolved) BodegaGreen.copy(alpha = 0.2f) else NeonRed.copy(alpha = 0.2f))
                .border(1.dp, if (isResolved) BodegaGreen else NeonRed, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isResolved) Icons.Default.CheckCircle else Icons.Default.PauseCircle,
                contentDescription = null,
                tint = if (isResolved) BodegaGreen else NeonRed,
                modifier = Modifier.size(18.dp),
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = if (isResolved) "DILEMMA RESOLVED • TAP TO RESUME" else "SURVIVAL DILEMMA • TIME FROZEN",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = if (isResolved) BodegaGreen else NeonRed,
            )
            Text(
                text = dilemmaTitle,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = ChalkWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(StreetAmber.copy(alpha = 0.16f))
                .border(1.dp, StreetAmber.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.OpenInFull,
                contentDescription = "Open Dilemma Card",
                tint = StreetAmber,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
