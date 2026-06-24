package com.yongda.weatherapp.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * 创建配置好的 Ktor HttpClient。
 *
 * 引擎不在此显式指定：Ktor 会按平台从 classpath 自动解析
 * （androidMain 提供 okhttp、iosMain 提供 darwin），这就是“引擎按平台注入”的落地方式。
 *
 * - expectSuccess = true：非 2xx 响应直接抛异常，便于统一在 Repository 里捕获。
 * - ignoreUnknownKeys = true：Open-Meteo 返回的多余字段一律忽略。
 */
fun createHttpClient(): HttpClient = HttpClient {
    expectSuccess = true
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
            },
        )
    }
}

/**
 * 进程级共享的默认 HttpClient。各 Repository 默认复用它，避免每个 ViewModel
 * 都新建独立连接池/线程池，并可复用对同一域名的 HTTP/2 连接。
 */
val defaultHttpClient: HttpClient by lazy { createHttpClient() }
