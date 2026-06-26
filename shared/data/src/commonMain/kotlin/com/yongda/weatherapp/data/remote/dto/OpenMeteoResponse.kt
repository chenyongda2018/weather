package com.yongda.weatherapp.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Open-Meteo `/v1/forecast` 的响应。
 *
 * 请求示例：
 * https://api.open-meteo.com/v1/forecast
 *   ?latitude=39.9&longitude=116.4
 *   &current=temperature_2m,weather_code,wind_speed_10m
 *   &daily=weather_code,temperature_2m_max,temperature_2m_min
 *   &timezone=auto
 *
 * 只声明我们用到的字段；其余字段由 Json { ignoreUnknownKeys = true } 忽略。
 */
@Serializable
data class OpenMeteoResponse(
    val current: CurrentDto,
    val daily: DailyDto,
)

@Serializable
data class CurrentDto(
    @SerialName("temperature_2m") val temperature: Double,
    @SerialName("weather_code") val weatherCode: Int,
    @SerialName("wind_speed_10m") val windSpeed: Double,
)

/**
 * daily 是“列式”结构：每个字段是等长数组，按下标对齐成一天。
 * 例如 time[i] / temperature2mMax[i] / temperature2mMin[i] / weatherCode[i] 同属第 i 天。
 */
@Serializable
data class DailyDto(
    val time: List<String>,
    @SerialName("weather_code") val weatherCode: List<Int>,
    @SerialName("temperature_2m_max") val temperatureMax: List<Double>,
    @SerialName("temperature_2m_min") val temperatureMin: List<Double>,
)
