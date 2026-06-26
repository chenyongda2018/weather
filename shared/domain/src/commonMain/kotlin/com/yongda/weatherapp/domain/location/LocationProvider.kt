package com.yongda.weatherapp.domain.location

import com.yongda.weatherapp.domain.model.Coordinates

/**
 * 定位能力的公共契约。common 侧只看到这一个 suspend 方法，
 * 具体由平台实现（Android: FusedLocation，iOS: CoreLocation）。
 */
interface LocationProvider {
    /**
     * 获取当前定位坐标。
     * @throws LocationException 无权限、定位关闭或获取失败时抛出
     */
    suspend fun currentLocation(): Coordinates
}

/** 定位失败的统一异常。 */
class LocationException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/** 由各平台提供实际实现的工厂。 */
expect fun createLocationProvider(): LocationProvider
