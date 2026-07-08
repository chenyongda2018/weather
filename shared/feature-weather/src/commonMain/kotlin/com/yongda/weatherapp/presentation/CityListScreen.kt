package com.yongda.weatherapp.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.presentation.components.CityWeatherCard
import com.yongda.weatherapp.presentation.components.WeatherContentPanel
import com.yongda.weatherapp.presentation.components.WeatherErrorPanel
import com.yongda.weatherapp.presentation.components.WeatherLoadingSkeleton
import com.yongda.weatherapp.presentation.components.WeatherSearchResults
import com.yongda.weatherapp.presentation.theme.spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityListScreen(
    viewModel: CityListViewModel,
    onSelectCity: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val entries by viewModel.entries.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val previewState by viewModel.previewState.collectAsState()
    var query by remember { mutableStateOf("") }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = MaterialTheme.spacing.md,
                            vertical = MaterialTheme.spacing.sm,
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "天气",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    IconButton(
                        onClick = { /* 设置按钮预留 */ },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Text(
                            text = "⋯",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }

                CitySearchSection(
                    query = query,
                    searchResults = searchResults,
                    onQueryChange = {
                        query = it
                        viewModel.search(it)
                    },
                    onSelectResult = { city ->
                        viewModel.previewCity(city)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = MaterialTheme.spacing.md,
                            vertical = MaterialTheme.spacing.sm,
                        ),
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = MaterialTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
                ) {
                    itemsIndexed(
                        items = entries,
                        key = { index, entry ->
                            if (entry.isMyLocation) "my_location"
                            else "${entry.city.name}-${entry.city.coordinates.latitude}"
                        },
                    ) { index, entry ->
                        CityWeatherCard(
                            cityName = entry.city.name,
                            weatherState = entry.weather,
                            onClick = {
                                onSelectCity(index)
                            },
                        )
                    }
                }
            }
        }
    }

    if (previewState != null) {
        val preview = previewState!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.dismissPreview() },
            sheetState = sheetState,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MaterialTheme.spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { viewModel.dismissPreview() }) {
                        Text(
                            text = "✕",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = preview.city.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(onClick = { viewModel.addFavorite(preview.city) }) {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                when (val weather = preview.weather) {
                    is PreviewWeatherState.Loading -> {
                        WeatherLoadingSkeleton(
                            modifier = Modifier.padding(MaterialTheme.spacing.md),
                        )
                    }
                    is PreviewWeatherState.Success -> {
                        WeatherContentPanel(
                            cityName = preview.city.name,
                            weather = weather.weather,
                            fromCache = weather.fromCache,
                            timestamp = weather.timestamp,
                            modifier = Modifier.padding(horizontal = MaterialTheme.spacing.md),
                        )
                    }
                    is PreviewWeatherState.Error -> {
                        WeatherErrorPanel(
                            message = weather.message,
                            onRetry = { viewModel.previewCity(preview.city) },
                            modifier = Modifier.padding(MaterialTheme.spacing.md),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CitySearchSection(
    query: String,
    searchResults: List<CityResult>,
    onQueryChange: (String) -> Unit,
    onSelectResult: (CityResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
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

        CitySearchResults(
            searchResults = searchResults,
            onSelectResult = onSelectResult,
            modifier = Modifier.padding(top = MaterialTheme.spacing.sm),
        )
    }
}

@Composable
private fun CitySearchResults(
    searchResults: List<CityResult>,
    onSelectResult: (CityResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (searchResults.isNotEmpty()) {
        WeatherSearchResults(
            results = searchResults,
            onSelect = onSelectResult,
            modifier = modifier,
        )
    }
}
