package com.yongda.weatherapp.domain.repository

import com.yongda.weatherapp.domain.model.WeatherInfo

/**
 * 天气数据仓库契约。实现（Ktor 网络层 + DTO→领域模型映射）后续在 data 层提供。
 */
interface WeatherRepository {
    /**
     * 按经纬度获取当前天气与未来几天的每日预报。
     *
     * @param lat 纬度
     * @param lon 经度
     * @return 已映射为领域模型的天气信息
     */
    suspend fun getWeather(lat: Double, lon: Double): WeatherInfo
}
