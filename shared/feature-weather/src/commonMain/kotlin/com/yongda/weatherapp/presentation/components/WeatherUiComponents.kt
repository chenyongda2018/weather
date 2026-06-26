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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
            modifier = Modifier.weight(1f),
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            placeholder = {
                Text(
                    text = "搜索城市",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        )
        FilledTonalButton(
            onClick = onLocate,
            shape = MaterialTheme.shapes.medium,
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
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
            )
        }
        item {
            Text(
                text = "未来几天",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(
                    start = MaterialTheme.spacing.xs,
                    top = MaterialTheme.spacing.xs,
                ),
            )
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
    modifier: Modifier = Modifier,
) {
    val accent = current.condition.accentColor(MaterialTheme.weatherSemantic)
    val gradient = Brush.linearGradient(
        colors = listOf(
            accent.copy(alpha = 0.28f),
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.surface,
        ),
    )
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(MaterialTheme.spacing.lg),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cityName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = current.condition.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    WeatherIcon(
                        condition = current.condition,
                        size = 56.sp,
                    )
                }
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = current.temperature.roundToInt().toString(),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Light,
                    )
                    Text(
                        text = "°C",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                ) {
                    Text(
                        text = "风速 ${formatWindSpeed(current.windSpeed)} km/h",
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
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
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
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (dateSub.isNotEmpty()) {
                    Text(
                        text = dateSub,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            WeatherIcon(
                condition = day.condition,
                size = 28.sp,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = day.condition.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${day.temperatureMax.roundToInt()}°",
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${day.temperatureMin.roundToInt()}°",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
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
