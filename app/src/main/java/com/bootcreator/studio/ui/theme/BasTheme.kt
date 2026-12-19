package com.bootcreator.studio.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bootcreator.studio.R
import com.bootcreator.studio.core.data.BasAppSettings

@Immutable
data class BasExtraColors(
    val success: Color,
    val onSuccess: Color,
    val warning: Color,
    val onWarning: Color,
)

private val DarkExtraColors = BasExtraColors(
    success = Color(0xFF67DEA3),
    onSuccess = Color(0xFF042616),
    warning = Color(0xFFFFBD70),
    onWarning = Color(0xFF2B1800),
)

private val LightExtraColors = BasExtraColors(
    success = Color(0xFF157D4C),
    onSuccess = Color(0xFFFFFFFF),
    warning = Color(0xFFB35E00),
    onWarning = Color(0xFFFFFFFF),
)

val LocalBasExtraColors = staticCompositionLocalOf { DarkExtraColors }

object BasColors {
    val Bg: Color @Composable get() = MaterialTheme.colorScheme.background
    val BgDeep: Color @Composable get() = MaterialTheme.colorScheme.surfaceContainerLowest
    val Surface: Color @Composable get() = MaterialTheme.colorScheme.surfaceContainerLow
    val SurfaceRaised: Color @Composable get() = MaterialTheme.colorScheme.surfaceContainer
    val SurfaceSoft: Color @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh
    val Line: Color @Composable get() = MaterialTheme.colorScheme.outlineVariant
    val Text: Color @Composable get() = MaterialTheme.colorScheme.onSurface
    val TextSoft: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val Muted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
    val Accent: Color @Composable get() = MaterialTheme.colorScheme.primary
    val AccentStrong: Color @Composable get() = MaterialTheme.colorScheme.primary
    val Accent2: Color @Composable get() = MaterialTheme.colorScheme.secondary
    val OnAccent: Color @Composable get() = MaterialTheme.colorScheme.onPrimary
    val OnAccent2: Color @Composable get() = MaterialTheme.colorScheme.onSecondary
    val Success: Color @Composable get() = LocalBasExtraColors.current.success
    val OnSuccess: Color @Composable get() = LocalBasExtraColors.current.onSuccess
    val Warning: Color @Composable get() = LocalBasExtraColors.current.warning
    val OnWarning: Color @Composable get() = LocalBasExtraColors.current.onWarning
    val Danger: Color @Composable get() = MaterialTheme.colorScheme.error
    val OnDanger: Color @Composable get() = MaterialTheme.colorScheme.onError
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
    primary = Color(0xFF6FE3F4),
    onPrimary = Color(0xFF041C22),
    primaryContainer = Color(0xFF133340),
    onPrimaryContainer = Color(0xFFBDF5FF),
    secondary = Color(0xFF8EA3FF),
    onSecondary = Color(0xFF0F183B),
    secondaryContainer = Color(0xFF1D2442),
    onSecondaryContainer = Color(0xFFDDE2FF),
    tertiary = Color(0xFF67DEA3),
    onTertiary = Color(0xFF042616),
    background = Color(0xFF070B12),
    onBackground = Color(0xFFF4F7FB),
    surface = Color(0xFF0D131D),
    onSurface = Color(0xFFF4F7FB),
    surfaceVariant = Color(0xFF111A27),
    onSurfaceVariant = Color(0xFFC5CEDA),
    surfaceContainerLowest = Color(0xFF04070C),
    surfaceContainerLow = Color(0xFF0D131D),
    surfaceContainer = Color(0xFF111A27),
    surfaceContainerHigh = Color(0xFF151F2D),
    surfaceContainerHighest = Color(0xFF1C2839),
    outline = Color(0x38A4B8D3),
    outlineVariant = Color(0x26A4B8D3),
    error = Color(0xFFFF7389),
    onError = Color(0xFF33050F),
)

private val BasLightColorScheme = lightColorScheme(
    primary = Color(0xFF006B7D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC8F1FA),
    onPrimaryContainer = Color(0xFF002026),
    secondary = Color(0xFF4758B8),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E5FF),
    onSecondaryContainer = Color(0xFF101B54),
    tertiary = Color(0xFF157D4C),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF5F8FC),
    onBackground = Color(0xFF111824),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111824),
    surfaceVariant = Color(0xFFE9EFF7),
    onSurfaceVariant = Color(0xFF435064),
    surfaceContainerLowest = Color(0xFFE4ECF5),
    surfaceContainerLow = Color(0xFFEDF3FA),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEAF1F9),
    surfaceContainerHighest = Color(0xFFDFEAFA),
    outline = Color(0x5264748B),
    outlineVariant = Color(0x3364748B),
    error = Color(0xFFC82844),
    onError = Color(0xFFFFFFFF),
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

fun isDynamicColorSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun resolveDarkTheme(themeMode: String): Boolean {
    return when (themeMode) {
        BasAppSettings.THEME_LIGHT -> false
        BasAppSettings.THEME_DARK -> true
        else -> isSystemInDarkTheme()
    }
}

@Composable
fun BasTheme(
    themeMode: String = BasAppSettings.THEME_SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = resolveDarkTheme(themeMode)
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && isDynamicColorSupported() -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> BasDarkColorScheme
        else -> BasLightColorScheme
    }
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors

    CompositionLocalProvider(LocalBasExtraColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BasTypography,
            shapes = BasShapes,
            content = content,
        )
    }
}
