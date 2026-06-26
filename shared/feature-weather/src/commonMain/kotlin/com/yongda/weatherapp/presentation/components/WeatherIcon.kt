package com.yongda.weatherapp.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.yongda.weatherapp.domain.model.WeatherCondition
import com.yongda.weatherapp.presentation.theme.accentColor
import com.yongda.weatherapp.presentation.theme.weatherSemantic

/** 跨平台天气图标（Unicode emoji，无需额外资源）。 */
@Composable
fun WeatherIcon(
    condition: WeatherCondition,
    modifier: Modifier = Modifier,
    size: TextUnit = 48.sp,
    tint: Color? = null,
) {
    val color = tint ?: condition.accentColor(MaterialTheme.weatherSemantic)
    Text(
        text = condition.emoji,
        modifier = modifier,
        fontSize = size,
        color = color,
        textAlign = TextAlign.Center,
    )
}

private val WeatherCondition.emoji: String
    get() = when (this) {
        WeatherCondition.CLEAR -> "☀️"
        WeatherCondition.MAINLY_CLEAR -> "🌤️"
        WeatherCondition.PARTLY_CLOUDY -> "⛅"
        WeatherCondition.OVERCAST -> "☁️"
        WeatherCondition.FOG -> "🌫️"
        WeatherCondition.DRIZZLE,
        WeatherCondition.FREEZING_DRIZZLE,
        -> "🌦️"
        WeatherCondition.RAIN,
        WeatherCondition.FREEZING_RAIN,
        -> "🌧️"
        WeatherCondition.RAIN_SHOWERS -> "🌧️"
        WeatherCondition.SNOW,
        WeatherCondition.SNOW_GRAINS,
        -> "❄️"
        WeatherCondition.SNOW_SHOWERS -> "🌨️"
        WeatherCondition.THUNDERSTORM -> "⛈️"
        WeatherCondition.THUNDERSTORM_HAIL -> "⛈️"
        WeatherCondition.UNKNOWN -> "🌡️"
    }
