package com.yongda.weatherapp.presentation.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val SkyBlue = Color(0xFF2563EB)
private val SkyBlueDark = Color(0xFF93C5FD)
private val Amber = Color(0xFFF59E0B)
private val ErrorRed = Color(0xFFEF4444)
private val ErrorRedDark = Color(0xFFF87171)

val LightColors = lightColorScheme(
    primary = SkyBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Amber,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFF3D6),
    onSecondaryContainer = Color(0xFF7C4A03),
    tertiary = Color(0xFF0EA5E9),
    onTertiary = Color.White,
    background = Color(0xFFF0F4FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE8EEF5),
    onSurfaceVariant = Color(0xFF64748B),
    surfaceContainer = Color(0xFFF8FAFC),
    surfaceContainerHigh = Color(0xFFF1F5F9),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = ErrorRed,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B),
)

val DarkColors = darkColorScheme(
    primary = SkyBlueDark,
    onPrimary = Color(0xFF0B1B3A),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Amber,
    onSecondary = Color(0xFF3D2600),
    secondaryContainer = Color(0xFF5C3D0A),
    onSecondaryContainer = Color(0xFFFFF3D6),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF042F49),
    background = Color(0xFF0B1017),
    onBackground = Color(0xFFE8EEF5),
    surface = Color(0xFF141B24),
    onSurface = Color(0xFFE8EEF5),
    surfaceVariant = Color(0xFF1F2937),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainer = Color(0xFF18202B),
    surfaceContainerHigh = Color(0xFF1E2733),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF243041),
    error = ErrorRedDark,
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5C1515),
    onErrorContainer = Color(0xFFFECACA),
)
