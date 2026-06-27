package com.yongda.weatherapp.presentation.model

import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.model.Coordinates
import com.yongda.weatherapp.domain.model.WeatherInfo

sealed interface PagerCity {
    data class MyLocation(val coordinates: Coordinates?) : PagerCity
    data class Favorite(val city: CityResult) : PagerCity
}

sealed interface CityWeatherUiState {
    data object Loading : CityWeatherUiState
    data class Success(
        val weather: WeatherInfo,
        val fromCache: Boolean,
        val timestamp: Long,
    ) : CityWeatherUiState
    data class Error(val message: String) : CityWeatherUiState
}

data class CityWeatherState(
    val city: PagerCity,
    val weatherState: CityWeatherUiState,
)

data class WeatherPagerState(
    val pages: List<CityWeatherState> = emptyList(),
    val currentPage: Int = 0,
    val locationDenied: Boolean = false,
    val showLocationBanner: Boolean = false,
)

fun PagerCity.displayName(): String = when (this) {
    is PagerCity.MyLocation -> "我的位置"
    is PagerCity.Favorite -> city.name
}

fun PagerCity.coordinates(): Coordinates? = when (this) {
    is PagerCity.MyLocation -> coordinates
    is PagerCity.Favorite -> city.coordinates
}
