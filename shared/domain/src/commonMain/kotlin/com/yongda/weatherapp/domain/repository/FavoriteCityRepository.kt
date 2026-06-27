package com.yongda.weatherapp.domain.repository

import com.yongda.weatherapp.domain.model.CityResult

/** 收藏城市仓库契约。 */
interface FavoriteCityRepository {
    suspend fun favoriteCities(): List<CityResult>
    suspend fun addFavorite(city: CityResult)
    suspend fun removeFavorite(city: CityResult)
}
