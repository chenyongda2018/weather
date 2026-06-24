package com.yongda.weatherapp.domain.model

/** 经纬度坐标。 */
data class Coordinates(
    val latitude: Double,
    val longitude: Double,
)

/** 城市搜索结果候选项。 */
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
