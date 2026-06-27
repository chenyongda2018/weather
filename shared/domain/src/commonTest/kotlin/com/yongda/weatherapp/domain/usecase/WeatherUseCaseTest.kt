package com.yongda.weatherapp.domain.usecase

import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.model.Coordinates
import com.yongda.weatherapp.domain.model.CurrentWeather
import com.yongda.weatherapp.domain.model.DailyWeather
import com.yongda.weatherapp.domain.model.WeatherCondition
import com.yongda.weatherapp.domain.model.WeatherInfo
import com.yongda.weatherapp.domain.model.WeatherResult
import com.yongda.weatherapp.domain.model.hasSameIdentityAs
import com.yongda.weatherapp.domain.repository.FavoriteCityRepository
import com.yongda.weatherapp.domain.repository.GeocodingRepository
import com.yongda.weatherapp.domain.repository.WeatherRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class WeatherUseCaseTest {

    @Test
    fun getWeatherUsesCoordinatesAndPreservesRepositoryEmissions() = runTest {
        val cached = WeatherResult(weather = sampleWeather(20.0), timestamp = 100L, fromCache = true)
        val fresh = WeatherResult(weather = sampleWeather(22.0), timestamp = 200L, fromCache = false)
        val repository = FakeWeatherRepository(flowOf(cached, fresh))
        val useCase = GetWeatherUseCase(repository)

        val results = useCase(Coordinates(latitude = 39.9042, longitude = 116.4074)).toList()

        assertEquals(Coordinates(latitude = 39.9042, longitude = 116.4074), repository.lastCoordinates)
        assertEquals(listOf(cached, fresh), results)
    }

    @Test
    fun searchCityTrimsQueryBeforeDelegating() = runTest {
        val beijing = city("北京", latitude = 39.9042, longitude = 116.4074)
        val repository = FakeGeocodingRepository(results = listOf(beijing))
        val useCase = SearchCityUseCase(repository)

        val results = useCase("  北京  ")

        assertEquals("北京", repository.lastQuery)
        assertEquals(listOf(beijing), results)
    }

    @Test
    fun searchCityDoesNotHitRepositoryForBlankQuery() = runTest {
        val repository = FakeGeocodingRepository(results = listOf(city("北京")))
        val useCase = SearchCityUseCase(repository)

        val results = useCase("   ")

        assertEquals(emptyList(), results)
        assertNull(repository.lastQuery)
    }

    @Test
    fun toggleFavoriteAddsCityWhenItIsNotFavorite() = runTest {
        val beijing = city("北京")
        val repository = InMemoryFavoriteCityRepository()
        val useCase = ToggleFavoriteCityUseCase(repository)

        val result = useCase(beijing)

        assertTrue(result.isFavorite)
        assertEquals(beijing, result.city)
        assertEquals(listOf(beijing), repository.favoriteCities())
    }

    @Test
    fun toggleFavoriteRemovesCityWhenSameBusinessCityIsAlreadyFavorite() = runTest {
        val original = city("北京", latitude = 39.9042, longitude = 116.4074)
        val sameCity = city("北京", latitude = 39.90421, longitude = 116.40739)
        val repository = InMemoryFavoriteCityRepository(initialFavorites = listOf(original))
        val useCase = ToggleFavoriteCityUseCase(repository)

        val result = useCase(sameCity)

        assertFalse(result.isFavorite)
        assertEquals(sameCity, result.city)
        assertEquals(emptyList(), repository.favoriteCities())
    }

    private class FakeWeatherRepository(
        private val results: Flow<WeatherResult>,
    ) : WeatherRepository {
        var lastCoordinates: Coordinates? = null

        override fun getWeather(lat: Double, lon: Double): Flow<WeatherResult> {
            lastCoordinates = Coordinates(lat, lon)
            return results
        }
    }

    private class FakeGeocodingRepository(
        private val results: List<CityResult>,
    ) : GeocodingRepository {
        var lastQuery: String? = null

        override suspend fun searchCity(query: String): List<CityResult> {
            lastQuery = query
            return results
        }
    }

    private class InMemoryFavoriteCityRepository(
        initialFavorites: List<CityResult> = emptyList(),
    ) : FavoriteCityRepository {
        private val _favorites = kotlinx.coroutines.flow.MutableStateFlow(initialFavorites.toList())

        override fun observeFavorites(): kotlinx.coroutines.flow.Flow<List<CityResult>> =
            _favorites.asStateFlow()

        override suspend fun favoriteCities(): List<CityResult> = _favorites.value

        override suspend fun addFavorite(city: CityResult) {
            _favorites.value = _favorites.value + city
        }

        override suspend fun removeFavorite(city: CityResult) {
            _favorites.value = _favorites.value.filterNot { it.hasSameIdentityAs(city) }
        }
    }
}

private fun sampleWeather(temperature: Double): WeatherInfo =
    WeatherInfo(
        current = CurrentWeather(
            temperature = temperature,
            windSpeed = 3.0,
            condition = WeatherCondition.CLEAR,
        ),
        dailyForecast = listOf(
            DailyWeather(
                date = "2026-06-26",
                temperatureMax = temperature + 3,
                temperatureMin = temperature - 3,
                condition = WeatherCondition.CLEAR,
            ),
        ),
    )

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
