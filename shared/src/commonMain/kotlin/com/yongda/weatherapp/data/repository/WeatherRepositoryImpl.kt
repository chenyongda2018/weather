package com.yongda.weatherapp.data.repository

import com.yongda.weatherapp.data.local.CachedWeather
import com.yongda.weatherapp.data.local.SettingsWeatherCache
import com.yongda.weatherapp.data.local.WeatherCache
import com.yongda.weatherapp.data.remote.defaultHttpClient
import com.yongda.weatherapp.data.remote.dto.OpenMeteoResponse
import com.yongda.weatherapp.domain.WeatherException
import com.yongda.weatherapp.domain.model.CurrentWeather
import com.yongda.weatherapp.domain.model.DailyWeather
import com.yongda.weatherapp.domain.model.WeatherCondition
import com.yongda.weatherapp.domain.model.WeatherInfo
import com.yongda.weatherapp.domain.model.WeatherResult
import com.yongda.weatherapp.domain.repository.WeatherRepository
import com.yongda.weatherapp.platform.ioDispatcher
import com.yongda.weatherapp.platform.nowMillis
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlin.math.abs

class WeatherRepositoryImpl(
    private val httpClient: HttpClient = defaultHttpClient,
    private val cache: WeatherCache = SettingsWeatherCache(),
) : WeatherRepository {

    override fun getWeather(lat: Double, lon: Double): Flow<WeatherResult> = flow {
        // 1) 缓存优先：命中同一坐标的缓存就先发出去（标记为缓存数据）
        val cached = cache.load()
        val cacheHit = cached != null && cached.matches(lat, lon)
        if (cached != null && cacheHit) {
            emit(WeatherResult(cached.weather, cached.timestamp, fromCache = true))
        }

        // 2) 后台刷新：请求网络，成功则写回缓存并发出最新数据
        try {
            val fresh = fetchFromNetwork(lat, lon)
            val now = nowMillis()
            cache.save(CachedWeather(lat, lon, fresh, now))
            emit(WeatherResult(fresh, now, fromCache = false))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // 无网络：有缓存则维持离线展示（已发出缓存）；无缓存才视为失败
            if (!cacheHit) {
                throw WeatherException("获取天气数据失败：${e.message}", e)
            }
        }
    }.flowOn(ioDispatcher)

    private suspend fun fetchFromNetwork(lat: Double, lon: Double): WeatherInfo {
        val response: OpenMeteoResponse = httpClient.get(BASE_URL) {
            parameter("latitude", lat)
            parameter("longitude", lon)
            parameter("current", "temperature_2m,weather_code,wind_speed_10m")
            parameter("daily", "weather_code,temperature_2m_max,temperature_2m_min")
            parameter("timezone", "auto")
        }.body()
        return response.toWeatherInfo()
    }

    private fun CachedWeather.matches(lat: Double, lon: Double): Boolean =
        abs(latitude - lat) < COORD_EPSILON && abs(longitude - lon) < COORD_EPSILON

    private fun OpenMeteoResponse.toWeatherInfo(): WeatherInfo {
        val currentWeather = CurrentWeather(
            temperature = current.temperature,
            windSpeed = current.windSpeed,
            condition = WeatherCondition.fromWmoCode(current.weatherCode),
        )
        val dailyForecast = daily.time.indices.map { i ->
            DailyWeather(
                date = daily.time[i],
                temperatureMax = daily.temperatureMax[i],
                temperatureMin = daily.temperatureMin[i],
                condition = WeatherCondition.fromWmoCode(daily.weatherCode[i]),
            )
        }
        return WeatherInfo(current = currentWeather, dailyForecast = dailyForecast)
    }

    companion object {
        private const val BASE_URL = "https://api.open-meteo.com/v1/forecast"
        // 约 0.01°（~1km）内视为同一地点，容忍坐标的微小浮点差异
        private const val COORD_EPSILON = 0.01
    }
}
