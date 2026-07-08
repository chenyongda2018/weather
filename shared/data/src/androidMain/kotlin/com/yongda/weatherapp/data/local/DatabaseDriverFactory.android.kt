package com.yongda.weatherapp.data.local

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.yongda.weatherapp.data.local.db.WeatherDatabase
import org.koin.core.context.GlobalContext

actual class DatabaseDriverFactory actual constructor() {
    actual fun createDriver(): SqlDriver {
        val context: Context = GlobalContext.get().get()
        return AndroidSqliteDriver(WeatherDatabase.Schema, context, DATABASE_NAME)
    }

    private companion object {
        const val DATABASE_NAME = "weather.db"
    }
}
