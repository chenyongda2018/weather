package com.yongda.weatherapp.domain

/**
 * 天气数据获取过程中的统一异常。
 * 网络错误、非 2xx 响应、反序列化失败等都会被包装成它，避免上层直接面对 Ktor 的各类异常。
 */
class WeatherException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
