package com.yongda.weatherapp.data.local

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.yongda.weatherapp.data.local.db.WeatherDatabase
import com.yongda.weatherapp.data.repository.FavoriteCityRepositoryImpl
import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.model.Coordinates
import com.yongda.weatherapp.domain.model.CurrentWeather
import com.yongda.weatherapp.domain.model.DailyWeather
import com.yongda.weatherapp.domain.model.WeatherCondition
import com.yongda.weatherapp.domain.model.WeatherInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class SqlDelightLocalStoreTest {

    @Test
    fun favoriteCitiesPersistAcrossRepositoryInstances() = runTest {
        val database = inMemoryDatabase()
        val beijing = city("北京")

        FavoriteCityRepositoryImpl(database).addFavorite(beijing)

        val reloaded = FavoriteCityRepositoryImpl(database).favoriteCities()
        assertEquals(listOf(beijing), reloaded)
    }

    @Test
    fun weatherCacheIsStoredPerCityCoordinates() {
        val cache = SqlDelightWeatherCache(inMemoryDatabase())
        val beijingWeather = cachedWeather(latitude = 39.9042, longitude = 116.4074, temperature = 22.0)
        val shanghaiWeather = cachedWeather(latitude = 31.2304, longitude = 121.4737, temperature = 27.0)

        cache.save(beijingWeather)
        cache.save(shanghaiWeather)

        assertEquals(beijingWeather, cache.load(latitude = 39.9042, longitude = 116.4074))
        assertEquals(shanghaiWeather, cache.load(latitude = 31.2304, longitude = 121.4737))
        assertNull(cache.load(latitude = 22.3193, longitude = 114.1694))
    }

    @Test
    fun weatherCacheDoesNotReturnNearbyCityWithNewerTimestamp() {
        val cache = SqlDelightWeatherCache(inMemoryDatabase())
        val olderCity = cachedWeather(
            latitude = 39.9042,
            longitude = 116.4074,
            temperature = 22.0,
            timestamp = 100L,
        )
        val nearbyNewerCity = cachedWeather(
            latitude = 39.9092,
            longitude = 116.4074,
            temperature = 31.0,
            timestamp = 200L,
        )

        cache.save(olderCity)
        cache.save(nearbyNewerCity)

        assertEquals(olderCity, cache.load(latitude = 39.9042, longitude = 116.4074))
    }

    @Test
    fun weatherCacheIncludesCoordinatesAtEpsilonBoundaryWhenKeyMatches() {
        val database = inMemoryDatabase()
        val cache = SqlDelightWeatherCache(database)
        database.weatherDatabaseQueries.upsertWeatherCache(
            cache_key = "100000:200000",
            latitude = 10.01,
            longitude = 20.0,
            temperature = 18.0,
            wind_speed = 2.0,
            condition_name = WeatherCondition.CLEAR.name,
            timestamp_ms = 300L,
        )

        val cached = cache.load(latitude = 10.0, longitude = 20.0)

        assertEquals(10.01, cached?.latitude)
    }

    @Test
    fun removingFavoriteUsesStoredIdentityWhenEquivalentCityFallsInDifferentCoordinateBucket() = runTest {
        val database = inMemoryDatabase()
        val repository = FavoriteCityRepositoryImpl(database)
        val stored = city(
            name = "Quito",
            country = "Ecuador",
            admin1 = "Pichincha",
            latitude = -10.0001,
            longitude = -20.0001,
        )
        val equivalent = city(
            name = "Quito",
            country = "Ecuador",
            admin1 = "Pichincha",
            latitude = -10.01,
            longitude = -20.01,
        )

        repository.addFavorite(stored)
        repository.removeFavorite(equivalent)

        assertEquals(emptyList(), FavoriteCityRepositoryImpl(database).favoriteCities())
    }

    @Test
    fun searchHistoryKeepsMostRecentQueryFirstAndDeduplicates() {
        val history = SqlDelightSearchHistoryStore(inMemoryDatabase())

        history.record(" 北京 ")
        history.record("上海")
        history.record("北京")

        assertEquals(listOf("北京", "上海"), history.recentQueries(limit = 10))
    }

    private fun inMemoryDatabase(): WeatherDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        WeatherDatabase.Schema.create(driver)
        return WeatherDatabase(driver)
    }

    private fun city(
        name: String,
        country: String? = "中国",
        admin1: String? = "北京市",
        latitude: Double = 39.9042,
        longitude: Double = 116.4074,
    ): CityResult =
        CityResult(
            name = name,
            country = country,
            admin1 = admin1,
            coordinates = Coordinates(latitude, longitude),
        )

    private fun cachedWeather(
        latitude: Double,
        longitude: Double,
        temperature: Double,
        timestamp: Long = 1_783_481_600_000,
    ): CachedWeather =
        CachedWeather(
            latitude = latitude,
            longitude = longitude,
            weather = WeatherInfo(
                current = CurrentWeather(
                    temperature = temperature,
                    windSpeed = 4.5,
                    condition = WeatherCondition.CLEAR,
                ),
                dailyForecast = listOf(
                    DailyWeather(
                        date = "2026-07-08",
                        temperatureMax = temperature + 4,
                        temperatureMin = temperature - 3,
                        condition = WeatherCondition.CLEAR,
                    ),
                ),
            ),
            timestamp = timestamp,
        )
}
