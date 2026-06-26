package com.yongda.weatherapp.domain.repository

import com.yongda.weatherapp.domain.model.WeatherResult
import kotlinx.coroutines.flow.Flow

/**
 * 天气数据仓库契约。
 */
interface WeatherRepository {
    /**
     * 按经纬度获取天气，采用「缓存优先、后台刷新」策略：
     * - 若本地缓存命中该坐标，先发射缓存（[WeatherResult.fromCache] = true）；
     * - 随后请求网络，成功则发射最新数据（fromCache = false）并写回缓存；
     * - 无网络但有缓存：保留缓存（离线）；无网络且无缓存：抛出 [com.yongda.weatherapp.domain.WeatherException]。
     *
     * @param lat 纬度
     * @param lon 经度
     */
    fun getWeather(lat: Double, lon: Double): Flow<WeatherResult>
}
