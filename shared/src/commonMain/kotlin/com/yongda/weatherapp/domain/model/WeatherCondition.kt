package com.yongda.weatherapp.domain.model

import kotlinx.serialization.Serializable

/**
 * 天气状况，由 Open-Meteo 的 WMO weather code 归类而来。
 * [description] 为给 UI 直接展示的中文描述。
 */
@Serializable
enum class WeatherCondition(val description: String) {
    CLEAR("晴"),
    MAINLY_CLEAR("晴间多云"),
    PARTLY_CLOUDY("多云"),
    OVERCAST("阴"),
    FOG("雾"),
    DRIZZLE("毛毛雨"),
    FREEZING_DRIZZLE("冻毛毛雨"),
    RAIN("雨"),
    FREEZING_RAIN("冻雨"),
    RAIN_SHOWERS("阵雨"),
    SNOW("雪"),
    SNOW_GRAINS("米雪"),
    SNOW_SHOWERS("阵雪"),
    THUNDERSTORM("雷阵雨"),
    THUNDERSTORM_HAIL("雷阵雨伴冰雹"),
    UNKNOWN("未知");

    companion object {
        /**
         * 把 WMO weather code 映射为天气状况。
         * 依据 Open-Meteo 文档的 WMO Weather interpretation codes (WW)。
         */
        fun fromWmoCode(code: Int): WeatherCondition = when (code) {
            0 -> CLEAR
            1 -> MAINLY_CLEAR
            2 -> PARTLY_CLOUDY
            3 -> OVERCAST
            45, 48 -> FOG
            51, 53, 55 -> DRIZZLE
            56, 57 -> FREEZING_DRIZZLE
            61, 63, 65 -> RAIN
            66, 67 -> FREEZING_RAIN
            80, 81, 82 -> RAIN_SHOWERS
            71, 73, 75 -> SNOW
            77 -> SNOW_GRAINS
            85, 86 -> SNOW_SHOWERS
            95 -> THUNDERSTORM
            96, 99 -> THUNDERSTORM_HAIL
            else -> UNKNOWN
        }
    }
}
