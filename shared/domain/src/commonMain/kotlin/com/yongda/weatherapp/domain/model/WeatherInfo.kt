package com.yongda.weatherapp.domain.model

import kotlinx.serialization.Serializable

/**
 * 给 UI 使用的天气领域模型：已去掉网络 DTO 的列式结构与平台细节，
 * weather code 已映射为 [WeatherCondition]。
 *
 * 标注 [Serializable] 以便整体写入本地缓存（multiplatform-settings）。
 */
@Serializable
data class WeatherInfo(
    val current: CurrentWeather,
    val dailyForecast: List<DailyWeather>,
)

@Serializable
data class CurrentWeather(
    val temperature: Double,
    val windSpeed: Double,
    val condition: WeatherCondition,
)

@Serializable
data class DailyWeather(
    /** ISO-8601 日期，形如 "2026-06-24"。 */
    val date: String,
    val temperatureMax: Double,
    val temperatureMin: Double,
    val condition: WeatherCondition,
)
