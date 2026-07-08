package com.yongda.weatherapp.presentation.components

import androidx.compose.ui.graphics.Color
import com.yongda.weatherapp.domain.model.WeatherCondition
import com.yongda.weatherapp.presentation.CityListWeatherState
import kotlin.test.Test
import kotlin.test.assertEquals

class CityWeatherCardPaletteTest {

    @Test
    fun cloudyWeatherUsesReferenceCloudPalette() {
        val colors = cityWeatherCardGradientColors(
            CityListWeatherState.Loaded(
                temperature = 28.0,
                temperatureMax = 31.0,
                temperatureMin = 26.0,
                description = "多云",
                condition = WeatherCondition.PARTLY_CLOUDY,
            ),
        )

        assertEquals(
            listOf(
                Color(0xFF5864A8),
                Color(0xFF7C89C6),
                Color(0xFF445085),
            ),
            colors,
        )
    }

    @Test
    fun nonLoadedWeatherUsesNeutralPalette() {
        assertEquals(
            listOf(
                Color(0xFF65758A),
                Color(0xFF8494AA),
                Color(0xFF4D5B6E),
            ),
            cityWeatherCardGradientColors(CityListWeatherState.Loading),
        )
    }
}
