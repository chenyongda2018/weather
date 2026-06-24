package com.yongda.weatherapp.data.repository

import com.yongda.weatherapp.data.remote.defaultHttpClient
import com.yongda.weatherapp.data.remote.dto.OpenMeteoResponse
import com.yongda.weatherapp.domain.WeatherException
import com.yongda.weatherapp.domain.model.CurrentWeather
import com.yongda.weatherapp.domain.model.DailyWeather
import com.yongda.weatherapp.domain.model.WeatherCondition
import com.yongda.weatherapp.domain.model.WeatherInfo
import com.yongda.weatherapp.domain.repository.WeatherRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.coroutines.CancellationException

class WeatherRepositoryImpl(
    private val httpClient: HttpClient = defaultHttpClient,
) : WeatherRepository {

    override suspend fun getWeather(lat: Double, lon: Double): WeatherInfo {
        return try {
            val response: OpenMeteoResponse = httpClient.get(BASE_URL) {
                parameter("latitude", lat)
                parameter("longitude", lon)
                parameter("current", "temperature_2m,weather_code,wind_speed_10m")
                parameter("daily", "weather_code,temperature_2m_max,temperature_2m_min")
                parameter("timezone", "auto")
            }.body()
            response.toWeatherInfo()
        } catch (e: CancellationException) {
            // 协程取消必须原样抛出，不能吞掉
            throw e
        } catch (e: Exception) {
            throw WeatherException("获取天气数据失败：${e.message}", e)
        }
    }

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
    }
}
