package com.example.kmp.episodes.data

import com.example.kmp.core.network.ApiResult
import com.example.kmp.core.network.PagedResponseDto
import com.example.kmp.core.network.map
import com.example.kmp.core.network.nextPageNumber
import com.example.kmp.core.network.safeApiCall
import com.example.kmp.episodes.domain.Episode
import com.example.kmp.episodes.domain.EpisodeRepository
import com.example.kmp.episodes.domain.EpisodesPage
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class EpisodeDto(
    val id: Int,
    val name: String,
    @SerialName("air_date") val airDate: String,
    val episode: String,
    val characters: List<String>,
)

internal class EpisodesApi(private val client: HttpClient) {
    suspend fun getEpisodes(page: Int): PagedResponseDto<EpisodeDto> = client.get("episode") { parameter("page", page) }.body()
    suspend fun getEpisode(id: Int): EpisodeDto = client.get("episode/$id").body()
}

internal fun EpisodeDto.toDomain() = Episode(
    id = id,
    name = name,
    code = episode,
    airDate = airDate,
    characterIds = characters.mapNotNull { it.substringAfterLast('/').toIntOrNull() },
)

internal class EpisodeRepositoryImpl(private val api: EpisodesApi) : EpisodeRepository {
    override suspend fun getEpisodes(page: Int): ApiResult<EpisodesPage> =
        safeApiCall { api.getEpisodes(page) }.map { dto -> EpisodesPage(dto.results.map { it.toDomain() }, dto.info.nextPageNumber()) }

    override suspend fun getEpisode(id: Int): ApiResult<Episode> = safeApiCall { api.getEpisode(id) }.map { it.toDomain() }
}
