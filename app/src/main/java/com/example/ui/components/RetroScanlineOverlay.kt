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
import androidx.compose.ui.platform.testTag
import com.example.model.VisualStyleMode
import com.example.ui.theme.PixelCrtAmber
import com.example.ui.theme.PixelCrtGreen
import com.example.ui.theme.PixelNeonCyan
import com.example.ui.theme.PixelScanlineDark
import com.example.ui.theme.PixelScanlineHighlight
import com.example.ui.theme.PixelVignetteEdge

/**
 * Dynamic Visual Display Overlay driven by [VisualStyleMode]:
 * - CLEAN: renders nothing (scan lines completely removed)
 * - SCAN_LINES: horizontal CRT raster scanlines & phosphor beam sweep
 * - RETRO: warm 1990s CRT phosphor wash, soft raster scanlines & curved tube vignette
 * - PIXEL: crisp 8-bit sub-pixel matrix grid & sharp neon corner brackets (no scanlines)
 */
@Composable
fun RetroScanlineOverlay(
    modifier: Modifier = Modifier,
    visualStyle: VisualStyleMode = VisualStyleMode.CLEAN,
    scanlinePitchDp: Float = 3.5f,
    scanlineOpacity: Float = 0.20f,
) {
    if (visualStyle == VisualStyleMode.CLEAN) return

    when (visualStyle) {
        VisualStyleMode.SCAN_LINES -> {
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
            Canvas(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("retro_crt_scanlines_overlay"),
            ) {
                val width = size.width
                val height = size.height
                if (width <= 0f || height <= 0f) return@Canvas

                val pitchPx = scanlinePitchDp * density
                val darkLineColor = PixelScanlineDark.copy(alpha = scanlineOpacity.coerceIn(0.08f, 0.34f))
                var y = 0f
                while (y < height) {
                    drawLine(
                        color = darkLineColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = (pitchPx * 0.44f).coerceAtLeast(1f),
                    )
                    y += pitchPx
                }

                val beamY = beamYFraction * height
                val beamHeight = 44f * density
                val beamBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        PixelScanlineHighlight.copy(alpha = 0.05f),
                        PixelScanlineHighlight.copy(alpha = 0.09f),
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
        }

        VisualStyleMode.RETRO -> {
            val infiniteTransition = rememberInfiniteTransition(label = "retro_crt_anim")
            val beamYFraction by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3600, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "retro_beam_sweep",
            )
            val phosphorFlicker by infiniteTransition.animateFloat(
                initialValue = 0.96f,
                targetValue = 1.04f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 190, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "retro_phosphor_flicker",
            )
            Canvas(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("retro_crt_style_overlay"),
            ) {
                val width = size.width
                val height = size.height
                if (width <= 0f || height <= 0f) return@Canvas

                // Subtle 90s amber-green CRT phosphor sheen
                drawRect(
                    color = PixelCrtAmber.copy(alpha = 0.035f * phosphorFlicker),
                    topLeft = Offset.Zero,
                    size = Size(width, height),
                )

                val pitchPx = (scanlinePitchDp + 0.5f) * density
                val lineColor = PixelScanlineDark.copy(alpha = (0.16f * phosphorFlicker).coerceIn(0.08f, 0.28f))
                var y = 0f
                while (y < height) {
                    drawLine(
                        color = lineColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = (pitchPx * 0.42f).coerceAtLeast(1f),
                    )
                    y += pitchPx
                }

                // Moving green-amber CRT electron beam
                val beamY = beamYFraction * height
                val beamHeight = 52f * density
                val beamBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        PixelCrtGreen.copy(alpha = 0.04f),
                        PixelCrtAmber.copy(alpha = 0.05f),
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

                // Curved CRT cabinet edge vignette
                val topBar = Brush.verticalGradient(
                    colors = listOf(PixelVignetteEdge.copy(alpha = 0.45f), Color.Transparent),
                    startY = 0f,
                    endY = 34f * density,
                )
                drawRect(brush = topBar, topLeft = Offset.Zero, size = Size(width, 34f * density))

                val bottomBar = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, PixelVignetteEdge.copy(alpha = 0.55f)),
                    startY = height - (38f * density),
                    endY = height,
                )
                drawRect(
                    brush = bottomBar,
                    topLeft = Offset(0f, height - (38f * density)),
                    size = Size(width, 38f * density),
                )

                val leftBar = Brush.horizontalGradient(
                    colors = listOf(PixelVignetteEdge.copy(alpha = 0.34f), Color.Transparent),
                    startX = 0f,
                    endX = 18f * density,
                )
                drawRect(brush = leftBar, topLeft = Offset.Zero, size = Size(18f * density, height))

                val rightBar = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, PixelVignetteEdge.copy(alpha = 0.34f)),
                    startX = width - (18f * density),
                    endX = width,
                )
                drawRect(
                    brush = rightBar,
                    topLeft = Offset(width - (18f * density), 0f),
                    size = Size(18f * density, height),
                )
            }
        }

        VisualStyleMode.PIXEL -> {
            Canvas(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("pixel_8bit_style_overlay"),
            ) {
                val width = size.width
                val height = size.height
                if (width <= 0f || height <= 0f) return@Canvas

                // Ultra-light 8-bit micro pixel grid (horizontal + vertical, crisp & non-blurry)
                val gridStep = 8f * density
                val gridColor = PixelNeonCyan.copy(alpha = 0.032f)
                var x = 0f
                while (x < width) {
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, height),
                        strokeWidth = 1f,
                    )
                    x += gridStep
                }
                var y = 0f
                while (y < height) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1f,
                    )
                    y += gridStep
                }

                // Crisp 8-bit arcade pixel-stepped corner brackets
                val px = 4f * density
                val bracketLen = px * 4f
                val cornerColor = PixelCrtGreen.copy(alpha = 0.30f)
                // Top-left
                drawRect(cornerColor, topLeft = Offset(px, px), size = Size(bracketLen, px))
                drawRect(cornerColor, topLeft = Offset(px, px), size = Size(px, bracketLen))
                // Top-right
                drawRect(cornerColor, topLeft = Offset(width - px - bracketLen, px), size = Size(bracketLen, px))
                drawRect(cornerColor, topLeft = Offset(width - px * 2f, px), size = Size(px, bracketLen))
                // Bottom-left
                drawRect(cornerColor, topLeft = Offset(px, height - px * 2f), size = Size(bracketLen, px))
                drawRect(cornerColor, topLeft = Offset(px, height - px - bracketLen), size = Size(px, bracketLen))
                // Bottom-right
                drawRect(cornerColor, topLeft = Offset(width - px - bracketLen, height - px * 2f), size = Size(bracketLen, px))
                drawRect(cornerColor, topLeft = Offset(width - px * 2f, height - px - bracketLen), size = Size(px, bracketLen))
            }
        }

        VisualStyleMode.CLEAN -> Unit
    }
}
