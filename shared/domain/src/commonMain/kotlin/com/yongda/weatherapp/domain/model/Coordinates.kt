package com.yongda.weatherapp.domain.model

import kotlinx.serialization.Serializable
import kotlin.math.abs

/** 经纬度坐标。 */
@Serializable
data class Coordinates(
    val latitude: Double,
    val longitude: Double,
)

/** 城市搜索结果候选项。 */
@Serializable
data class CityResult(
    val name: String,
    /** 国家，如“中国”；可能为空。 */
    val country: String?,
    /** 一级行政区（省/直辖市等），用于区分同名城市；可能为空。 */
    val admin1: String?,
    val coordinates: Coordinates,
) {
    /** 给 UI 展示的完整名称，如“北京 · 北京市 · 中国”。 */
    val displayName: String
        get() = listOfNotNull(name, admin1, country).joinToString(" · ")
}

fun CityResult.hasSameIdentityAs(other: CityResult): Boolean =
    name.normalizedIdentityPart() == other.name.normalizedIdentityPart() &&
        country.normalizedIdentityPart() == other.country.normalizedIdentityPart() &&
        admin1.normalizedIdentityPart() == other.admin1.normalizedIdentityPart() &&
        coordinates.hasSameIdentityAs(other.coordinates)

private fun Coordinates.hasSameIdentityAs(other: Coordinates): Boolean =
    abs(latitude - other.latitude) < COORDINATE_IDENTITY_EPSILON &&
        abs(longitude - other.longitude) < COORDINATE_IDENTITY_EPSILON

private fun String?.normalizedIdentityPart(): String = this.orEmpty().trim().lowercase()

private const val COORDINATE_IDENTITY_EPSILON = 0.01
