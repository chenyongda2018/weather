package com.yongda.weatherapp.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.yongda.weatherapp.presentation.CityListScreen
import com.yongda.weatherapp.presentation.CityListViewModel
import com.yongda.weatherapp.presentation.WeatherPagerScreen
import com.yongda.weatherapp.presentation.WeatherPagerViewModel
import com.yongda.weatherapp.presentation.model.PagerCity
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavHost() {
    val permissionsFactory = rememberPermissionsControllerFactory()
    val permissionsController = remember(permissionsFactory) {
        permissionsFactory.createPermissionsController()
    }
    BindEffect(permissionsController)

    val navController = rememberNavController()
    val pagerViewModel = koinViewModel<WeatherPagerViewModel> { parametersOf(permissionsController) }

    NavHost(
        navController = navController,
        startDestination = "weather_pager",
    ) {
        composable("weather_pager") { backStackEntry ->
            val targetPage = backStackEntry.savedStateHandle
                .get<Int>("target_page")
            WeatherPagerScreen(
                viewModel = pagerViewModel,
                onNavigateToCityList = {
                    navController.navigate("city_list")
                },
                initialPage = targetPage,
            )
        }
        composable("city_list") {
            val pagerState by pagerViewModel.state.collectAsState()
            val myLocationCoords = (pagerState.pages.firstOrNull()?.city as? PagerCity.MyLocation)
                ?.coordinates
            val cityListViewModel = koinViewModel<CityListViewModel> {
                parametersOf(myLocationCoords)
            }
            CityListScreen(
                viewModel = cityListViewModel,
                onSelectCity = { index ->
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("target_page", index)
                    navController.popBackStack()
                },
                onBack = {
                    navController.popBackStack()
                },
            )
        }
    }
}
