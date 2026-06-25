package com.yongda.weatherapp.presentation

import com.yongda.weatherapp.data.repository.GeocodingRepositoryImpl
import com.yongda.weatherapp.data.repository.WeatherRepositoryImpl
import com.yongda.weatherapp.domain.GeocodingException
import com.yongda.weatherapp.domain.location.LocationException
import com.yongda.weatherapp.domain.location.LocationProvider
import com.yongda.weatherapp.domain.location.createLocationProvider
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

/** 天气界面状态。UI 根据它渲染加载中 / 成功 / 错误三种情形。 */
sealed interface WeatherUiState {
    data object Loading : WeatherUiState

    /**
     * @param fromCache true 表示当前展示的是本地缓存（离线/尚未刷新），UI 应标注「离线数据」。
     * @param timestamp 数据写入缓存的时刻（epoch 毫秒），用于展示「缓存于 X 前」。
     */
    data class Success(
        val weather: WeatherInfo,
        val fromCache: Boolean,
        val timestamp: Long,
    ) : WeatherUiState

    data class Error(val message: String) : WeatherUiState
}

/**
 * 纯 commonMain 的 ViewModel：不依赖 androidx.ViewModel 等任何平台 API。
 * 自持 [CoroutineScope]（SupervisorJob），生命周期结束时调用 [clear] 释放。
 */
class WeatherViewModel(
    private val permissionsController: PermissionsController,
    private val weatherRepository: WeatherRepository = WeatherRepositoryImpl(),
    private val geocodingRepository: GeocodingRepository = GeocodingRepositoryImpl(),
    locationProviderFactory: () -> LocationProvider = { createLocationProvider() },
    dispatcher: CoroutineDispatcher = Dispatchers.Main,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    // 延迟创建：Android 需先注入 context，避免构造即报错
    private val locationProvider: LocationProvider by lazy(locationProviderFactory)

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val _searchResults = MutableStateFlow<List<CityResult>>(emptyList())
    val searchResults: StateFlow<List<CityResult>> = _searchResults.asStateFlow()

    private val _cityName = MutableStateFlow("北京")
    val cityName: StateFlow<String> = _cityName.asStateFlow()

    private var loadJob: Job? = null
    private var searchJob: Job? = null

    // 最近一次加载的目标坐标，供「重试」复用，避免重试固定回到默认城市
    private var lastTarget: Coordinates? = null

    /** 按经纬度加载天气；重复调用会取消上一次未完成的请求。 */
    fun loadWeather(lat: Double, lon: Double) {
        lastTarget = Coordinates(lat, lon)
        loadJob?.cancel()
        loadJob = scope.launch {
            _uiState.value = WeatherUiState.Loading
            collectWeather(lat, lon)
        }
    }

    /**
     * 收集仓库的「缓存优先 + 后台刷新」流：缓存与最新数据都会更新到 [uiState]。
     * 网络失败且无缓存时仓库会抛 WeatherException，在此由 .catch 转为错误态。
     */
    private suspend fun collectWeather(lat: Double, lon: Double) {
        val target = Coordinates(lat, lon)
        weatherRepository.getWeather(lat, lon)
            .catch { e ->
                // 仅当仍是当前目标时才写错误态，避免被取消的旧请求覆盖新城市
                if (lastTarget == target) {
                    _uiState.value = WeatherUiState.Error(e.message ?: "未知错误")
                }
            }
            .collect { result ->
                // 快速切换城市时，已取消的旧流可能还在途中发射；用目标坐标守卫，避免旧数据闪现
                if (lastTarget == target) {
                    _uiState.value = WeatherUiState.Success(
                        weather = result.weather,
                        fromCache = result.fromCache,
                        timestamp = result.timestamp,
                    )
                }
            }
    }

    /** 重试：重新加载最近一次的目标城市/坐标（而非固定回到默认城市）。 */
    fun retry() {
        val target = lastTarget ?: return
        loadWeather(target.latitude, target.longitude)
    }

    /** 输入城市名搜索候选（带 300ms 防抖，避免每个字符都打接口）。 */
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

    /** 选择某个候选城市并加载其天气。 */
    fun selectCity(city: CityResult) {
        _cityName.value = city.name
        _searchResults.value = emptyList()
        loadWeather(city.coordinates.latitude, city.coordinates.longitude)
    }

    /** 用当前定位加载天气。 */
    fun loadByCurrentLocation() {
        // 定位一开始就清空搜索候选，避免等待期间旧结果仍可点击造成竞态
        searchJob?.cancel()
        _searchResults.value = emptyList()
        loadJob?.cancel()
        loadJob = scope.launch {
            _uiState.value = WeatherUiState.Loading
            try {
                // 由 moko-permissions 统一申请定位权限（跨平台、生命周期安全）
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
            // 天气加载相关异常（含 WeatherException）已由 collectWeather 的 .catch 统一处理
        }
    }

    /** 释放内部 scope，停止所有进行中的协程。应在宿主生命周期结束时调用。 */
    fun clear() {
        scope.cancel()
    }
}
