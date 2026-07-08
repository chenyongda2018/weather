package com.yongda.weatherapp.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yongda.weatherapp.domain.model.WeatherCondition
import com.yongda.weatherapp.presentation.CityListWeatherState
import com.yongda.weatherapp.presentation.theme.spacing
import kotlin.math.roundToInt

internal fun cityWeatherCardGradientColors(weatherState: CityListWeatherState): List<Color> {
    val condition = (weatherState as? CityListWeatherState.Loaded)?.condition
    return when (condition) {
        WeatherCondition.CLEAR,
        WeatherCondition.MAINLY_CLEAR,
        -> listOf(
            Color(0xFF2C79D8),
            Color(0xFF5FAFE8),
            Color(0xFFFFB45D),
        )
        WeatherCondition.PARTLY_CLOUDY,
        WeatherCondition.OVERCAST,
        -> listOf(
            Color(0xFF5864A8),
            Color(0xFF7C89C6),
            Color(0xFF445085),
        )
        WeatherCondition.FOG -> listOf(
            Color(0xFF687789),
            Color(0xFF96A4B7),
            Color(0xFF536070),
        )
        WeatherCondition.DRIZZLE,
        WeatherCondition.FREEZING_DRIZZLE,
        WeatherCondition.RAIN,
        WeatherCondition.FREEZING_RAIN,
        WeatherCondition.RAIN_SHOWERS,
        -> listOf(
            Color(0xFF254E83),
            Color(0xFF4B76AD),
            Color(0xFF1C3A61),
        )
        WeatherCondition.SNOW,
        WeatherCondition.SNOW_GRAINS,
        WeatherCondition.SNOW_SHOWERS,
        -> listOf(
            Color(0xFF6C9FC7),
            Color(0xFFA4C9E3),
            Color(0xFF527FA5),
        )
        WeatherCondition.THUNDERSTORM,
        WeatherCondition.THUNDERSTORM_HAIL,
        -> listOf(
            Color(0xFF30305E),
            Color(0xFF6D63A7),
            Color(0xFF202340),
        )
        WeatherCondition.UNKNOWN,
        null,
        -> listOf(
            Color(0xFF65758A),
            Color(0xFF8494AA),
            Color(0xFF4D5B6E),
        )
    }
}

@Composable
fun CityWeatherCard(
    cityName: String,
    weatherState: CityListWeatherState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gradient = Brush.linearGradient(
        colors = cityWeatherCardGradientColors(weatherState),
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.10f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.12f),
                            ),
                        ),
                    ),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = MaterialTheme.spacing.lg,
                        vertical = MaterialTheme.spacing.md,
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = cityName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    when (weatherState) {
                        is CityListWeatherState.Loaded -> {
                            Text(
                                text = weatherState.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                        is CityListWeatherState.Loading -> {
                            Text(
                                text = "加载中...",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.7f),
                            )
                        }
                        is CityListWeatherState.Failed -> {
                            Text(
                                text = "加载失败",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    when (weatherState) {
                        is CityListWeatherState.Loaded -> {
                            Text(
                                text = "${weatherState.temperature.roundToInt()}°",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Light,
                                textAlign = TextAlign.End,
                            )
                            Text(
                                text = "${weatherState.temperatureMax.roundToInt()}° / ${weatherState.temperatureMin.roundToInt()}°",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.88f),
                                textAlign = TextAlign.End,
                            )
                        }
                        else -> {}
                    }
                }
            }
        }
    }
}
