package com.yongda.weatherapp.domain

/**
 * 城市搜索（地理编码）失败的异常。与 [WeatherException] 区分开，
 * 便于上层针对“搜索失败”与“天气获取失败”做不同的提示/重试逻辑。
 */
class GeocodingException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
