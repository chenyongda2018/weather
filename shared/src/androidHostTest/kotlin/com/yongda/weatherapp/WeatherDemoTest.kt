package com.yongda.weatherapp

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class WeatherDemoTest {
    @Test
    fun fetchBeijingWeather() = runBlocking {
        val info = runBeijingWeatherDemo()
        assertNotNull(info, "应当能拿到北京天气数据")
        assertTrue(info.dailyForecast.isNotEmpty(), "每日预报不应为空")
    }
}
