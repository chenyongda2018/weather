package com.yongda.weatherapp.data.local

import com.yongda.weatherapp.data.local.db.WeatherDatabase
import com.yongda.weatherapp.platform.nowMillis

interface SearchHistoryStore {
    fun record(query: String)
    fun recentQueries(limit: Long): List<String>
}

class SqlDelightSearchHistoryStore(
    database: WeatherDatabase,
) : SearchHistoryStore {

    private val queries = database.weatherDatabaseQueries

    override fun record(query: String) {
        val normalized = query.trim()
        if (normalized.isEmpty()) return
        queries.transaction {
            queries.upsertSearchHistory(normalized, nextUpdatedAt())
            queries.deleteOldSearchHistory(MAX_HISTORY_SIZE)
        }
    }

    override fun recentQueries(limit: Long): List<String> =
        queries.selectRecentSearchHistory(limit).executeAsList()

    private fun nextUpdatedAt(): Long {
        val currentMax = queries.selectMaxSearchHistoryUpdatedAt().executeAsOne().max
        val now = nowMillis()
        return if (currentMax != null && now <= currentMax) currentMax + 1L else now
    }

    private companion object {
        const val MAX_HISTORY_SIZE = 20L
    }
}

class NoOpSearchHistoryStore : SearchHistoryStore {
    override fun record(query: String) = Unit
    override fun recentQueries(limit: Long): List<String> = emptyList()
}
