package com.yongda.weatherapp.domain.di

import com.yongda.weatherapp.domain.location.LocationProvider
import com.yongda.weatherapp.domain.location.createLocationProvider
import org.koin.dsl.module

val domainModule = module {
    single<LocationProvider> { createLocationProvider() }
}
