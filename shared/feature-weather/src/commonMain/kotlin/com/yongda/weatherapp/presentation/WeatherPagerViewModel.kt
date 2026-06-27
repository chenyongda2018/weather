package com.yongda.weatherapp.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yongda.weatherapp.domain.location.LocationException
import com.yongda.weatherapp.domain.location.LocationProvider
import com.yongda.weatherapp.domain.model.Coordinates
import com.yongda.weatherapp.domain.repository.FavoriteCityRepository
import com.yongda.weatherapp.domain.usecase.GetWeatherUseCase
import com.yongda.weatherapp.presentation.model.CityWeatherState
import com.yongda.weatherapp.presentation.model.CityWeatherUiState
import com.yongda.weatherapp.presentation.model.PagerCity
import com.yongda.weatherapp.presentation.model.WeatherPagerState
import com.yongda.weatherapp.presentation.model.coordinates
import dev.icerock.moko.permissions.DeniedAlwaysException
import dev.icerock.moko.permissions.DeniedException
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.RequestCanceledException
import dev.icerock.moko.permissions.location.LOCATION
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val BEIJING_LAT = 39.9042
private const val BEIJING_LON = 116.4074

class WeatherPagerViewModel(
    private val permissionsController: PermissionsController,
    private val getWeather: GetWeatherUseCase,
    private val favoriteCityRepository: FavoriteCityRepository,
    private val locationProvider: LocationProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(WeatherPagerState())
    val state: StateFlow<WeatherPagerState> = _state.asStateFlow()

    private val weatherJobs = mutableMapOf<Int, Job>()

    init {
        observeFavorites()
        requestLocationAndLoad()
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            favoriteCityRepository.observeFavorites().collect { favorites ->
                _state.update { current ->
                    val myLocation = current.pages.firstOrNull()
                        ?: CityWeatherState(
                            city = PagerCity.MyLocation(null),
                            weatherState = CityWeatherUiState.Loading,
                        )
                    val favoritePages = favorites.map { city ->
                        current.pages.find {
                            it.city is PagerCity.Favorite && it.city.city == city
                        } ?: CityWeatherState(
                            city = PagerCity.Favorite(city),
                            weatherState = CityWeatherUiState.Loading,
                        )
                    }
                    val newPages = listOf(myLocation) + favoritePages
                    current.copy(
                        pages = newPages,
                        currentPage = current.currentPage.coerceAtMost(
                            (newPages.size - 1).coerceAtLeast(0),
                        ),
                    )
                }
                loadWeatherForNewPages()
            }
        }
    }

    private fun requestLocationAndLoad() {
        viewModelScope.launch {
            try {
                permissionsController.providePermission(Permission.LOCATION)
                val coords = locationProvider.currentLocation()
                _state.update { current ->
                    val updated = current.pages.toMutableList()
                    if (updated.isNotEmpty()) {
                        updated[0] = updated[0].copy(city = PagerCity.MyLocation(coords))
                    }
                    current.copy(pages = updated, locationDenied = false, showLocationBanner = false)
                }
                loadWeatherForPage(0)
            } catch (_: DeniedAlwaysException) {
                handleLocationDenied()
            } catch (_: DeniedException) {
                handleLocationDenied()
            } catch (_: RequestCanceledException) {
                handleLocationDenied()
            } catch (_: LocationException) {
                handleLocationDenied()
            }
        }
    }

    private fun handleLocationDenied() {
        val fallback = Coordinates(BEIJING_LAT, BEIJING_LON)
        _state.update { current ->
            val updated = current.pages.toMutableList()
            if (updated.isNotEmpty()) {
                updated[0] = updated[0].copy(city = PagerCity.MyLocation(fallback))
            }
            current.copy(pages = updated, locationDenied = true, showLocationBanner = true)
        }
        loadWeatherForPage(0)
    }

    fun dismissLocationBanner() {
        _state.update { it.copy(showLocationBanner = false) }
    }

    fun selectPage(index: Int) {
        _state.update { it.copy(currentPage = index) }
    }

    fun loadWeatherForPage(pageIndex: Int) {
        val page = _state.value.pages.getOrNull(pageIndex) ?: return
        val coords = page.city.coordinates() ?: return
        weatherJobs[pageIndex]?.cancel()
        weatherJobs[pageIndex] = viewModelScope.launch {
            _state.update { current ->
                val updated = current.pages.toMutableList()
                updated[pageIndex] = updated[pageIndex].copy(
                    weatherState = CityWeatherUiState.Loading,
                )
                current.copy(pages = updated)
            }
            getWeather(coords)
                .catch { e ->
                    _state.update { current ->
                        val updated = current.pages.toMutableList()
                        if (pageIndex < updated.size) {
                            updated[pageIndex] = updated[pageIndex].copy(
                                weatherState = CityWeatherUiState.Error(
                                    e.message ?: "未知错误",
                                ),
                            )
                        }
                        current.copy(pages = updated)
                    }
                }
                .collect { result ->
                    _state.update { current ->
                        val updated = current.pages.toMutableList()
                        if (pageIndex < updated.size) {
                            updated[pageIndex] = updated[pageIndex].copy(
                                weatherState = CityWeatherUiState.Success(
                                    weather = result.weather,
                                    fromCache = result.fromCache,
                                    timestamp = result.timestamp,
                                ),
                            )
                        }
                        current.copy(pages = updated)
                    }
                }
        }
    }

    private fun loadWeatherForNewPages() {
        _state.value.pages.forEachIndexed { index, page ->
            if (page.weatherState is CityWeatherUiState.Loading && page.city.coordinates() != null) {
                if (weatherJobs[index]?.isActive != true) {
                    loadWeatherForPage(index)
                }
            }
        }
    }
}
