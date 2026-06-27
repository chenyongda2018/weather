package com.yongda.weatherapp

import androidx.compose.runtime.Composable
import com.yongda.weatherapp.presentation.navigation.AppNavHost
import com.yongda.weatherapp.presentation.theme.AppTheme

@Composable
fun App() {
    AppTheme {
        AppNavHost()
    }
}
