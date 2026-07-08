package com.yongda.weatherapp.domain.location

actual fun createLocationProvider(): LocationProvider {
    error("LocationProvider is not available on JVM test target")
}
