package com.example.kmp.episodes.di

import com.example.kmp.core.network.HttpClientFactory
import com.example.kmp.core.network.NetworkConfig
import com.example.kmp.episodes.api.EpisodesFeatureConfig
import com.example.kmp.episodes.api.EpisodesFeatureDependencies
import com.example.kmp.episodes.data.EpisodeRepositoryImpl
import com.example.kmp.episodes.data.EpisodesApi
import com.example.kmp.episodes.domain.EpisodeRepository
import com.example.kmp.episodes.domain.GetEpisodeDetailUseCase
import com.example.kmp.episodes.domain.GetEpisodesPageUseCase
import com.example.kmp.episodes.presentation.EpisodeDetailStore
import com.example.kmp.episodes.presentation.EpisodeListStore
import io.ktor.client.HttpClient

/** Manual constructor injection (ADR-0005). */
internal class EpisodesGraph(
    val config: EpisodesFeatureConfig,
    val dependencies: EpisodesFeatureDependencies,
    private val httpClient: HttpClient = HttpClientFactory.create(NetworkConfig(baseUrl = config.apiBaseUrl)),
) {
    private val repository: EpisodeRepository = EpisodeRepositoryImpl(EpisodesApi(httpClient))

    fun listStore() = EpisodeListStore(GetEpisodesPageUseCase(repository), dependencies.analytics)

    fun detailStore(id: Int) = EpisodeDetailStore(id, GetEpisodeDetailUseCase(repository), dependencies.analytics)

    fun close() = httpClient.close()
}
