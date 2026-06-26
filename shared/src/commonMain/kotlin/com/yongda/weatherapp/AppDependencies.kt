package com.yongda.weatherapp

import com.yongda.weatherapp.data.repository.GeocodingRepositoryImpl
import com.yongda.weatherapp.data.repository.WeatherRepositoryImpl
import com.yongda.weatherapp.domain.location.LocationProvider
import com.yongda.weatherapp.domain.location.createLocationProvider
import com.yongda.weatherapp.domain.repository.GeocodingRepository
import com.yongda.weatherapp.domain.repository.WeatherRepository
import com.yongda.weatherapp.presentation.WeatherViewModel
import dev.icerock.moko.permissions.PermissionsController

object AppDependencies {
    val weatherRepository: WeatherRepository by lazy { WeatherRepositoryImpl() }
    val geocodingRepository: GeocodingRepository by lazy { GeocodingRepositoryImpl() }
    val locationProvider: LocationProvider by lazy { createLocationProvider() }

    fun createWeatherViewModel(
        permissionsController: PermissionsController,
    ): WeatherViewModel = WeatherViewModel(
        permissionsController = permissionsController,
        weatherRepository = weatherRepository,
        geocodingRepository = geocodingRepository,
        locationProvider = locationProvider,
    )
}
