package com.yongda.weatherapp.domain.location

import com.yongda.weatherapp.domain.model.Coordinates
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.CoreLocation.kCLLocationAccuracyKilometer
import platform.Foundation.NSError
import platform.darwin.NSObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class IosLocationProvider : LocationProvider {

    private val manager = CLLocationManager()
    // 保活：CLLocationManager.delegate 为 weak 引用，需由 provider 实例持有强引用
    private var delegate: LocationDelegate? = null

    override suspend fun currentLocation(): Coordinates = suspendCancellableCoroutine { cont ->
        val newDelegate = LocationDelegate(cont)
        delegate = newDelegate
        manager.delegate = newDelegate
        manager.desiredAccuracy = kCLLocationAccuracyKilometer

        // 关键：不能在授权未确定时就 requestLocation，否则首次必失败。
        // 未确定 → 申请授权，等 didChangeAuthorization 回调里再请求定位。
        when (manager.authorizationStatus) {
            kCLAuthorizationStatusNotDetermined -> manager.requestWhenInUseAuthorization()
            kCLAuthorizationStatusAuthorizedWhenInUse,
            kCLAuthorizationStatusAuthorizedAlways,
            -> manager.requestLocation()
            else -> cont.resumeWithException(
                LocationException("定位权限被拒绝，请在系统设置中开启定位权限"),
            )
        }
        cont.invokeOnCancellation { manager.delegate = null }
    }
}

private class LocationDelegate(
    private val continuation: CancellableContinuation<Coordinates>,
) : NSObject(), CLLocationManagerDelegateProtocol {

    private var resumed = false

    /** iOS 14+：授权状态变化回调。用户在弹窗里点「允许」后会走到这里再发起定位。 */
    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
        if (resumed) return
        when (manager.authorizationStatus) {
            kCLAuthorizationStatusAuthorizedWhenInUse,
            kCLAuthorizationStatusAuthorizedAlways,
            -> manager.requestLocation()
            kCLAuthorizationStatusDenied,
            kCLAuthorizationStatusRestricted,
            -> {
                resumed = true
                continuation.resumeWithException(
                    LocationException("定位权限被拒绝，请在系统设置中开启定位权限"),
                )
            }
            else -> Unit // 仍未确定，继续等待
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
        if (resumed) return
        val location = didUpdateLocations.lastOrNull() as? CLLocation ?: return
        val coordinates = location.coordinate.useContents {
            Coordinates(latitude = latitude, longitude = longitude)
        }
        resumed = true
        continuation.resume(coordinates)
    }

    override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
        if (resumed) return
        resumed = true
        continuation.resumeWithException(
            LocationException("定位失败：${didFailWithError.localizedDescription}"),
        )
    }
}

actual fun createLocationProvider(): LocationProvider = IosLocationProvider()
