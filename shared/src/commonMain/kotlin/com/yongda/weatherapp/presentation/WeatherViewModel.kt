package com.yongda.weatherapp.presentation

import com.yongda.weatherapp.data.repository.WeatherRepositoryImpl
import com.yongda.weatherapp.domain.WeatherException
import com.yongda.weatherapp.domain.model.WeatherInfo
import com.yongda.weatherapp.domain.repository.WeatherRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** 天气界面状态。UI 根据它渲染加载中 / 成功 / 错误三种情形。 */
sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(val weather: WeatherInfo) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
}

/**
 * 纯 commonMain 的 ViewModel：不依赖 androidx.ViewModel 等任何平台 API。
 * 自持 [CoroutineScope]（SupervisorJob，使单次失败不连累整个 scope），生命周期结束时调用 [clear] 释放。
 */
class WeatherViewModel(
    private val repository: WeatherRepository = WeatherRepositoryImpl(),
    dispatcher: CoroutineDispatcher = Dispatchers.Main,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    /** 按经纬度加载天气；重复调用会取消上一次未完成的请求。 */
    fun loadWeather(lat: Double, lon: Double) {
        loadJob?.cancel()
        loadJob = scope.launch {
            _uiState.value = WeatherUiState.Loading
            try {
                val info = repository.getWeather(lat, lon)
                _uiState.value = WeatherUiState.Success(info)
            } catch (e: WeatherException) {
                _uiState.value = WeatherUiState.Error(e.message ?: "未知错误")
            }
            // CancellationException 不在此捕获，交由协程正常取消（重复加载/clear 时）
        }
    }

    /** 释放内部 scope，停止所有进行中的协程。应在宿主生命周期结束时调用。 */
    fun clear() {
        scope.cancel()
    }
}
