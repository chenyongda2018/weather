package com.yongda.weatherapp.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yongda.weatherapp.domain.model.WeatherCondition
import com.yongda.weatherapp.presentation.CityListWeatherState
import com.yongda.weatherapp.presentation.theme.accentColor
import com.yongda.weatherapp.presentation.theme.spacing
import com.yongda.weatherapp.presentation.theme.weatherSemantic
import kotlin.math.roundToInt

@Composable
fun CityWeatherCard(
    cityName: String,
    subtitle: String?,
    weatherState: CityListWeatherState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = when (weatherState) {
        is CityListWeatherState.Loaded -> weatherState.condition.accentColor(MaterialTheme.weatherSemantic)
        else -> MaterialTheme.colorScheme.primary
    }
    val gradient = Brush.linearGradient(
        colors = listOf(
            accent.copy(alpha = 0.65f),
            accent.copy(alpha = 0.35f),
        ),
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(120.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = MaterialTheme.spacing.md,
                        vertical = MaterialTheme.spacing.md,
                    ),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = cityName,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.8f),
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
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
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize().weight(1f),
                ) {
                    when (weatherState) {
                        is CityListWeatherState.Loaded -> {
                            Text(
                                text = "${weatherState.temperature.roundToInt()}°",
                                style = MaterialTheme.typography.displayMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Light,
                            )
                            Text(
                                text = "最高 ${weatherState.temperatureMax.roundToInt()}° 最低 ${weatherState.temperatureMin.roundToInt()}°",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f),
                            )
                        }
                        else -> {}
                    }
                }
            }
        }
    }
}
