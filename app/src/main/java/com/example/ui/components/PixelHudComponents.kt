package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.model.WeatherType
import com.example.simulation.DayNightCycleEngine
import com.example.simulation.DayPhase
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ConcreteSurface
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.DimSlate
import com.example.ui.theme.LavenderHaze
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber

fun parseHexColor(hex: String, fallback: Color = SteelPanel): Color {
    return try {
        val cleaned = hex.removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

@Composable
fun PixelPanel(
    modifier: Modifier = Modifier,
    backgroundColor: Color = ConcreteSurface,
    borderColor: Color = BorderPixel,
    content: @Composable () -> Unit,
) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
    Box(modifier = modifier) {
        // Subtle 2dp drop shadow
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 2.dp, y = 2.dp)
                .background(AsphaltBlack.copy(alpha = 0.85f), shape = shape)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(backgroundColor, shape = shape)
                .border(1.5.dp, borderColor, shape = shape)
        ) {
            content()
        }
    }
}

@Composable
fun PixelProgressBar(
    label: String,
    value: Double,
    barColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    isWarningLow: Boolean = value < 25.0,
    rateBadge: String? = null,
) {
    val pct = (value.coerceIn(0.0, 100.0) / 100.0).toFloat()
    val animatedFillColor by animateColorAsState(
        targetValue = if (isWarningLow) CrimsonGlow else barColor,
        label = "barColor",
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isWarningLow) CrimsonGlow else barColor,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isWarningLow) CrimsonGlow else ChalkWhite,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (!rateBadge.isNullOrBlank()) {
                    Text(
                        text = rateBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (rateBadge.startsWith("+")) StreetAmber else CrimsonGlow,
                    )
                }
                Text(
                    text = "${value.toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isWarningLow) CrimsonGlow else AshGrey,
                )
            }
        }

        // Chunky pixel-segmented bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .background(AsphaltBlack)
                .border(1.5.dp, if (isWarningLow) CrimsonGlow else BorderPixel)
                .padding(1.5.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct)
                    .fillMaxHeight()
                    .background(animatedFillColor),
            )
            // Pixel segment ticks overlay
            Row(
                modifier = Modifier.matchParentSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                repeat(9) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(AsphaltBlack.copy(alpha = 0.45f))
                    )
                }
            }
        }
    }
}

@Composable
fun WeatherPill(
    weather: WeatherType,
    secondsRemaining: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (icon, tint) = when (weather) {
        WeatherType.SUNNY -> Icons.Default.WbSunny to StreetAmber
        WeatherType.CLEAR -> Icons.Default.NightsStay to ChalkWhite
        WeatherType.RAIN -> Icons.Default.WaterDrop to RainCyan
        WeatherType.SMOG -> Icons.Default.Cloud to LavenderHaze
        WeatherType.STORM -> Icons.Default.FlashOn to NeonRed
    }

    Row(
        modifier = modifier
            .background(AsphaltBlack)
            .border(1.5.dp, tint.copy(alpha = 0.7f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = weather.label,
            tint = tint,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = "${weather.label} ${secondsRemaining}s",
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            softWrap = false,
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = weather.effectSummary,
            style = MaterialTheme.typography.labelSmall,
            color = DimSlate,
            maxLines = 1,
            softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun DayNightPill(
    progress: Float,
    weather: WeatherType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val light = DayNightCycleEngine.computeLightProperties(progress, weather)
    val (icon, tint) = when (light.phase) {
        DayPhase.SUNRISE -> Icons.Default.Brightness4 to Color(0xFFFFB74D)
        DayPhase.MORNING -> Icons.Default.WbSunny to StreetAmber
        DayPhase.MIDDAY -> Icons.Default.WbSunny to Color(0xFFFFF176)
        DayPhase.SUNSET -> Icons.Default.Brightness4 to Color(0xFFFF7043)
        DayPhase.TWILIGHT -> Icons.Default.NightsStay to LavenderHaze
        DayPhase.DEEP_NIGHT -> Icons.Default.NightsStay to RainCyan
    }

    Row(
        modifier = modifier
            .background(AsphaltBlack)
            .border(1.5.dp, tint.copy(alpha = 0.72f))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Time of day: ${light.phase.label}",
            tint = tint,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = "${light.formattedClock} • ${light.phase.shortLabel}",
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            softWrap = false,
        )
    }
}

