package com.yongda.weatherapp.domain.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.yongda.weatherapp.domain.model.Coordinates
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Android 定位依赖持有器。需在应用启动时（如 Activity）注入：
 * - [applicationContext]：定位所需 context
 * - [permissionRequester]：运行时权限申请，返回是否已授权（由 Activity 用 ActivityResult 实现）
 */
object AndroidLocationDependencies {
    var applicationContext: Context? = null
    var permissionRequester: (suspend () -> Boolean)? = null
}

class AndroidLocationProvider(
    private val context: Context,
) : LocationProvider {

    override suspend fun currentLocation(): Coordinates {
        if (!hasLocationPermission()) {
            val granted = AndroidLocationDependencies.permissionRequester?.invoke() ?: false
            if (!granted) {
                throw LocationException("未授予定位权限，请在系统设置中开启定位权限")
            }
        }
        // 有 Google Play services 用 FusedLocation；否则（如小米国行）回退到系统 LocationManager
        return awaitPlatformLocation()
    }

    private fun hasLocationPermission(): Boolean {
        val fine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    private fun isGooglePlayServicesAvailable(): Boolean =
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS

    @SuppressLint("MissingPermission")
    private suspend fun awaitFusedLocation(): Coordinates = suspendCancellableCoroutine { cont ->
        val client = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()

        fun succeed(location: Location) {
            if (cont.isActive) cont.resume(Coordinates(location.latitude, location.longitude))
        }

        fun fail(message: String, cause: Throwable? = null) {
            if (cont.isActive) cont.resumeWithException(LocationException(message, cause))
        }

        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    succeed(location)
                } else {
                    client.lastLocation
                        .addOnSuccessListener { last ->
                            if (last != null) succeed(last)
                            else fail("无法获取定位，请确认已开启定位后重试")
                        }
                        .addOnFailureListener { e -> fail("定位失败：${e.message}", e) }
                }
            }
            .addOnFailureListener { e -> fail("定位失败：${e.message}", e) }

        cont.invokeOnCancellation { cts.cancel() }
    }

    /** 无 GMS 时使用系统 LocationManager。 */
    private suspend fun awaitPlatformLocation(): Coordinates =
        try {
            withTimeout(LOCATION_TIMEOUT_MS) { requestPlatformLocation() }
        } catch (e: TimeoutCancellationException) {
            throw LocationException("定位超时，请确认已开启 GPS/网络定位，并在室外或靠窗重试")
        }

    @SuppressLint("MissingPermission")
    private suspend fun requestPlatformLocation(): Coordinates = suspendCancellableCoroutine { cont ->
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

        // 先取各 provider 的最近已知位置（最快），但要过滤掉过旧的缓存，避免返回昨天/异地的位置
        val now = System.currentTimeMillis()
        val lastKnown = lm.getProviders(true)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .filter { now - it.time <= MAX_LOCATION_AGE_MS }
            .maxByOrNull { it.time }
        if (lastKnown != null) {
            if (cont.isActive) cont.resume(Coordinates(lastKnown.latitude, lastKnown.longitude))
            return@suspendCancellableCoroutine
        }

        val provider = when {
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> null
        }
        if (provider == null) {
            if (cont.isActive) {
                cont.resumeWithException(LocationException("系统定位未开启，请在下拉菜单/设置中打开定位"))
            }
            return@suspendCancellableCoroutine
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                lm.removeUpdates(this)
                if (cont.isActive) cont.resume(Coordinates(location.latitude, location.longitude))
            }

            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        // 只要单次定位即可，避免请求连续高频更新而长时间占用 GPS
        @Suppress("DEPRECATION")
        lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
        cont.invokeOnCancellation { lm.removeUpdates(listener) }
    }

    companion object {
        private const val LOCATION_TIMEOUT_MS = 15_000L
        private const val MAX_LOCATION_AGE_MS = 2 * 60 * 1000L // 2 分钟内的缓存才算“当前”
    }
}

actual fun createLocationProvider(): LocationProvider {
    val context = AndroidLocationDependencies.applicationContext
        ?: throw LocationException("AndroidLocationDependencies.applicationContext 未初始化")
    return AndroidLocationProvider(context)
}
