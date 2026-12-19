package com.bootcreator.studio.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bootcreator.studio.R

object BasColors {
    val Bg = Color(0xFF070B12)
    val BgDeep = Color(0xFF04070C)
    val Surface = Color(0xFF0D131D)
    val SurfaceRaised = Color(0xFF111A27)
    val SurfaceSoft = Color(0xFF151F2D)
    val Line = Color(0x24A4B8D3)
    val Text = Color(0xFFF4F7FB)
    val TextSoft = Color(0xFFC5CEDA)
    val Muted = Color(0xFF8995A7)
    val Accent = Color(0xFF6FE3F4)
    val AccentStrong = Color(0xFF28C9DF)
    val Accent2 = Color(0xFF8EA3FF)
    val Success = Color(0xFF67DEA3)
    val Warning = Color(0xFFFFBD70)
    val Danger = Color(0xFFFF7389)
}

object BasRadius {
    val Sm = 8.dp
    val Md = 14.dp
    val Lg = 20.dp
    val Xl = 26.dp
}

private val BasShapes = Shapes(
    small = RoundedCornerShape(BasRadius.Sm),
    medium = RoundedCornerShape(BasRadius.Md),
    large = RoundedCornerShape(BasRadius.Lg),
    extraLarge = RoundedCornerShape(BasRadius.Xl),
)

@OptIn(ExperimentalTextApi::class)
val FredokaFontFamily = FontFamily(
    Font(
        resId = R.font.fredoka_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.fredoka_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = R.font.fredoka_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
)

private val BasDarkColorScheme = darkColorScheme(
    primary = BasColors.Accent,
    onPrimary = BasColors.BgDeep,
    primaryContainer = Color(0xFF133340),
    onPrimaryContainer = BasColors.Accent,
    secondary = BasColors.Accent2,
    onSecondary = BasColors.BgDeep,
    secondaryContainer = Color(0xFF1D2442),
    onSecondaryContainer = BasColors.Accent2,
    tertiary = BasColors.Success,
    onTertiary = BasColors.BgDeep,
    background = BasColors.Bg,
    onBackground = BasColors.Text,
    surface = BasColors.Surface,
    onSurface = BasColors.Text,
    surfaceVariant = BasColors.SurfaceRaised,
    onSurfaceVariant = BasColors.TextSoft,
    surfaceContainerLowest = BasColors.BgDeep,
    surfaceContainerLow = BasColors.Surface,
    surfaceContainer = BasColors.SurfaceRaised,
    surfaceContainerHigh = BasColors.SurfaceSoft,
    outline = BasColors.Line,
    outlineVariant = BasColors.Line,
    error = BasColors.Danger,
    onError = BasColors.BgDeep,
)

private val BasTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FredokaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FredokaFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FredokaFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FredokaFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FredokaFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
)

@Composable
fun BasTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BasDarkColorScheme,
        typography = BasTypography,
        shapes = BasShapes,
        content = content,
    )
}
