package com.yongda.weatherapp.data.repository

import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.Settings
import com.russhwolf.settings.serialization.decodeValueOrNull
import com.russhwolf.settings.serialization.encodeValue
import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.model.hasSameIdentityAs
import com.yongda.weatherapp.domain.repository.FavoriteCityRepository
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@Serializable
private data class FavoriteCityList(
    val cities: List<CityResult>,
)

@OptIn(ExperimentalSettingsApi::class, ExperimentalSerializationApi::class)
class FavoriteCityRepositoryImpl(
    settingsFactory: () -> Settings = { Settings() },
) : FavoriteCityRepository {

    private val settings: Settings by lazy(settingsFactory)

    override suspend fun favoriteCities(): List<CityResult> =
        loadFavorites()

    override suspend fun addFavorite(city: CityResult) {
        val current = loadFavorites()
        if (current.any { it.hasSameIdentityAs(city) }) return
        saveFavorites(current + city)
    }

    override suspend fun removeFavorite(city: CityResult) {
        saveFavorites(loadFavorites().filterNot { it.hasSameIdentityAs(city) })
    }

    private fun loadFavorites(): List<CityResult> =
        runCatching { settings.decodeValueOrNull(FavoriteCityList.serializer(), KEY_FAVORITE_CITIES)?.cities }
            .getOrNull()
            .orEmpty()

    private fun saveFavorites(cities: List<CityResult>) {
        settings.encodeValue(
            serializer = FavoriteCityList.serializer(),
            key = KEY_FAVORITE_CITIES,
            value = FavoriteCityList(cities),
        )
    }

    private companion object {
        const val KEY_FAVORITE_CITIES = "favorite_cities"
    }
}
