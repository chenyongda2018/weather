package com.yongda.weatherapp.domain.usecase

import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.model.hasSameIdentityAs
import com.yongda.weatherapp.domain.repository.FavoriteCityRepository

data class ToggleFavoriteCityResult(
    val city: CityResult,
    val isFavorite: Boolean,
)

/** 按城市业务身份切换收藏状态。 */
class ToggleFavoriteCityUseCase(
    private val favoriteCityRepository: FavoriteCityRepository,
) {
    suspend operator fun invoke(city: CityResult): ToggleFavoriteCityResult {
        val isFavorite = favoriteCityRepository.favoriteCities()
            .any { favorite -> favorite.hasSameIdentityAs(city) }

        if (isFavorite) {
            favoriteCityRepository.removeFavorite(city)
        } else {
            favoriteCityRepository.addFavorite(city)
        }

        return ToggleFavoriteCityResult(city = city, isFavorite = !isFavorite)
    }
}
