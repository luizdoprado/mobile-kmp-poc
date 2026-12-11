package com.example.kmp.characters.data

import com.example.kmp.characters.domain.Character
import com.example.kmp.characters.domain.CharacterRepository
import com.example.kmp.characters.domain.CharacterStatus
import com.example.kmp.characters.domain.CharactersPage
import com.example.kmp.core.network.ApiResult
import com.example.kmp.core.network.DataError
import com.example.kmp.core.network.PagedResponseDto
import com.example.kmp.core.network.map
import com.example.kmp.core.network.nextPageNumber
import com.example.kmp.core.network.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.Serializable

@Serializable
internal data class NamedUrlDto(val name: String, val url: String = "")

@Serializable
internal data class CharacterDto(
    val id: Int,
    val name: String,
    val status: String,
    val species: String,
    val type: String = "",
    val gender: String,
    val origin: NamedUrlDto,
    val location: NamedUrlDto,
    val image: String,
    val episode: List<String>,
)

internal class CharactersApi(private val client: HttpClient) {
    suspend fun getCharacters(page: Int, name: String): PagedResponseDto<CharacterDto> =
        client.get("character") {
            parameter("page", page)
            if (name.isNotBlank()) parameter("name", name)
        }.body()

    suspend fun getCharacter(id: Int): CharacterDto = client.get("character/$id").body()
}

internal fun CharacterDto.toDomain() = Character(
    id = id,
    name = name,
    status = when (status.lowercase()) {
        "alive" -> CharacterStatus.Alive
        "dead" -> CharacterStatus.Dead
        else -> CharacterStatus.Unknown
    },
    species = species,
    gender = gender,
    originName = origin.name,
    locationName = location.name,
    imageUrl = image,
    episodeIds = episode.mapNotNull { it.substringAfterLast('/').toIntOrNull() },
)

internal class CharacterRepositoryImpl(private val api: CharactersApi) : CharacterRepository {

    override suspend fun getCharacters(page: Int, query: String): ApiResult<CharactersPage> {
        val result = safeApiCall { api.getCharacters(page, query) }
            .map { dto -> CharactersPage(dto.results.map { it.toDomain() }, dto.info.nextPageNumber()) }
        // The API answers 404 when a search has no matches: that is an empty result, not an error.
        return if (result is ApiResult.Failure && result.error == DataError.NotFound && query.isNotBlank()) {
            ApiResult.Success(CharactersPage(emptyList(), nextPage = null))
        } else {
            result
        }
    }

    override suspend fun getCharacter(id: Int): ApiResult<Character> =
        safeApiCall { api.getCharacter(id) }.map { it.toDomain() }
}
