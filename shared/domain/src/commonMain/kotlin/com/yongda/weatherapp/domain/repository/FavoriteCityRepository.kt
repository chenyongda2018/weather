package com.yongda.weatherapp.domain.repository

import com.yongda.weatherapp.domain.model.CityResult
import kotlinx.coroutines.flow.Flow

/** 收藏城市仓库契约。 */
interface FavoriteCityRepository {
    fun observeFavorites(): Flow<List<CityResult>>
    suspend fun favoriteCities(): List<CityResult>
    suspend fun addFavorite(city: CityResult)
    suspend fun removeFavorite(city: CityResult)
}
