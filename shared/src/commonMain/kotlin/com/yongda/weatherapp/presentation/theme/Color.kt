package com.yongda.weatherapp.presentation.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// 调色板（仅在主题内引用，组件里一律取 MaterialTheme.colorScheme）
private val SkyBlue = Color(0xFF2E6FF2)
private val SkyBlueDark = Color(0xFF9EC1FF)
private val Amber = Color(0xFFF2A33C)

val LightColors = lightColorScheme(
    primary = SkyBlue,
    secondary = Amber,
    background = Color(0xFFF6F8FC),
    surface = Color(0xFFFFFFFF),
)

val DarkColors = darkColorScheme(
    primary = SkyBlueDark,
    secondary = Amber,
    background = Color(0xFF101418),
    surface = Color(0xFF1A1F24),
)
