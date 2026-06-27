package com.yongda.weatherapp.data.repository

import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.Settings
import com.russhwolf.settings.serialization.decodeValueOrNull
import com.russhwolf.settings.serialization.encodeValue
import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.model.hasSameIdentityAs
import com.yongda.weatherapp.domain.repository.FavoriteCityRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private val _favorites = MutableStateFlow<List<CityResult>>(emptyList())
    private var initialized = false

    private fun ensureInitialized() {
        if (!initialized) {
            _favorites.value = loadFromSettings()
            initialized = true
        }
    }

    override fun observeFavorites(): Flow<List<CityResult>> {
        ensureInitialized()
        return _favorites.asStateFlow()
    }

    override suspend fun favoriteCities(): List<CityResult> {
        ensureInitialized()
        return _favorites.value
    }

    override suspend fun addFavorite(city: CityResult) {
        ensureInitialized()
        val current = _favorites.value
        if (current.any { it.hasSameIdentityAs(city) }) return
        val updated = current + city
        saveToSettings(updated)
        _favorites.value = updated
    }

    override suspend fun removeFavorite(city: CityResult) {
        ensureInitialized()
        val updated = _favorites.value.filterNot { it.hasSameIdentityAs(city) }
        saveToSettings(updated)
        _favorites.value = updated
    }

    private fun loadFromSettings(): List<CityResult> =
        runCatching {
            settings.decodeValueOrNull(FavoriteCityList.serializer(), KEY_FAVORITE_CITIES)?.cities
        }.getOrNull().orEmpty()

    private fun saveToSettings(cities: List<CityResult>) {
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
