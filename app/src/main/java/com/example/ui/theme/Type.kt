package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val SilkscreenFamily = FontFamily(
    Font(R.font.silkscreen, FontWeight.Normal),
    Font(R.font.silkscreen, FontWeight.Bold),
)

val Vt323Family = FontFamily(
    Font(R.font.vt323, FontWeight.Normal),
)

val SpaceMonoFamily = FontFamily(
    Font(R.font.space_mono, FontWeight.Normal),
    Font(R.font.space_mono, FontWeight.Bold),
)

val Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = SilkscreenFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.5.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = SilkscreenFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = SilkscreenFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.4.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = SilkscreenFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 15.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = SpaceMonoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = SpaceMonoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = SilkscreenFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = SilkscreenFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 9.sp,
        lineHeight = 12.sp,
    ),
)

val RetroTypography = Typography(
    displaySmall = Typography.displaySmall.copy(fontFamily = Vt323Family, fontSize = 28.sp, lineHeight = 32.sp),
    headlineMedium = Typography.headlineMedium.copy(fontFamily = Vt323Family, fontSize = 23.sp, lineHeight = 27.sp),
    titleMedium = Typography.titleMedium.copy(fontFamily = Vt323Family, fontSize = 18.sp, lineHeight = 22.sp),
    titleSmall = Typography.titleSmall.copy(fontFamily = Vt323Family, fontSize = 15.sp, lineHeight = 18.sp),
    bodyLarge = Typography.bodyLarge.copy(fontFamily = Vt323Family, fontSize = 18.sp, lineHeight = 22.sp),
    bodyMedium = Typography.bodyMedium.copy(fontFamily = Vt323Family, fontSize = 15.sp, lineHeight = 19.sp),
    labelLarge = Typography.labelLarge.copy(fontFamily = Vt323Family, fontSize = 15.sp, lineHeight = 18.sp),
    labelSmall = Typography.labelSmall.copy(fontFamily = Vt323Family, fontSize = 12.sp, lineHeight = 14.sp),
)

val PixelTypography = Typography(
    displaySmall = Typography.displaySmall.copy(fontFamily = SilkscreenFamily, letterSpacing = 0.8.sp),
    headlineMedium = Typography.headlineMedium.copy(fontFamily = SilkscreenFamily, letterSpacing = 0.6.sp),
    titleMedium = Typography.titleMedium.copy(fontFamily = SilkscreenFamily, letterSpacing = 0.6.sp),
    titleSmall = Typography.titleSmall.copy(fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold),
    bodyLarge = Typography.bodyLarge.copy(fontFamily = SilkscreenFamily, fontSize = 11.sp, lineHeight = 16.sp),
    bodyMedium = Typography.bodyMedium.copy(fontFamily = SilkscreenFamily, fontSize = 10.sp, lineHeight = 14.sp),
    labelLarge = Typography.labelLarge.copy(fontFamily = SilkscreenFamily, letterSpacing = 0.5.sp),
    labelSmall = Typography.labelSmall.copy(fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold),
)
