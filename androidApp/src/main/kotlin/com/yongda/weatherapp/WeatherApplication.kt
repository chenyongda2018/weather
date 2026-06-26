package com.yongda.weatherapp

import android.app.Application
import com.yongda.weatherapp.di.appModules
import com.yongda.weatherapp.domain.location.AndroidLocationProvider
import com.yongda.weatherapp.domain.location.LocationProvider
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.dsl.module

class WeatherApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@WeatherApplication)
            modules(
                appModules + module {
                    single<LocationProvider> { AndroidLocationProvider(get()) }
                },
            )
        }
    }
}
