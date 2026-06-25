package com.yongda.weatherapp.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material3.CardDefaults
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.model.CurrentWeather
import com.yongda.weatherapp.domain.model.DailyWeather
import com.yongda.weatherapp.domain.model.WeatherInfo
import com.yongda.weatherapp.platform.nowMillis
import com.yongda.weatherapp.presentation.theme.spacing
import kotlinx.coroutines.delay

// 北京坐标（首屏默认城市）
private const val BEIJING_LAT = 39.9042
private const val BEIJING_LON = 116.4074

@Composable
fun WeatherScreen() {
    val permissionsFactory = rememberPermissionsControllerFactory()
    val permissionsController = remember(permissionsFactory) {
        permissionsFactory.createPermissionsController()
    }
    BindEffect(permissionsController)

    val viewModel = remember { WeatherViewModel(permissionsController = permissionsController) }
    val uiState by viewModel.uiState.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val cityName by viewModel.cityName.collectAsState()
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.loadWeather(BEIJING_LAT, BEIJING_LON)
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.clear() }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(MaterialTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
        ) {
            SearchBar(
                query = query,
                onQueryChange = {
                    query = it
                    viewModel.search(it)
                },
                onLocate = {
                    // 定位后城市名变为“我的位置”，清空搜索框避免与天气卡片信息矛盾
                    query = ""
                    viewModel.loadByCurrentLocation()
                },
            )
            if (searchResults.isNotEmpty()) {
                SearchResults(
                    results = searchResults,
                    onSelect = { city ->
                        query = city.name
                        viewModel.selectCity(city)
                    },
                )
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                when (val state = uiState) {
                    is WeatherUiState.Loading -> CircularProgressIndicator()
                    is WeatherUiState.Success -> WeatherContent(
                        cityName = cityName,
                        weather = state.weather,
                        fromCache = state.fromCache,
                        timestamp = state.timestamp,
                    )
                    is WeatherUiState.Error -> ErrorContent(
                        message = state.message,
                        onRetry = { viewModel.retry() },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onLocate: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            placeholder = { Text("搜索城市") },
        )
        Button(onClick = onLocate) {
            Text("定位")
        }
    }
}

@Composable
private fun SearchResults(
    results: List<CityResult>,
    onSelect: (CityResult) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier.heightIn(max = 240.dp),
        ) {
            items(
                items = results,
                key = { "${it.name}-${it.coordinates.latitude}-${it.coordinates.longitude}" },
            ) { city ->
                Text(
                    text = city.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(city) }
                        .padding(MaterialTheme.spacing.md),
                )
            }
        }
    }
}

@Composable
private fun WeatherContent(
    cityName: String,
    weather: WeatherInfo,
    fromCache: Boolean,
    timestamp: Long,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
    ) {
        if (fromCache) {
            item { OfflineBanner(timestamp) }
        }
        item { CurrentWeatherCard(cityName, weather.current) }
        item {
            Text(
                text = "未来几天",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        items(
            items = weather.dailyForecast,
            key = { it.date },
        ) { day ->
            DailyRow(day)
        }
    }
}

@Composable
private fun OfflineBanner(timestamp: Long) {
    // 每分钟刷新一次「当前时间」，使相对时间文案不会停留在最初渲染的值
    var now by remember { mutableStateOf(nowMillis()) }
    LaunchedEffect(timestamp) {
        while (true) {
            now = nowMillis()
            delay(60_000)
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Text(
            text = "离线数据 · 缓存于${relativeTime(timestamp, now)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(MaterialTheme.spacing.md),
        )
    }
}

/** 把缓存时刻格式化为「刚刚 / N 分钟前 / N 小时前 / N 天前」（[now] 为参考的当前时刻）。 */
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

@Composable
private fun CurrentWeatherCard(cityName: String, current: CurrentWeather) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MaterialTheme.spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
        ) {
            Text(
                text = cityName,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${current.temperature}°C",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = current.condition.description,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "风速 ${current.windSpeed} km/h",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DailyRow(day: DailyWeather) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MaterialTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
        ) {
            Text(
                text = day.date,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${day.condition.description}   ${day.temperatureMin}°C ~ ${day.temperatureMax}°C",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ErrorContent(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.padding(MaterialTheme.spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onRetry) {
            Text("重试")
        }
    }
}
