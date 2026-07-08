package com.yongda.weatherapp.data.local

import app.cash.sqldelight.db.SqlDriver
import com.yongda.weatherapp.data.local.db.WeatherDatabase

expect class DatabaseDriverFactory() {
    fun createDriver(): SqlDriver
}

fun createWeatherDatabase(): WeatherDatabase =
    WeatherDatabase(DatabaseDriverFactory().createDriver())
