package com.yongda.weatherapp.data.repository

import com.yongda.weatherapp.data.local.db.WeatherDatabase
import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.model.Coordinates
import com.yongda.weatherapp.domain.model.hasSameIdentityAs
import com.yongda.weatherapp.domain.repository.FavoriteCityRepository
import com.yongda.weatherapp.platform.nowMillis
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FavoriteCityRepositoryImpl(
    database: WeatherDatabase,
) : FavoriteCityRepository {

    private val queries = database.weatherDatabaseQueries
    private val _favorites = MutableStateFlow<List<CityResult>>(emptyList())
    private var favoriteEntries: List<FavoriteEntry> = emptyList()
    private var initialized = false

    private fun ensureInitialized() {
        if (!initialized) {
            favoriteEntries = loadFromDatabase()
            _favorites.value = favoriteEntries.map { it.city }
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
        val current = favoriteEntries
        if (current.any { it.city.hasSameIdentityAs(city) }) return

        val sortOrder = current.maxOfOrNull { it.sortOrder }?.plus(1L) ?: 0L
        queries.upsertFavorite(
            id = city.identityKey(),
            name = city.name,
            country = city.country,
            admin1 = city.admin1,
            latitude = city.coordinates.latitude,
            longitude = city.coordinates.longitude,
            sort_order = sortOrder,
            created_at_ms = nowMillis(),
        )
        favoriteEntries = current + FavoriteEntry(city, sortOrder)
        _favorites.value = favoriteEntries.map { it.city }
    }

    override suspend fun removeFavorite(city: CityResult) {
        ensureInitialized()
        val stored = favoriteEntries.firstOrNull { it.city.hasSameIdentityAs(city) } ?: return
        queries.deleteFavorite(stored.city.identityKey())
        favoriteEntries = favoriteEntries.filterNot { it.city.hasSameIdentityAs(city) }
        _favorites.value = favoriteEntries.map { it.city }
    }

    private fun loadFromDatabase(): List<FavoriteEntry> =
        queries.selectFavorites()
            .executeAsList()
            .map {
                FavoriteEntry(
                    city = CityResult(
                        name = it.name,
                        country = it.country,
                        admin1 = it.admin1,
                        coordinates = Coordinates(it.latitude, it.longitude),
                    ),
                    sortOrder = it.sort_order,
                )
            }

    private fun CityResult.identityKey(): String =
        listOf(
            name.normalizedIdentityPart(),
            country.normalizedIdentityPart(),
            admin1.normalizedIdentityPart(),
            coordinates.latitude.roundedCoordinate(),
            coordinates.longitude.roundedCoordinate(),
        ).joinToString("|")

    private fun String?.normalizedIdentityPart(): String = this.orEmpty().trim().lowercase()

    private fun Double.roundedCoordinate(): String =
        (this * COORD_KEY_SCALE).roundToLong().toString()

    private data class FavoriteEntry(
        val city: CityResult,
        val sortOrder: Long,
    )

    private companion object {
        const val COORD_KEY_SCALE = 100
    }
}
