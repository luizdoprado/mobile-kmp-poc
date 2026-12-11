package com.example.kmp.core.network

import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals

@Serializable
private data class Item(val id: Int)

class SafeApiCallTest {

    private fun client(status: HttpStatusCode, body: String) = HttpClientFactory.create(
        NetworkConfig(baseUrl = "https://example.test/api"),
        MockEngine { respond(body, status, headersOf(HttpHeaders.ContentType, "application/json")) },
    )

    @Test
    fun successIsWrapped() = runTest {
        val result = safeApiCall { client(HttpStatusCode.OK, """{"id":1,"extra":"ignored"}""").get("item").body<Item>() }
        assertEquals(ApiResult.Success(Item(1)), result)
    }

    @Test
    fun notFoundIsMapped() = runTest {
        val result = safeApiCall { client(HttpStatusCode.NotFound, """{"error":"nothing here"}""").get("item").body<Item>() }
        assertEquals(ApiResult.Failure(DataError.NotFound), result)
    }

    @Test
    fun serverErrorIsMapped() = runTest {
        val result = safeApiCall { client(HttpStatusCode.InternalServerError, "{}").get("item").body<Item>() }
        assertEquals(ApiResult.Failure(DataError.Server(500)), result)
    }

    @Test
    fun malformedJsonIsMapped() = runTest {
        val result = safeApiCall { client(HttpStatusCode.OK, """{"id":"not-a-number"}""").get("item").body<Item>() }
        assertEquals(ApiResult.Failure(DataError.Serialization), result)
    }

    @Test
    fun ioErrorIsMappedToNetwork() = runTest {
        val failing = HttpClientFactory.create(
            NetworkConfig(baseUrl = "https://example.test/api"),
            MockEngine { throw kotlinx.io.IOException("offline") },
        )
        val result = safeApiCall { failing.get("item").body<Item>() }
        assertEquals(ApiResult.Failure(DataError.Network), result)
    }

    @Test
    fun nextPageIsParsedFromUrl() {
        assertEquals(3, PageInfoDto(10, 5, next = "https://x/api/character?page=3&name=rick").nextPageNumber())
        assertEquals(null, PageInfoDto(10, 1, next = null).nextPageNumber())
    }
}
