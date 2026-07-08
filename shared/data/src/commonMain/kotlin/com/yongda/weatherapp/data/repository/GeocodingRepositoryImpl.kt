package com.yongda.weatherapp.data.repository

import com.yongda.weatherapp.data.local.NoOpSearchHistoryStore
import com.yongda.weatherapp.data.local.SearchHistoryStore
import com.yongda.weatherapp.data.remote.defaultHttpClient
import com.yongda.weatherapp.data.remote.dto.GeocodingResponse
import com.yongda.weatherapp.domain.GeocodingException
import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.model.Coordinates
import com.yongda.weatherapp.domain.repository.GeocodingRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.coroutines.CancellationException

class GeocodingRepositoryImpl(
    private val httpClient: HttpClient = defaultHttpClient,
    private val searchHistoryStore: SearchHistoryStore = NoOpSearchHistoryStore(),
) : GeocodingRepository {

    override suspend fun searchCity(query: String): List<CityResult> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return try {
            val response: GeocodingResponse = httpClient.get(BASE_URL) {
                parameter("name", trimmed)
                parameter("count", 10)
                parameter("language", "zh")
                parameter("format", "json")
            }.body()
            searchHistoryStore.record(trimmed)
            response.results.orEmpty().map { dto ->
                CityResult(
                    name = dto.name,
                    country = dto.country,
                    admin1 = dto.admin1,
                    coordinates = Coordinates(dto.latitude, dto.longitude),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw GeocodingException("城市搜索失败：${e.message}", e)
        }
    }

    companion object {
        private const val BASE_URL = "https://geocoding-api.open-meteo.com/v1/search"
    }
}
