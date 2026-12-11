package com.example.kmp.characters.domain

import com.example.kmp.core.network.ApiResult

internal enum class CharacterStatus { Alive, Dead, Unknown }

internal data class Character(
    val id: Int,
    val name: String,
    val status: CharacterStatus,
    val species: String,
    val gender: String,
    val originName: String,
    val locationName: String,
    val imageUrl: String,
    val episodeIds: List<Int>,
)

internal data class CharactersPage(val items: List<Character>, val nextPage: Int?)

internal interface CharacterRepository {
    suspend fun getCharacters(page: Int, query: String): ApiResult<CharactersPage>
    suspend fun getCharacter(id: Int): ApiResult<Character>
}

internal class GetCharactersPageUseCase(private val repository: CharacterRepository) {
    suspend operator fun invoke(page: Int, query: String): ApiResult<CharactersPage> =
        repository.getCharacters(page = page, query = query.trim())
}

internal class GetCharacterDetailUseCase(private val repository: CharacterRepository) {
    suspend operator fun invoke(id: Int): ApiResult<Character> = repository.getCharacter(id)
}
