package com.yongda.weatherapp

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform