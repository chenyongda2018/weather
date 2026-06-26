package com.yongda.weatherapp.domain.repository

import com.yongda.weatherapp.domain.model.CityResult

/** 地理编码（城市名 → 经纬度候选）契约。 */
interface GeocodingRepository {
    /**
     * 按城市名搜索候选城市。空白查询返回空列表。
     *
     * @param query 城市名（中/英文均可）
     * @return 候选城市列表（可能为空）
     */
    suspend fun searchCity(query: String): List<CityResult>
}
