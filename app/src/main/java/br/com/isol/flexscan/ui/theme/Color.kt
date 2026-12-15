package br.com.isol.flexscan.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

@Immutable
data class FlexScanColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val emeraldPrimary: Color,
    val emeraldDim: Color,
    val cyanAccent: Color,
    val amberAlert: Color,
    val redDanger: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
)

val DarkFlexScanColors = FlexScanColors(
    background = Color(0xFF0B111A),
    surface = Color(0xFF131C2A),
    surfaceElevated = Color(0xFF1B273A),
    border = Color(0xFF233248),
    emeraldPrimary = Color(0xFF10B981),
    emeraldDim = Color(0xFF065F46),
    cyanAccent = Color(0xFF38BDF8),
    amberAlert = Color(0xFFF59E0B),
    redDanger = Color(0xFFEF4444),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    textMuted = Color(0xFF64748B)
)

val LightFlexScanColors = FlexScanColors(
    background = Color(0xFFF1F5F9),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFE2E8F0),
    border = Color(0xFFCBD5E1),
    emeraldPrimary = Color(0xFF059669),
    emeraldDim = Color(0xFFD1FAE5),
    cyanAccent = Color(0xFF0284C7),
    amberAlert = Color(0xFFD97706),
    redDanger = Color(0xFFDC2626),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B)
)

var activeFlexScanColors by mutableStateOf(DarkFlexScanColors)

val AutoBackground: Color get() = activeFlexScanColors.background
val AutoSurface: Color get() = activeFlexScanColors.surface
val AutoSurfaceElevated: Color get() = activeFlexScanColors.surfaceElevated
val AutoBorder: Color get() = activeFlexScanColors.border

val EmeraldPrimary: Color get() = activeFlexScanColors.emeraldPrimary
val EmeraldDim: Color get() = activeFlexScanColors.emeraldDim
val CyanAccent: Color get() = activeFlexScanColors.cyanAccent
val AmberAlert: Color get() = activeFlexScanColors.amberAlert
val RedDanger: Color get() = activeFlexScanColors.redDanger

val TextPrimary: Color get() = activeFlexScanColors.textPrimary
val TextSecondary: Color get() = activeFlexScanColors.textSecondary
val TextMuted: Color get() = activeFlexScanColors.textMuted
