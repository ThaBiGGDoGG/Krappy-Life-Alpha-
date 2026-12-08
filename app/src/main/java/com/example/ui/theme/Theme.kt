package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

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

private val PixelShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(8.dp),
)

@Composable
fun KrappyLifeTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = KrappyColorScheme,
        typography = Typography,
        shapes = PixelShapes,
        content = content,
    )
}
