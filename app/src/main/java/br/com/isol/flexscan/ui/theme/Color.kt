package br.com.isol.flexscan.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class FlexScanColors(
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val primary: Color,
    val onPrimary: Color,
    val info: Color,
    val warning: Color,
    val critical: Color,
    val success: Color,
    val focus: Color,
    val disabledContainer: Color,
    val disabledContent: Color
)

val DarkFlexScanColors = FlexScanColors(
    background = Color(0xFF0B111A),
    surface = Color(0xFF131C2A),
    surfaceRaised = Color(0xFF1B273A),
    border = Color(0xFF2B3C54),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    primary = Color(0xFF10B981),
    onPrimary = Color(0xFF0B111A),
    info = Color(0xFF7DD3FC),
    warning = Color(0xFFFBBF24),
    critical = Color(0xFFFCA5A5),
    success = Color(0xFF10B981),
    focus = Color(0xFF7DD3FC),
    disabledContainer = Color(0xFF1B273A),
    disabledContent = Color(0xFF94A3B8)
)

val LightFlexScanColors = FlexScanColors(
    background = Color(0xFFF1F5F9),
    surface = Color(0xFFFFFFFF),
    surfaceRaised = Color(0xFFE2E8F0),
    border = Color(0xFFCBD5E1),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    primary = Color(0xFF047857),
    onPrimary = Color(0xFFFFFFFF),
    info = Color(0xFF075985),
    warning = Color(0xFF92400E),
    critical = Color(0xFFB91C1C),
    success = Color(0xFF047857),
    focus = Color(0xFF075985),
    disabledContainer = Color(0xFFE2E8F0),
    disabledContent = Color(0xFF475569)
)

val LocalFlexScanColors = compositionLocalOf { DarkFlexScanColors }

val AutoBackground: Color
    @Composable @ReadOnlyComposable get() = LocalFlexScanColors.current.background
val AutoSurface: Color
    @Composable @ReadOnlyComposable get() = LocalFlexScanColors.current.surface
val AutoSurfaceElevated: Color
    @Composable @ReadOnlyComposable get() = LocalFlexScanColors.current.surfaceRaised
val AutoBorder: Color
    @Composable @ReadOnlyComposable get() = LocalFlexScanColors.current.border

val EmeraldPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalFlexScanColors.current.primary
val CyanAccent: Color
    @Composable @ReadOnlyComposable get() = LocalFlexScanColors.current.info
val AmberAlert: Color
    @Composable @ReadOnlyComposable get() = LocalFlexScanColors.current.warning
val RedDanger: Color
    @Composable @ReadOnlyComposable get() = LocalFlexScanColors.current.critical

val TextPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalFlexScanColors.current.textPrimary
val TextSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalFlexScanColors.current.textSecondary
val TextMuted: Color
    @Composable @ReadOnlyComposable get() = LocalFlexScanColors.current.textSecondary
