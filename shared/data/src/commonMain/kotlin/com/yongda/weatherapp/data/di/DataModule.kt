package com.yongda.weatherapp.data.di

import com.yongda.weatherapp.data.local.SearchHistoryStore
import com.yongda.weatherapp.data.local.SqlDelightSearchHistoryStore
import com.yongda.weatherapp.data.local.SqlDelightWeatherCache
import com.yongda.weatherapp.data.local.WeatherCache
import com.yongda.weatherapp.data.local.createWeatherDatabase
import com.yongda.weatherapp.data.local.db.WeatherDatabase
import com.yongda.weatherapp.data.remote.createHttpClient
import com.yongda.weatherapp.data.repository.FavoriteCityRepositoryImpl
import com.yongda.weatherapp.data.repository.GeocodingRepositoryImpl
import com.yongda.weatherapp.data.repository.WeatherRepositoryImpl
import com.yongda.weatherapp.domain.repository.FavoriteCityRepository
import com.yongda.weatherapp.domain.repository.GeocodingRepository
import com.yongda.weatherapp.domain.repository.WeatherRepository
import io.ktor.client.HttpClient
import org.koin.dsl.module

val dataModule = module {
    single<WeatherDatabase> { createWeatherDatabase() }
    single<HttpClient> { createHttpClient() }
    single<WeatherCache> { SqlDelightWeatherCache(get()) }
    single<SearchHistoryStore> { SqlDelightSearchHistoryStore(get()) }
    single<WeatherRepository> { WeatherRepositoryImpl(get(), get()) }
    single<GeocodingRepository> { GeocodingRepositoryImpl(get(), get()) }
    single<FavoriteCityRepository> { FavoriteCityRepositoryImpl(get()) }
}
