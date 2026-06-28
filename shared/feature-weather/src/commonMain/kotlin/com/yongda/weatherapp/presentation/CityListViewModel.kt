package com.yongda.weatherapp.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yongda.weatherapp.domain.GeocodingException
import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.model.Coordinates
import com.yongda.weatherapp.domain.model.WeatherCondition
import com.yongda.weatherapp.domain.model.WeatherInfo
import com.yongda.weatherapp.domain.model.WeatherResult
import com.yongda.weatherapp.domain.repository.FavoriteCityRepository
import com.yongda.weatherapp.domain.usecase.GetWeatherUseCase
import com.yongda.weatherapp.domain.usecase.SearchCityUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CityListEntry(
    val city: CityResult,
    val isMyLocation: Boolean,
    val weather: CityListWeatherState,
)

sealed interface CityListWeatherState {
    data object Loading : CityListWeatherState
    data class Loaded(
        val temperature: Double,
        val temperatureMax: Double,
        val temperatureMin: Double,
        val description: String,
        val condition: WeatherCondition,
    ) : CityListWeatherState
    data object Failed : CityListWeatherState
}

data class PreviewState(
    val city: CityResult,
    val weather: PreviewWeatherState,
)

sealed interface PreviewWeatherState {
    data object Loading : PreviewWeatherState
    data class Success(
        val weather: WeatherInfo,
        val fromCache: Boolean,
        val timestamp: Long,
    ) : PreviewWeatherState
    data class Error(val message: String) : PreviewWeatherState
}

class CityListViewModel(
    private val getWeather: GetWeatherUseCase,
    private val searchCity: SearchCityUseCase,
    private val favoriteCityRepository: FavoriteCityRepository,
    private val myLocationCoordinates: Coordinates?,
) : ViewModel() {

    private val _entries = MutableStateFlow<List<CityListEntry>>(emptyList())
    val entries: StateFlow<List<CityListEntry>> = _entries.asStateFlow()

    private val _searchResults = MutableStateFlow<List<CityResult>>(emptyList())
    val searchResults: StateFlow<List<CityResult>> = _searchResults.asStateFlow()

    private val _previewState = MutableStateFlow<PreviewState?>(null)
    val previewState: StateFlow<PreviewState?> = _previewState.asStateFlow()

    private var searchJob: Job? = null

    init {
        loadCityList()
    }

    private fun loadCityList() {
        viewModelScope.launch {
            val favorites = favoriteCityRepository.favoriteCities()
            val myLocationEntry = CityListEntry(
                city = CityResult(
                    name = "我的位置",
                    country = null,
                    admin1 = null,
                    coordinates = myLocationCoordinates ?: Coordinates(39.9042, 116.4074),
                ),
                isMyLocation = true,
                weather = CityListWeatherState.Loading,
            )
            val favoriteEntries = favorites.map { city ->
                CityListEntry(
                    city = city,
                    isMyLocation = false,
                    weather = CityListWeatherState.Loading,
                )
            }
            _entries.value = listOf(myLocationEntry) + favoriteEntries
            loadAllWeather()
        }
    }

    private fun loadAllWeather() {
        viewModelScope.launch {
            coroutineScope {
                _entries.value.mapIndexed { index, entry ->
                    async {
                        val coords = entry.city.coordinates
                        try {
                            val result = getWeather(coords).first { !it.fromCache || true }
                            val loaded = CityListWeatherState.Loaded(
                                temperature = result.weather.current.temperature,
                                temperatureMax = result.weather.dailyForecast.firstOrNull()?.temperatureMax
                                    ?: result.weather.current.temperature,
                                temperatureMin = result.weather.dailyForecast.firstOrNull()?.temperatureMin
                                    ?: result.weather.current.temperature,
                                description = result.weather.current.condition.description,
                                condition = result.weather.current.condition,
                            )
                            index to loaded
                        } catch (_: Exception) {
                            index to CityListWeatherState.Failed
                        }
                    }
                }.awaitAll().forEach { (index, weatherState) ->
                    _entries.update { current ->
                        current.toMutableList().also {
                            if (index < it.size) {
                                it[index] = it[index].copy(weather = weatherState)
                            }
                        }
                    }
                }
            }
        }
    }

    fun search(query: String) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            delay(300)
            try {
                _searchResults.value = searchCity(query)
            } catch (_: GeocodingException) {
                _searchResults.value = emptyList()
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _searchResults.value = emptyList()
    }

    fun previewCity(city: CityResult) {
        _previewState.value = PreviewState(city = city, weather = PreviewWeatherState.Loading)
        viewModelScope.launch {
            getWeather(city.coordinates)
                .catch { e ->
                    _previewState.update { current ->
                        current?.copy(
                            weather = PreviewWeatherState.Error(e.message ?: "未知错误"),
                        )
                    }
                }
                .collect { result ->
                    _previewState.update { current ->
                        current?.copy(
                            weather = PreviewWeatherState.Success(
                                weather = result.weather,
                                fromCache = result.fromCache,
                                timestamp = result.timestamp,
                            ),
                        )
                    }
                }
        }
    }

    fun dismissPreview() {
        _previewState.value = null
    }

    fun addFavorite(city: CityResult) {
        viewModelScope.launch {
            favoriteCityRepository.addFavorite(city)
            _previewState.value = null
            _searchResults.value = emptyList()
            loadCityList()
        }
    }
}
