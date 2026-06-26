package com.yongda.weatherapp.data.local

import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.Settings
import com.russhwolf.settings.serialization.decodeValueOrNull
import com.russhwolf.settings.serialization.encodeValue
import com.yongda.weatherapp.domain.model.WeatherInfo
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/**
 * 缓存中的天气快照：包含其所属坐标与写入时刻，便于命中校验与「离线数据」标注。
 */
@Serializable
data class CachedWeather(
    val latitude: Double,
    val longitude: Double,
    val weather: WeatherInfo,
    val timestamp: Long,
)

/**
 * 「最近一次」天气缓存。只保留单条记录，新数据覆盖旧数据。
 */
interface WeatherCache {
    fun load(): CachedWeather?
    fun save(value: CachedWeather)
}

/**
 * 基于 multiplatform-settings 的实现。Android 走 SharedPreferences、iOS 走 NSUserDefaults。
 *
 * [Settings] 延迟创建：no-arg 的 `Settings()` 在 Android 依赖 startup 注入的 context，
 * 因此放到首次读写时才初始化，避免在不支持的环境（如纯 JVM 单元测试）构造即崩溃。
 */
@OptIn(ExperimentalSettingsApi::class, ExperimentalSerializationApi::class)
class SettingsWeatherCache(
    settingsFactory: () -> Settings = { Settings() },
) : WeatherCache {

    private val settings: Settings by lazy(settingsFactory)

    /**
     * 读取缓存。任何异常（如版本升级后 schema 变化导致的反序列化失败、脏数据）都视为「缓存未命中」，
     * 返回 null 而非抛出，避免升级后首次启动崩溃；同时清理掉这条坏数据。
     */
    override fun load(): CachedWeather? =
        runCatching { settings.decodeValueOrNull(CachedWeather.serializer(), KEY_LAST_WEATHER) }
            .getOrElse {
                runCatching { settings.remove(KEY_LAST_WEATHER) }
                null
            }

    override fun save(value: CachedWeather) {
        // 写缓存为「尽力而为」，失败不应影响主流程
        runCatching { settings.encodeValue(CachedWeather.serializer(), KEY_LAST_WEATHER, value) }
    }

    private companion object {
        const val KEY_LAST_WEATHER = "last_weather"
    }
}

/** 无缓存实现：用于测试或不需要持久化的场景。 */
class NoOpWeatherCache : WeatherCache {
    override fun load(): CachedWeather? = null
    override fun save(value: CachedWeather) = Unit
}
