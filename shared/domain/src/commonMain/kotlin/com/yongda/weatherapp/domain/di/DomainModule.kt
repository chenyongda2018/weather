package com.yongda.weatherapp.domain.di

import com.yongda.weatherapp.domain.location.LocationProvider
import com.yongda.weatherapp.domain.location.createLocationProvider
import com.yongda.weatherapp.domain.usecase.GetWeatherUseCase
import com.yongda.weatherapp.domain.usecase.SearchCityUseCase
import com.yongda.weatherapp.domain.usecase.ToggleFavoriteCityUseCase
import org.koin.dsl.module

val domainModule = module {
    single<LocationProvider> { createLocationProvider() }
    single { GetWeatherUseCase(get()) }
    single { SearchCityUseCase(get()) }
    single { ToggleFavoriteCityUseCase(get()) }
}
