package com.yongda.weatherapp.domain.usecase

import com.yongda.weatherapp.domain.model.Coordinates
import com.yongda.weatherapp.domain.model.WeatherResult
import com.yongda.weatherapp.domain.repository.WeatherRepository
import kotlinx.coroutines.flow.Flow

/**
 * 获取指定坐标天气。
 *
 * 当前业务策略为缓存优先、后台刷新：调用方只消费发射结果，不关心缓存读取或刷新细节。
 */
class GetWeatherUseCase(
    private val weatherRepository: WeatherRepository,
) {
    operator fun invoke(coordinates: Coordinates): Flow<WeatherResult> =
        weatherRepository.getWeather(coordinates.latitude, coordinates.longitude)
}
