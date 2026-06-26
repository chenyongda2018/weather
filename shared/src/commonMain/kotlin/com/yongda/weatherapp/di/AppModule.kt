package com.yongda.weatherapp.di

import com.yongda.weatherapp.data.di.dataModule
import com.yongda.weatherapp.domain.di.domainModule
import com.yongda.weatherapp.presentation.di.featureWeatherModule
import org.koin.core.module.Module

val appModules: List<Module> = listOf(
    domainModule,
    dataModule,
    featureWeatherModule,
)
