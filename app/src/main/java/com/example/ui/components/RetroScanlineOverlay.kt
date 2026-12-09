package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.platform.testTag
import com.example.ui.theme.PixelCrtGreen
import com.example.ui.theme.PixelScanlineDark
import com.example.ui.theme.PixelScanlineHighlight
import com.example.ui.theme.PixelVignetteEdge

/**
 * Gritty Retro Urban CRT Scanline & Phosphor Visual Overlay.
 * Renders authentic horizontal scanline raster, moving electron beam sweep,
 * and curved CRT tube edge vignette.
 */
@Composable
fun RetroScanlineOverlay(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    scanlinePitchDp: Float = 3.5f,
    scanlineOpacity: Float = 0.22f,
    beamGlowEnabled: Boolean = true,
    vignetteEnabled: Boolean = true,
) {
    if (!enabled) return

    val infiniteTransition = rememberInfiniteTransition(label = "crt_scanline_anim")
    val beamYFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "crt_beam_sweep",
    )

    val phosphorFlicker by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 180, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "phosphor_flicker",
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("retro_crt_scanlines_overlay"),
    ) {
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@Canvas

        val pitchPx = scanlinePitchDp * density
        val darkLineColor = PixelScanlineDark.copy(alpha = (scanlineOpacity * phosphorFlicker).coerceIn(0.08f, 0.40f))

        // 1. Draw alternating horizontal CRT scanline strips
        var y = 0f
        while (y < height) {
            drawLine(
                color = darkLineColor,
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = (pitchPx * 0.45f).coerceAtLeast(1f),
            )
            y += pitchPx
        }

        // 2. Draw CRT electron beam sweep line with glowing ambient phosphor trail
        if (beamGlowEnabled) {
            val beamY = beamYFraction * height
            val beamHeight = 48f * density
            val beamBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    PixelScanlineHighlight.copy(alpha = 0.05f),
                    PixelCrtGreen.copy(alpha = 0.04f),
                    PixelScanlineHighlight.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                startY = beamY - (beamHeight / 2f),
                endY = beamY + (beamHeight / 2f),
            )
            drawRect(
                brush = beamBrush,
                topLeft = Offset(0f, (beamY - beamHeight / 2f).coerceAtLeast(0f)),
                size = Size(width, beamHeight),
            )
        }

        // 3. CRT Curved Tube Vignette (darkened corners & edges)
        if (vignetteEnabled) {
            // Top and bottom tube curve shadows
            val topBarBrush = Brush.verticalGradient(
                colors = listOf(
                    PixelVignetteEdge.copy(alpha = 0.45f),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = 32f * density,
            )
            drawRect(brush = topBarBrush, topLeft = Offset.Zero, size = Size(width, 32f * density))

            val bottomBarBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    PixelVignetteEdge.copy(alpha = 0.55f),
                ),
                startY = height - (36f * density),
                endY = height,
            )
            drawRect(
                brush = bottomBarBrush,
                topLeft = Offset(0f, height - (36f * density)),
                size = Size(width, 36f * density),
            )

            // Side pillar edge tube curvature
            val leftPillarBrush = Brush.horizontalGradient(
                colors = listOf(
                    PixelVignetteEdge.copy(alpha = 0.35f),
                    Color.Transparent,
                ),
                startX = 0f,
                endX = 18f * density,
            )
            drawRect(brush = leftPillarBrush, topLeft = Offset.Zero, size = Size(18f * density, height))

            val rightPillarBrush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    PixelVignetteEdge.copy(alpha = 0.35f),
                ),
                startX = width - (18f * density),
                endX = width,
            )
            drawRect(
                brush = rightPillarBrush,
                topLeft = Offset(width - (18f * density), 0f),
                size = Size(18f * density, height),
            )
        }
    }
}
