package com.yongda.weatherapp.presentation

import com.yongda.weatherapp.domain.GeocodingException
import com.yongda.weatherapp.domain.location.LocationException
import com.yongda.weatherapp.domain.location.LocationProvider
import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.model.Coordinates
import com.yongda.weatherapp.domain.model.WeatherInfo
import com.yongda.weatherapp.domain.repository.GeocodingRepository
import com.yongda.weatherapp.domain.repository.WeatherRepository
import dev.icerock.moko.permissions.DeniedAlwaysException
import dev.icerock.moko.permissions.DeniedException
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.RequestCanceledException
import dev.icerock.moko.permissions.location.LOCATION
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed interface WeatherUiState {
    data object Loading : WeatherUiState

    data class Success(
        val weather: WeatherInfo,
        val fromCache: Boolean,
        val timestamp: Long,
    ) : WeatherUiState

    data class Error(val message: String) : WeatherUiState
}

class WeatherViewModel(
    private val permissionsController: PermissionsController,
    private val weatherRepository: WeatherRepository,
    private val geocodingRepository: GeocodingRepository,
    private val locationProvider: LocationProvider,
    dispatcher: CoroutineDispatcher = Dispatchers.Main,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val _searchResults = MutableStateFlow<List<CityResult>>(emptyList())
    val searchResults: StateFlow<List<CityResult>> = _searchResults.asStateFlow()

    private val _cityName = MutableStateFlow("北京")
    val cityName: StateFlow<String> = _cityName.asStateFlow()

    private var loadJob: Job? = null
    private var searchJob: Job? = null

    private var lastTarget: Coordinates? = null

    fun loadWeather(lat: Double, lon: Double) {
        lastTarget = Coordinates(lat, lon)
        loadJob?.cancel()
        loadJob = scope.launch {
            _uiState.value = WeatherUiState.Loading
            collectWeather(lat, lon)
        }
    }

    private suspend fun collectWeather(lat: Double, lon: Double) {
        val target = Coordinates(lat, lon)
        weatherRepository.getWeather(lat, lon)
            .catch { e ->
                if (lastTarget == target) {
                    _uiState.value = WeatherUiState.Error(e.message ?: "未知错误")
                }
            }
            .collect { result ->
                if (lastTarget == target) {
                    _uiState.value = WeatherUiState.Success(
                        weather = result.weather,
                        fromCache = result.fromCache,
                        timestamp = result.timestamp,
                    )
                }
            }
    }

    fun retry() {
        val target = lastTarget ?: return
        loadWeather(target.latitude, target.longitude)
    }

    fun search(query: String) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            return
        }
        searchJob = scope.launch {
            delay(300)
            try {
                _searchResults.value = geocodingRepository.searchCity(query)
            } catch (e: GeocodingException) {
                _searchResults.value = emptyList()
            }
        }
    }

    fun selectCity(city: CityResult) {
        _cityName.value = city.name
        _searchResults.value = emptyList()
        loadWeather(city.coordinates.latitude, city.coordinates.longitude)
    }

    fun loadByCurrentLocation() {
        searchJob?.cancel()
        _searchResults.value = emptyList()
        loadJob?.cancel()
        loadJob = scope.launch {
            _uiState.value = WeatherUiState.Loading
            try {
                permissionsController.providePermission(Permission.LOCATION)
                val coordinates = locationProvider.currentLocation()
                lastTarget = coordinates
                _cityName.value = "我的位置"
                collectWeather(coordinates.latitude, coordinates.longitude)
            } catch (e: DeniedAlwaysException) {
                _uiState.value = WeatherUiState.Error("定位权限已被永久拒绝，请到系统设置中开启")
            } catch (e: DeniedException) {
                _uiState.value = WeatherUiState.Error("未授予定位权限")
            } catch (e: RequestCanceledException) {
                _uiState.value = WeatherUiState.Error("已取消定位授权")
            } catch (e: LocationException) {
                _uiState.value = WeatherUiState.Error(e.message ?: "定位失败")
            }
        }
    }

    fun clear() {
        scope.cancel()
    }
}
