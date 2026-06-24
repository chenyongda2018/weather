package com.yongda.weatherapp

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.yongda.weatherapp.presentation.WeatherScreen
import com.yongda.weatherapp.presentation.theme.AppTheme

@Composable
@Preview
fun App() {
    AppTheme {
        WeatherScreen()
    }
}
