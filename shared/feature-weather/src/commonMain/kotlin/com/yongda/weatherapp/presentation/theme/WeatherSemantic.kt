package com.yongda.weatherapp.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.yongda.weatherapp.domain.model.WeatherCondition

/** 天气语义色：晴 / 云 / 雨 / 雪 / 雷 / 雾，供卡片渐变与图标着色。 */
@Immutable
data class WeatherSemanticColors(
    val sunny: Color,
    val cloudy: Color,
    val rainy: Color,
    val snowy: Color,
    val storm: Color,
    val fog: Color,
    val neutral: Color,
)

val LightWeatherSemantic = WeatherSemanticColors(
    sunny = Color(0xFFFFB020),
    cloudy = Color(0xFF6B8CAE),
    rainy = Color(0xFF3B82F6),
    snowy = Color(0xFF67C7E8),
    storm = Color(0xFF7C5CFF),
    fog = Color(0xFF8E9AAB),
    neutral = Color(0xFF5C6B7A),
)

val DarkWeatherSemantic = WeatherSemanticColors(
    sunny = Color(0xFFFFD166),
    cloudy = Color(0xFF9BB4D1),
    rainy = Color(0xFF6BA3FF),
    snowy = Color(0xFF8ED8F8),
    storm = Color(0xFFA78BFA),
    fog = Color(0xFFB0BAC7),
    neutral = Color(0xFF9AA8B6),
)

val LocalWeatherSemantic = staticCompositionLocalOf { LightWeatherSemantic }

val MaterialTheme.weatherSemantic: WeatherSemanticColors
    @Composable
    @ReadOnlyComposable
    get() = LocalWeatherSemantic.current

fun WeatherCondition.accentColor(semantic: WeatherSemanticColors): Color = when (this) {
    WeatherCondition.CLEAR,
    WeatherCondition.MAINLY_CLEAR,
    -> semantic.sunny
    WeatherCondition.PARTLY_CLOUDY,
    WeatherCondition.OVERCAST,
    -> semantic.cloudy
    WeatherCondition.DRIZZLE,
    WeatherCondition.FREEZING_DRIZZLE,
    WeatherCondition.RAIN,
    WeatherCondition.FREEZING_RAIN,
    WeatherCondition.RAIN_SHOWERS,
    -> semantic.rainy
    WeatherCondition.SNOW,
    WeatherCondition.SNOW_GRAINS,
    WeatherCondition.SNOW_SHOWERS,
    -> semantic.snowy
    WeatherCondition.THUNDERSTORM,
    WeatherCondition.THUNDERSTORM_HAIL,
    -> semantic.storm
    WeatherCondition.FOG -> semantic.fog
    WeatherCondition.UNKNOWN -> semantic.neutral
}
