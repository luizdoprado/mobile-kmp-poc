package com.example.kmp.characters

import com.example.kmp.characters.data.CharacterDto
import com.example.kmp.characters.data.CharacterRepositoryImpl
import com.example.kmp.characters.data.CharactersApi
import com.example.kmp.characters.data.toDomain
import com.example.kmp.characters.domain.CharacterStatus
import com.example.kmp.core.network.ApiResult
import com.example.kmp.core.network.DataError
import com.example.kmp.core.network.HttpClientFactory
import com.example.kmp.core.network.NetworkConfig
import com.example.kmp.core.network.PagedResponseDto
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class CharacterDataTest {

    @Test
    fun apiResponseIsDeserializedAndMapped() {
        val dto = HttpClientFactory.json.decodeFromString<PagedResponseDto<CharacterDto>>(CHARACTER_PAGE_JSON)
        assertEquals(826, dto.info.count)
        assertEquals(2, dto.results.size)
        val rick = dto.results.first().toDomain()
        assertEquals("Rick Sanchez", rick.name)
        assertEquals(CharacterStatus.Alive, rick.status)
        assertEquals(listOf(1, 2), rick.episodeIds)
        assertEquals("Earth (C-137)", rick.originName)
        assertEquals(CharacterStatus.Dead, dto.results[1].toDomain().status)
    }

    private fun repository(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        CharacterRepositoryImpl(
            CharactersApi(HttpClientFactory.create(NetworkConfig("https://rickandmortyapi.com/api/"), MockEngine(handler))),
        )

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    @Test
    fun pageIsRequestedWithParametersAndNextPageParsed() = runTest {
        var requested: String? = null
        val repo = repository { request -> requested = request.url.toString(); json(CHARACTER_PAGE_JSON) }
        val result = repo.getCharacters(page = 1, query = "rick")
        assertEquals("https://rickandmortyapi.com/api/character?page=1&name=rick", requested)
        val page = assertIs<ApiResult.Success<com.example.kmp.characters.domain.CharactersPage>>(result).value
        assertEquals(2, page.nextPage)
        assertEquals(2, page.items.size)
    }

    @Test
    fun searchWithoutMatchesIsAnEmptyPage() = runTest {
        val repo = repository { json("""{"error":"There is nothing here"}""", HttpStatusCode.NotFound) }
        val page = assertIs<ApiResult.Success<com.example.kmp.characters.domain.CharactersPage>>(repo.getCharacters(1, "zzz")).value
        assertEquals(emptyList(), page.items)
        assertNull(page.nextPage)
    }

    @Test
    fun serverErrorIsPropagated() = runTest {
        val repo = repository { json("{}", HttpStatusCode.InternalServerError) }
        assertEquals(ApiResult.Failure(DataError.Server(500)), repo.getCharacters(1, ""))
    }

    @Test
    fun notFoundWithoutQueryIsAnError() = runTest {
        val repo = repository { json("{}", HttpStatusCode.NotFound) }
        assertEquals(ApiResult.Failure(DataError.NotFound), repo.getCharacters(99, ""))
    }
}
