package com.example.kmp.core.network

/** Optional auth contract (documented, not wired: the Rick and Morty API is public). */
public fun interface AccessTokenProvider {
    public suspend fun token(): String?
}

public data class NetworkConfig(
    public val baseUrl: String,
    public val requestTimeoutMillis: Long = 15_000,
    public val accessTokenProvider: AccessTokenProvider? = null,
)
