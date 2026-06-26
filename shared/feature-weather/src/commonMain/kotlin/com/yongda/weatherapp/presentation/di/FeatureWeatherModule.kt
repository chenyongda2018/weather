package com.yongda.weatherapp.presentation.di

import com.yongda.weatherapp.presentation.WeatherViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val featureWeatherModule = module {
    viewModel { params ->
        WeatherViewModel(
            permissionsController = params.get(),
            weatherRepository = get(),
            geocodingRepository = get(),
            locationProvider = get(),
        )
    }
}
