package com.yongda.weatherapp.data.local

import com.yongda.weatherapp.data.local.db.WeatherDatabase
import com.yongda.weatherapp.domain.model.CurrentWeather
import com.yongda.weatherapp.domain.model.DailyWeather
import com.yongda.weatherapp.domain.model.WeatherCondition
import com.yongda.weatherapp.domain.model.WeatherInfo

/**
 * 缓存中的天气快照：包含其所属坐标与写入时刻，便于命中校验与「离线数据」标注。
 */
data class CachedWeather(
    val latitude: Double,
    val longitude: Double,
    val weather: WeatherInfo,
    val timestamp: Long,
)

/** 按城市坐标维度保存的天气缓存。 */
interface WeatherCache {
    fun load(latitude: Double, longitude: Double): CachedWeather?
    fun save(value: CachedWeather)
}

class SqlDelightWeatherCache(
    database: WeatherDatabase,
) : WeatherCache {

    private val queries = database.weatherDatabaseQueries

    override fun load(latitude: Double, longitude: Double): CachedWeather? {
        val row = queries.selectWeatherCacheForCoordinates(
            cache_key = cacheKey(latitude, longitude),
            min_latitude = latitude - COORD_EPSILON,
            max_latitude = latitude + COORD_EPSILON,
            min_longitude = longitude - COORD_EPSILON,
            max_longitude = longitude + COORD_EPSILON,
        ).executeAsOneOrNull() ?: return null

        val daily = queries.selectDailyForecast(row.cache_key)
            .executeAsList()
            .map {
                DailyWeather(
                    date = it.date,
                    temperatureMax = it.temperature_max,
                    temperatureMin = it.temperature_min,
                    condition = it.condition_name.toWeatherCondition(),
                )
            }

        return CachedWeather(
            latitude = row.latitude,
            longitude = row.longitude,
            weather = WeatherInfo(
                current = CurrentWeather(
                    temperature = row.temperature,
                    windSpeed = row.wind_speed,
                    condition = row.condition_name.toWeatherCondition(),
                ),
                dailyForecast = daily,
            ),
            timestamp = row.timestamp_ms,
        )
    }

    override fun save(value: CachedWeather) {
        val cacheKey = value.cacheKey()
        queries.transaction {
            queries.upsertWeatherCache(
                cache_key = cacheKey,
                latitude = value.latitude,
                longitude = value.longitude,
                temperature = value.weather.current.temperature,
                wind_speed = value.weather.current.windSpeed,
                condition_name = value.weather.current.condition.name,
                timestamp_ms = value.timestamp,
            )
            queries.deleteDailyForecast(cacheKey)
            value.weather.dailyForecast.forEachIndexed { index, forecast ->
                queries.insertDailyForecast(
                    cache_key = cacheKey,
                    position = index.toLong(),
                    date = forecast.date,
                    temperature_max = forecast.temperatureMax,
                    temperature_min = forecast.temperatureMin,
                    condition_name = forecast.condition.name,
                )
            }
        }
    }

    private fun CachedWeather.cacheKey(): String =
        cacheKey(latitude, longitude)

    private fun cacheKey(latitude: Double, longitude: Double): String =
        "${latitude.roundedCoordinate()}:${longitude.roundedCoordinate()}"

    private fun Double.roundedCoordinate(): String =
        ((this * COORD_KEY_SCALE).toLong()).toString()

    private fun String.toWeatherCondition(): WeatherCondition =
        runCatching { WeatherCondition.valueOf(this) }.getOrDefault(WeatherCondition.UNKNOWN)

    private companion object {
        const val COORD_EPSILON = 0.01
        const val COORD_KEY_SCALE = 10_000
    }
}

/** 无缓存实现：用于测试或不需要持久化的场景。 */
class NoOpWeatherCache : WeatherCache {
    override fun load(latitude: Double, longitude: Double): CachedWeather? = null
    override fun save(value: CachedWeather) = Unit
}
