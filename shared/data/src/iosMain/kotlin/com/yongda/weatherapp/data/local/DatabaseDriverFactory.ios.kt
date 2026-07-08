package com.yongda.weatherapp.data.local

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.yongda.weatherapp.data.local.db.WeatherDatabase

actual class DatabaseDriverFactory actual constructor() {
    actual fun createDriver(): SqlDriver =
        NativeSqliteDriver(WeatherDatabase.Schema, DATABASE_NAME)

    private companion object {
        const val DATABASE_NAME = "weather.db"
    }
}
