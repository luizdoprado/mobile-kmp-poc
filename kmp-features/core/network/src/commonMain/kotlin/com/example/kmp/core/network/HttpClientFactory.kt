package com.example.kmp.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** Platform engine: OkHttp on Android, Darwin (NSURLSession) on iOS. */
internal expect fun platformEngine(): HttpClientEngine

public object HttpClientFactory {

    public val json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    /** [engine] is injectable for tests (Ktor MockEngine). Each feature owns and closes its client. */
    public fun create(config: NetworkConfig, engine: HttpClientEngine = platformEngine()): HttpClient =
        HttpClient(engine) {
            expectSuccess = true
            install(ContentNegotiation) { json(json) }
            install(HttpTimeout) { requestTimeoutMillis = config.requestTimeoutMillis }
            defaultRequest { url(config.baseUrl.trimEnd('/') + "/") }
            config.accessTokenProvider?.let { provider ->
                install(io.ktor.client.plugins.api.createClientPlugin("AccessToken") {
                    onRequest { request, _ -> provider.token()?.let { request.header(HttpHeaders.Authorization, "Bearer $it") } }
                })
            }
        }
}
