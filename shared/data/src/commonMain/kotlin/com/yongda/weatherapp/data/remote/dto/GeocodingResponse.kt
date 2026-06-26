package com.yongda.weatherapp.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Open-Meteo geocoding `/v1/search` 响应。
 * 无匹配时 results 字段可能缺失，故可空并默认 null。
 */
@Serializable
data class GeocodingResponse(
    val results: List<GeoResultDto>? = null,
)

@Serializable
data class GeoResultDto(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val admin1: String? = null,
)
