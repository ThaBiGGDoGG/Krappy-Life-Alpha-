package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.model.VisualStyleMode

val LocalVisualStyle = staticCompositionLocalOf { VisualStyleMode.CLEAN }

private val KrappyColorScheme = darkColorScheme(
    primary = NeonRed,
    onPrimary = ChalkWhite,
    primaryContainer = SteelPanel,
    onPrimaryContainer = ChalkWhite,
    secondary = StreetAmber,
    onSecondary = AsphaltBlack,
    secondaryContainer = ConcreteSurface,
    onSecondaryContainer = StreetAmber,
    tertiary = RainCyan,
    onTertiary = AsphaltBlack,
    background = AsphaltBlack,
    onBackground = ChalkWhite,
    surface = BrickDark,
    onSurface = ChalkWhite,
    surfaceVariant = ConcreteSurface,
    onSurfaceVariant = AshGrey,
    outline = BorderPixel,
    error = CrimsonGlow,
    onError = AsphaltBlack,
)

private val RetroColorScheme = darkColorScheme(
    primary = PixelCrtAmber,
    onPrimary = AsphaltBlack,
    primaryContainer = PixelDeepVoid,
    onPrimaryContainer = PixelCrtAmber,
    secondary = PixelCrtGreen,
    onSecondary = AsphaltBlack,
    secondaryContainer = BrickDark,
    onSecondaryContainer = PixelCrtGreen,
    tertiary = PixelNeonCyan,
    onTertiary = AsphaltBlack,
    background = PixelDeepVoid,
    onBackground = ChalkWhite,
    surface = BrickDark,
    onSurface = ChalkWhite,
    surfaceVariant = ConcreteSurface,
    onSurfaceVariant = PixelCrtAmber,
    outline = PixelCrtAmber,
    error = CrimsonGlow,
    onError = AsphaltBlack,
)

private val PixelColorScheme = darkColorScheme(
    primary = PixelNeonCyan,
    onPrimary = AsphaltBlack,
    primaryContainer = SteelPanel,
    onPrimaryContainer = PixelNeonCyan,
    secondary = PixelToxicSlime,
    onSecondary = AsphaltBlack,
    secondaryContainer = ConcreteSurface,
    onSecondaryContainer = PixelToxicSlime,
    tertiary = StreetAmber,
    onTertiary = AsphaltBlack,
    background = AsphaltBlack,
    onBackground = ChalkWhite,
    surface = BrickDark,
    onSurface = ChalkWhite,
    surfaceVariant = ConcreteSurface,
    onSurfaceVariant = ChalkWhite,
    outline = PixelNeonCyan,
    error = NeonRed,
    onError = ChalkWhite,
)

private val CleanShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(12.dp),
)

private val RetroShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(8.dp),
)

private val PixelSharpShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(2.dp),
    large = RoundedCornerShape(2.dp),
    extraLarge = RoundedCornerShape(2.dp),
)

@Composable
fun KrappyLifeTheme(
    visualStyle: VisualStyleMode = VisualStyleMode.CLEAN,
    content: @Composable () -> Unit,
) {
    val colorScheme = when (visualStyle) {
        VisualStyleMode.CLEAN, VisualStyleMode.SCAN_LINES -> KrappyColorScheme
        VisualStyleMode.RETRO -> RetroColorScheme
        VisualStyleMode.PIXEL -> PixelColorScheme
    }
    val shapes = when (visualStyle) {
        VisualStyleMode.CLEAN, VisualStyleMode.SCAN_LINES -> CleanShapes
        VisualStyleMode.RETRO -> RetroShapes
        VisualStyleMode.PIXEL -> PixelSharpShapes
    }
    val typography = when (visualStyle) {
        VisualStyleMode.CLEAN, VisualStyleMode.SCAN_LINES -> Typography
        VisualStyleMode.RETRO -> RetroTypography
        VisualStyleMode.PIXEL -> PixelTypography
    }

    CompositionLocalProvider(LocalVisualStyle provides visualStyle) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}
