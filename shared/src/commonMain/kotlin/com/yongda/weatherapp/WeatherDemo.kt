package com.yongda.weatherapp

import com.yongda.weatherapp.data.repository.WeatherRepositoryImpl
import com.yongda.weatherapp.domain.WeatherException
import com.yongda.weatherapp.domain.model.WeatherInfo
import com.yongda.weatherapp.domain.repository.WeatherRepository

/**
 * main 风格的冒烟测试：用北京经纬度拉一次真实数据并打印。
 *
 * 这是 suspend 函数，需要在协程里调用，例如：
 * - Android：`lifecycleScope.launch { runBeijingWeatherDemo() }`
 * - 测试：`runTest { runBeijingWeatherDemo() }`（commonTest 里用 kotlinx-coroutines-test）
 *
 * @return 成功时返回 [WeatherInfo]；网络/解析失败时返回 null（错误已打印）。
 */
suspend fun runBeijingWeatherDemo(
    repository: WeatherRepository = WeatherRepositoryImpl(),
): WeatherInfo? {
    // 北京：纬度 39.9042，经度 116.4074
    return try {
        val info = repository.getWeather(lat = 39.9042, lon = 116.4074)
        println("== 当前天气 ==")
        println(
            "温度 ${info.current.temperature}°C，" +
                "${info.current.condition.description}，" +
                "风速 ${info.current.windSpeed} km/h",
        )
        println("== 每日预报 ==")
        info.dailyForecast.forEach { day ->
            println(
                "${day.date}  ${day.condition.description}  " +
                    "${day.temperatureMin}°C ~ ${day.temperatureMax}°C",
            )
        }
        info
    } catch (e: WeatherException) {
        println("获取天气失败：${e.message}")
        null
    }
}
