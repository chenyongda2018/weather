package com.yongda.weatherapp.domain.usecase

import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.repository.GeocodingRepository

/** 搜索城市候选，并统一处理查询文本规范化规则。 */
class SearchCityUseCase(
    private val geocodingRepository: GeocodingRepository,
) {
    suspend operator fun invoke(query: String): List<CityResult> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return geocodingRepository.searchCity(trimmed)
    }
}
