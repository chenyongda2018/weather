package com.yongda.weatherapp.presentation.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.model.CurrentWeather
import com.yongda.weatherapp.domain.model.DailyWeather
import com.yongda.weatherapp.domain.model.WeatherInfo
import com.yongda.weatherapp.platform.nowMillis
import com.yongda.weatherapp.presentation.theme.accentColor
import com.yongda.weatherapp.presentation.theme.spacing
import com.yongda.weatherapp.presentation.theme.weatherSemantic
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun WeatherSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onLocate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .height(58.dp),
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            placeholder = {
                Text(
                    text = "搜索城市",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f),
            ),
        )
        FilledTonalButton(
            onClick = onLocate,
            modifier = Modifier.height(58.dp),
            shape = MaterialTheme.shapes.large,
            contentPadding = ButtonDefaults.ContentPadding,
        ) {
            Text("定位")
        }
    }
}

@Composable
fun WeatherSearchResults(
    results: List<CityResult>,
    onSelect: (CityResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    ) {
        LazyColumn(
            modifier = Modifier.heightIn(max = 240.dp),
            flingBehavior = ScrollableDefaults.flingBehavior(),
        ) {
            itemsIndexed(
                items = results,
                key = { _, city -> "${city.name}-${city.coordinates.latitude}-${city.coordinates.longitude}" },
            ) { index, city ->
                if (index > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(city) }
                        .padding(
                            horizontal = MaterialTheme.spacing.md,
                            vertical = MaterialTheme.spacing.md,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "📍",
                        fontSize = 18.sp,
                    )
                    Spacer(Modifier.width(MaterialTheme.spacing.sm))
                    Text(
                        text = city.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun WeatherContentPanel(
    cityName: String,
    weather: WeatherInfo,
    fromCache: Boolean,
    timestamp: Long,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
        flingBehavior = ScrollableDefaults.flingBehavior(),
    ) {
        if (fromCache) {
            item { OfflineBanner(timestamp) }
        }
        item {
            CurrentWeatherHeroCard(
                cityName = cityName,
                current = weather.current,
                timestamp = timestamp,
            )
        }
        item {
            ForecastSectionHeader()
        }
        itemsIndexed(
            items = weather.dailyForecast,
            key = { _, day -> day.date },
        ) { index, day ->
            DailyForecastCard(day = day, index = index)
        }
        item { Spacer(Modifier.height(MaterialTheme.spacing.sm)) }
    }
}

@Composable
fun CurrentWeatherHeroCard(
    cityName: String,
    current: CurrentWeather,
    timestamp: Long,
    modifier: Modifier = Modifier,
) {
    val accent = current.condition.accentColor(MaterialTheme.weatherSemantic)
    val scheme = MaterialTheme.colorScheme
    val gradient = Brush.linearGradient(
        colors = listOf(
            scheme.surface.copy(alpha = 0.95f),
            scheme.surfaceContainerHigh.copy(alpha = 0.92f),
        ),
    )
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.3f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(MaterialTheme.spacing.lg),
        ) {
            WeatherGlow(
                color = accent,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 34.dp, y = (-38).dp)
                    .size(150.dp),
                alpha = 0.15f,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
                    ) {
                        Text(
                            text = cityName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = current.condition.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        modifier = Modifier.size(78.dp),
                        shape = CircleShape,
                        color = scheme.surface.copy(alpha = 0.52f),
                        border = BorderStroke(1.dp, scheme.surface.copy(alpha = 0.68f)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            WeatherIcon(
                                condition = current.condition,
                                size = 48.sp,
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
                ) {
                    Text(
                        text = current.temperature.roundToInt().toString(),
                        style = MaterialTheme.typography.displayLarge,
                        color = scheme.onSurface,
                        fontWeight = FontWeight.Light,
                    )
                    Text(
                        text = "°C",
                        style = MaterialTheme.typography.headlineMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = MaterialTheme.spacing.md),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
                ) {
                    HeroMetricChip(
                        label = "风速",
                        value = "${formatWindSpeed(current.windSpeed)} km/h",
                        modifier = Modifier.weight(1f),
                    )
                    HeroMetricChip(
                        label = "天气",
                        value = current.condition.description,
                        modifier = Modifier.weight(1f),
                    )
                    HeroMetricChip(
                        label = "更新",
                        value = relativeTime(timestamp, nowMillis()),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
fun DailyForecastCard(
    day: DailyWeather,
    index: Int,
    modifier: Modifier = Modifier,
) {
    val accent = day.condition.accentColor(MaterialTheme.weatherSemantic)
    val (dateLabel, dateSub) = formatForecastDate(day.date, index)
    val scheme = MaterialTheme.colorScheme
    val isToday = index == 0
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isToday) {
                scheme.surface.copy(alpha = 0.92f)
            } else {
                scheme.surface.copy(alpha = 0.82f)
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isToday) 2.dp else 0.dp),
        border = BorderStroke(
            width = if (isToday) 1.5f.dp else 0.5f.dp,
            color = if (isToday) accent.copy(alpha = 0.5f) else scheme.outlineVariant.copy(alpha = 0.3f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = MaterialTheme.spacing.md,
                    vertical = MaterialTheme.spacing.md,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
        ) {
            Column(modifier = Modifier.width(72.dp)) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                )
                if (dateSub.isNotEmpty()) {
                    Text(
                        text = dateSub,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            Surface(
                modifier = Modifier.size(46.dp),
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    WeatherIcon(
                        condition = day.condition,
                        size = 28.sp,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = day.condition.description,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "日间 ${day.temperatureMax.roundToInt()}° · 夜间 ${day.temperatureMin.roundToInt()}°",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${day.temperatureMax.roundToInt()}",
                        style = MaterialTheme.typography.titleLarge,
                        color = accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "°",
                        style = MaterialTheme.typography.titleSmall,
                        color = accent,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }
                Text(
                    text = "${day.temperatureMin.roundToInt()}°",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ForecastSectionHeader(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = MaterialTheme.spacing.xs,
                end = MaterialTheme.spacing.xs,
                top = MaterialTheme.spacing.xs,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "未来几天",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        ) {
            Text(
                text = "每日预报",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    horizontal = MaterialTheme.spacing.md,
                    vertical = MaterialTheme.spacing.xs,
                ),
            )
        }
    }
}

@Composable
private fun HeroMetricChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5f.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = MaterialTheme.spacing.sm + MaterialTheme.spacing.xs,
                vertical = MaterialTheme.spacing.sm,
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WeatherGlow(
    color: Color,
    modifier: Modifier = Modifier,
    alpha: Float,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = alpha),
                        color.copy(alpha = 0f),
                    ),
                ),
            ),
    )
}

@Composable
fun OfflineBanner(
    timestamp: Long,
    modifier: Modifier = Modifier,
) {
    var now by remember { mutableStateOf(nowMillis()) }
    LaunchedEffect(timestamp) {
        while (true) {
            now = nowMillis()
            delay(60_000)
        }
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
    ) {
        Text(
            text = "离线数据 · 缓存于${relativeTime(timestamp, now)}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = MaterialTheme.spacing.md,
                    vertical = MaterialTheme.spacing.sm + MaterialTheme.spacing.xs,
                ),
        )
    }
}

@Composable
fun WeatherErrorPanel(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(MaterialTheme.spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
    ) {
        Text(
            text = "⚠️",
            fontSize = 40.sp,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = onRetry,
            shape = MaterialTheme.shapes.medium,
        ) {
            Text("重试")
        }
    }
}

private fun formatWindSpeed(speed: Double): String =
  if (speed % 1.0 == 0.0) speed.roundToInt().toString() else speed.toString()

private fun formatForecastDate(isoDate: String, index: Int): Pair<String, String> {
    val parts = isoDate.split("-")
    if (parts.size != 3) return isoDate to ""
    val month = parts[1].trimStart('0').ifEmpty { "0" }
    val day = parts[2].trimStart('0').ifEmpty { "0" }
    val label = when (index) {
        0 -> "今天"
        1 -> "明天"
        else -> "${month}月${day}日"
    }
    val sub = if (index <= 1) "${month}月${day}日" else ""
    return label to sub
}

private fun relativeTime(timestamp: Long, now: Long): String {
    val diff = now - timestamp
    if (diff < 0) return "刚刚"
    val minutes = diff / 60_000
    return when {
        minutes < 1 -> "刚刚"
        minutes < 60 -> "$minutes 分钟前"
        minutes < 60 * 24 -> "${minutes / 60} 小时前"
        else -> "${minutes / (60 * 24)} 天前"
    }
}
