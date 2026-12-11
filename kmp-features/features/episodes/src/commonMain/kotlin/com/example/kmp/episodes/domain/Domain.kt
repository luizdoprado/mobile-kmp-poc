package com.example.kmp.episodes.domain

import com.example.kmp.core.network.ApiResult

internal data class Episode(
    val id: Int,
    val name: String,
    val code: String,
    val airDate: String,
    val characterIds: List<Int>,
)

internal data class EpisodesPage(val items: List<Episode>, val nextPage: Int?)

internal interface EpisodeRepository {
    suspend fun getEpisodes(page: Int): ApiResult<EpisodesPage>
    suspend fun getEpisode(id: Int): ApiResult<Episode>
}

internal class GetEpisodesPageUseCase(private val repository: EpisodeRepository) {
    suspend operator fun invoke(page: Int): ApiResult<EpisodesPage> = repository.getEpisodes(page)
}

internal class GetEpisodeDetailUseCase(private val repository: EpisodeRepository) {
    suspend operator fun invoke(id: Int): ApiResult<Episode> = repository.getEpisode(id)
}
