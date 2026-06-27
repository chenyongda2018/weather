package com.yongda.weatherapp.presentation.di

import com.yongda.weatherapp.domain.model.Coordinates
import com.yongda.weatherapp.presentation.CityListViewModel
import com.yongda.weatherapp.presentation.WeatherPagerViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val featureWeatherModule = module {
    viewModel { params ->
        WeatherPagerViewModel(
            permissionsController = params.get(),
            getWeather = get(),
            favoriteCityRepository = get(),
            locationProvider = get(),
        )
    }
    viewModel { params ->
        CityListViewModel(
            getWeather = get(),
            searchCity = get(),
            favoriteCityRepository = get(),
            myLocationCoordinates = params.getOrNull(),
        )
    }
}
