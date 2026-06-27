package com.yongda.weatherapp.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.yongda.weatherapp.presentation.components.LocationDeniedBanner
import com.yongda.weatherapp.presentation.components.PagerIndicator
import com.yongda.weatherapp.presentation.components.WeatherContentPanel
import com.yongda.weatherapp.presentation.components.WeatherErrorPanel
import com.yongda.weatherapp.presentation.components.WeatherLoadingSkeleton
import com.yongda.weatherapp.presentation.model.CityWeatherUiState
import com.yongda.weatherapp.presentation.model.PagerCity
import com.yongda.weatherapp.presentation.model.WeatherPagerState
import com.yongda.weatherapp.presentation.model.displayName
import com.yongda.weatherapp.presentation.theme.accentColor
import com.yongda.weatherapp.presentation.theme.spacing
import com.yongda.weatherapp.presentation.theme.weatherSemantic

@Composable
fun WeatherPagerScreen(
    viewModel: WeatherPagerViewModel,
    onNavigateToCityList: () -> Unit,
    initialPage: Int? = null,
) {
    val state by viewModel.state.collectAsState()

    if (state.pages.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            WeatherLoadingSkeleton()
        }
        return
    }

    val pagerState = rememberPagerState(
        initialPage = initialPage ?: state.currentPage,
        pageCount = { state.pages.size },
    )

    LaunchedEffect(initialPage) {
        if (initialPage != null && initialPage != pagerState.currentPage) {
            pagerState.scrollToPage(initialPage)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            viewModel.selectPage(page)
            viewModel.loadWeatherForPage(page)
        }
    }

    val currentPageState = state.pages.getOrNull(pagerState.currentPage)
    val accentBrush = rememberPagerAccentBackground(currentPageState?.weatherState)

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(accentBrush),
        )
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = onNavigateToCityList,
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Text("☰")
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1,
                ) { pageIndex ->
                    val pageState = state.pages.getOrNull(pageIndex) ?: return@HorizontalPager
                    WeatherPage(
                        pagerState = state,
                        pageIndex = pageIndex,
                        onDismissBanner = { viewModel.dismissLocationBanner() },
                        onRetry = { viewModel.loadWeatherForPage(pageIndex) },
                    )
                }
                PagerIndicator(
                    pageCount = state.pages.size,
                    currentPage = pagerState.currentPage,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = MaterialTheme.spacing.xl),
                )
            }
        }
    }
}

@Composable
private fun WeatherPage(
    pagerState: WeatherPagerState,
    pageIndex: Int,
    onDismissBanner: () -> Unit,
    onRetry: () -> Unit,
) {
    val page = pagerState.pages[pageIndex]
    val cityName = page.city.displayName()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = MaterialTheme.spacing.md),
    ) {
        if (pageIndex == 0 && pagerState.showLocationBanner) {
            LocationDeniedBanner(
                onDismiss = onDismissBanner,
                modifier = Modifier.padding(top = MaterialTheme.spacing.sm),
            )
        }
        when (val weather = page.weatherState) {
            is CityWeatherUiState.Loading -> {
                WeatherLoadingSkeleton(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = MaterialTheme.spacing.sm),
                )
            }
            is CityWeatherUiState.Success -> {
                WeatherContentPanel(
                    cityName = cityName,
                    weather = weather.weather,
                    fromCache = weather.fromCache,
                    timestamp = weather.timestamp,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            is CityWeatherUiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    WeatherErrorPanel(
                        message = weather.message,
                        onRetry = onRetry,
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberPagerAccentBackground(weatherState: CityWeatherUiState?): Brush {
    val semantic = MaterialTheme.weatherSemantic
    val scheme = MaterialTheme.colorScheme
    val accent = when (weatherState) {
        is CityWeatherUiState.Success -> weatherState.weather.current.condition.accentColor(semantic)
        else -> scheme.primary
    }
    return androidx.compose.runtime.remember(weatherState, accent, scheme.primaryContainer, scheme.background) {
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
