package com.yongda.weatherapp.domain.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import com.yongda.weatherapp.domain.model.Coordinates
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Android 定位依赖持有器。需在应用启动时（如 Activity）注入 [applicationContext]（定位所需 context）。
 * 运行时权限由 commonMain 的 moko-permissions 负责申请，这里不再处理。
 */
object AndroidLocationDependencies {
    var applicationContext: Context? = null
}

class AndroidLocationProvider(
    private val context: Context,
) : LocationProvider {

    override suspend fun currentLocation(): Coordinates {
        // 权限已由 moko-permissions 在调用前确保；此处仅做防御性校验
        if (!hasLocationPermission()) {
            throw LocationException("未授予定位权限，请在系统设置中开启定位权限")
        }
        // 统一使用系统 LocationManager（不依赖 Google Play services）
        return try {
            withTimeout(LOCATION_TIMEOUT_MS) { requestPlatformLocation() }
        } catch (e: TimeoutCancellationException) {
            throw LocationException("定位超时，请确认已开启 GPS/网络定位，并在室外或靠窗重试")
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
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
