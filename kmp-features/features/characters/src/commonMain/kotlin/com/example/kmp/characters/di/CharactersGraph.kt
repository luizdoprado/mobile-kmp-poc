package com.example.kmp.characters.di

import com.example.kmp.characters.api.CharactersFeatureConfig
import com.example.kmp.characters.api.CharactersFeatureDependencies
import com.example.kmp.characters.data.CharacterRepositoryImpl
import com.example.kmp.characters.data.CharactersApi
import com.example.kmp.characters.domain.CharacterRepository
import com.example.kmp.characters.domain.GetCharacterDetailUseCase
import com.example.kmp.characters.domain.GetCharactersPageUseCase
import com.example.kmp.characters.presentation.CharacterDetailStore
import com.example.kmp.characters.presentation.CharacterListStore
import com.example.kmp.core.network.HttpClientFactory
import com.example.kmp.core.network.NetworkConfig
import io.ktor.client.HttpClient

/** Manual constructor injection (ADR-0005). One graph per feature container; [close] releases resources. */
internal class CharactersGraph(
    val config: CharactersFeatureConfig,
    val dependencies: CharactersFeatureDependencies,
    val httpClient: HttpClient = HttpClientFactory.create(NetworkConfig(baseUrl = config.apiBaseUrl)),
) {
    private val repository: CharacterRepository = CharacterRepositoryImpl(CharactersApi(httpClient))
    private val getCharactersPage = GetCharactersPageUseCase(repository)
    private val getCharacterDetail = GetCharacterDetailUseCase(repository)

    fun listStore(): CharacterListStore =
        CharacterListStore(getCharactersPage, dependencies.analytics, initialQuery = config.initialQuery)

    fun detailStore(id: Int): CharacterDetailStore =
        CharacterDetailStore(id, getCharacterDetail, dependencies.analytics)

    fun close() {
        httpClient.close()
    }
}
