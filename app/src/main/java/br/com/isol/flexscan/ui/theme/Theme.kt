package br.com.isol.flexscan.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class AppThemeMode(val label: String) {
    DARK("Escuro (Noturno)"),
    LIGHT("Claro (Diurno)")
}

private fun buildFlexScanColorScheme(colors: FlexScanColors, isDark: Boolean) = if (isDark) {
    darkColorScheme(
        primary = colors.emeraldPrimary,
        onPrimary = colors.background,
        secondary = colors.cyanAccent,
        onSecondary = colors.background,
        tertiary = colors.amberAlert,
        background = colors.background,
        onBackground = colors.textPrimary,
        surface = colors.surface,
        onSurface = colors.textPrimary,
        surfaceVariant = colors.surfaceElevated,
        onSurfaceVariant = colors.textSecondary,
        outline = colors.border,
        error = colors.redDanger,
        onError = colors.textPrimary
    )
} else {
    lightColorScheme(
        primary = colors.emeraldPrimary,
        onPrimary = ColorTokens.White,
        secondary = colors.cyanAccent,
        onSecondary = ColorTokens.White,
        tertiary = colors.amberAlert,
        background = colors.background,
        onBackground = colors.textPrimary,
        surface = colors.surface,
        onSurface = colors.textPrimary,
        surfaceVariant = colors.surfaceElevated,
        onSurfaceVariant = colors.textSecondary,
        outline = colors.border,
        error = colors.redDanger,
        onError = ColorTokens.White
    )
}

private object ColorTokens {
    val White = androidx.compose.ui.graphics.Color(0xFFFFFFFF)
}

private fun buildFlexScanTypography(colors: FlexScanColors) = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        color = colors.textPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        color = colors.textPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        color = colors.textPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        color = colors.textSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        color = colors.textPrimary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        color = colors.textSecondary
    )
)

@Composable
fun FlexScanTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = themeMode == AppThemeMode.DARK
    val palette = if (isDark) DarkFlexScanColors else LightFlexScanColors
    activeFlexScanColors = palette

    MaterialTheme(
        colorScheme = buildFlexScanColorScheme(palette, isDark),
        typography = buildFlexScanTypography(palette),
        content = content
    )
}
