package com.yongda.weatherapp

import androidx.compose.runtime.Composable
import com.yongda.weatherapp.presentation.WeatherScreen
import com.yongda.weatherapp.presentation.theme.AppTheme

@Composable
fun App() {
    AppTheme {
        WeatherScreen(viewModelFactory = { permissionsController ->
            AppDependencies.createWeatherViewModel(permissionsController)
        })
    }
}
