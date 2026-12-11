package com.example.kmp.episodes

import com.example.kmp.core.network.ApiResult
import com.example.kmp.core.network.DataError
import com.example.kmp.core.network.HttpClientFactory
import com.example.kmp.core.network.NetworkConfig
import com.example.kmp.core.network.PagedResponseDto
import com.example.kmp.episodes.data.EpisodeDto
import com.example.kmp.episodes.data.EpisodeRepositoryImpl
import com.example.kmp.episodes.data.EpisodesApi
import com.example.kmp.episodes.data.toDomain
import com.example.kmp.episodes.domain.EpisodesPage
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class EpisodeDataTest {
    @Test
    fun responseIsDeserializedAndMapped() {
        val dto = HttpClientFactory.json.decodeFromString<PagedResponseDto<EpisodeDto>>(EPISODE_PAGE_JSON)
        val pilot = dto.results.first().toDomain()
        assertEquals("Pilot", pilot.name)
        assertEquals("S01E01", pilot.code)
        assertEquals("December 2, 2013", pilot.airDate)
        assertEquals(listOf(1, 2), pilot.characterIds)
    }

    @Test
    fun repositoryMapsPagesAndErrors() = runTest {
        var status = HttpStatusCode.OK
        var url = ""
        val repo = EpisodeRepositoryImpl(
            EpisodesApi(
                HttpClientFactory.create(
                    NetworkConfig("https://rickandmortyapi.com/api"),
                    MockEngine { req -> url = req.url.toString(); respond(EPISODE_PAGE_JSON, status, headersOf(HttpHeaders.ContentType, "application/json")) },
                ),
            ),
        )
        val page = assertIs<ApiResult.Success<EpisodesPage>>(repo.getEpisodes(1)).value
        assertEquals("https://rickandmortyapi.com/api/episode?page=1", url)
        assertEquals(2, page.nextPage)
        status = HttpStatusCode.ServiceUnavailable
        assertEquals(ApiResult.Failure(DataError.Server(503)), repo.getEpisodes(2))
    }
}
