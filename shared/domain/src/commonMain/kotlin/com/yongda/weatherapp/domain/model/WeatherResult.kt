package com.yongda.weatherapp.domain.model

/**
 * 一次天气查询的结果包装。
 *
 * 仓库会按「缓存优先、后台刷新」的策略发射多次：
 * - 先发命中的缓存（[fromCache] = true）；
 * - 网络成功后再发最新数据（[fromCache] = false）；
 * - 无网络但有缓存时，仅保留缓存（[fromCache] = true，UI 标注离线）。
 *
 * @param timestamp 数据产生（写入缓存）的时刻，epoch 毫秒。
 */
data class WeatherResult(
    val weather: WeatherInfo,
    val timestamp: Long,
    val fromCache: Boolean,
)
