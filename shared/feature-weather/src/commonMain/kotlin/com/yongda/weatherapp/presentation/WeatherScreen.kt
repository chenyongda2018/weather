package com.yongda.weatherapp.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.yongda.weatherapp.presentation.components.WeatherContentPanel
import com.yongda.weatherapp.presentation.components.WeatherErrorPanel
import com.yongda.weatherapp.presentation.components.WeatherLoadingSkeleton
import com.yongda.weatherapp.presentation.components.WeatherSearchBar
import com.yongda.weatherapp.presentation.components.WeatherSearchResults
import com.yongda.weatherapp.presentation.theme.accentColor
import com.yongda.weatherapp.presentation.theme.spacing
import com.yongda.weatherapp.presentation.theme.weatherSemantic
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private const val BEIJING_LAT = 39.9042
private const val BEIJING_LON = 116.4074

@Composable
fun WeatherScreen() {
    val permissionsFactory = rememberPermissionsControllerFactory()
    val permissionsController = remember(permissionsFactory) {
        permissionsFactory.createPermissionsController()
    }
    BindEffect(permissionsController)

    val viewModel = koinViewModel<WeatherViewModel> { parametersOf(permissionsController) }
    val uiState by viewModel.uiState.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val cityName by viewModel.cityName.collectAsState()
    var query by remember { mutableStateOf("") }

    LaunchedEffect(viewModel) {
        viewModel.loadInitialWeatherIfNeeded(BEIJING_LAT, BEIJING_LON)
    }

    val accentBrush = rememberAccentBackground(uiState)

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(accentBrush),
        )
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            // 安全区：适配刘海、状态栏、Home Indicator（iOS）与导航栏（Android）
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = MaterialTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm + MaterialTheme.spacing.xs),
            ) {
                WeatherSearchBar(
                    query = query,
                    onQueryChange = {
                        query = it
                        viewModel.search(it)
                    },
                    onLocate = {
                        query = ""
                        viewModel.loadByCurrentLocation()
                    },
                    modifier = Modifier.padding(top = MaterialTheme.spacing.sm),
                )
                if (searchResults.isNotEmpty()) {
                    WeatherSearchResults(
                        results = searchResults,
                        onSelect = { city ->
                            query = city.name
                            viewModel.selectCity(city)
                        },
                    )
                }
                AnimatedContent(
                    targetState = uiState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    transitionSpec = {
                        fadeIn(animationSpec = tween(280)) togetherWith fadeOut(animationSpec = tween(180))
                    },
                    contentKey = { state -> state::class },
                    label = "weather_state",
                ) { state ->
                    when (state) {
                        is WeatherUiState.Loading -> {
                            WeatherLoadingSkeleton(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = MaterialTheme.spacing.sm),
                            )
                        }
                        is WeatherUiState.Success -> {
                            WeatherContentPanel(
                                cityName = cityName,
                                weather = state.weather,
                                fromCache = state.fromCache,
                                timestamp = state.timestamp,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        is WeatherUiState.Error -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = androidx.compose.ui.Alignment.Center,
                            ) {
                                WeatherErrorPanel(
                                    message = state.message,
                                    onRetry = { viewModel.retry() },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 根据当前天气状况生成顶部语义色渐变背景。 */
@Composable
private fun rememberAccentBackground(uiState: WeatherUiState): Brush {
    val semantic = MaterialTheme.weatherSemantic
    val scheme = MaterialTheme.colorScheme
    val accent = when (uiState) {
        is WeatherUiState.Success -> uiState.weather.current.condition.accentColor(semantic)
        else -> scheme.primary
    }
    return remember(uiState, accent, scheme.primaryContainer, scheme.secondaryContainer, scheme.background) {
        Brush.verticalGradient(
            colors = listOf(
                accent.copy(alpha = 0.18f),
                scheme.primaryContainer.copy(alpha = 0.20f),
                scheme.background,
                scheme.background,
            ),
        )
    }
}
