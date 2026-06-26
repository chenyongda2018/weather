package com.yongda.weatherapp

import com.yongda.weatherapp.di.appModules
import org.koin.core.context.startKoin

fun startKoinApp() {
    startKoin {
        modules(appModules)
    }
}
