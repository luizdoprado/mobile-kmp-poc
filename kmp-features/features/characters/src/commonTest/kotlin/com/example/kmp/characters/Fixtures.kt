package com.example.kmp.characters

import com.example.kmp.characters.domain.Character
import com.example.kmp.characters.domain.CharacterRepository
import com.example.kmp.characters.domain.CharacterStatus
import com.example.kmp.characters.domain.CharactersPage
import com.example.kmp.core.analytics.AnalyticsEvent
import com.example.kmp.core.analytics.AnalyticsTracker
import com.example.kmp.core.network.ApiResult

/** Trimmed copy of a real `GET /api/character?page=1` response. */
internal const val CHARACTER_PAGE_JSON = """
{
  "info": { "count": 826, "pages": 42, "next": "https://rickandmortyapi.com/api/character?page=2", "prev": null },
  "results": [
    {
      "id": 1, "name": "Rick Sanchez", "status": "Alive", "species": "Human", "type": "", "gender": "Male",
      "origin": { "name": "Earth (C-137)", "url": "https://rickandmortyapi.com/api/location/1" },
      "location": { "name": "Citadel of Ricks", "url": "https://rickandmortyapi.com/api/location/3" },
      "image": "https://rickandmortyapi.com/api/character/avatar/1.jpeg",
      "episode": ["https://rickandmortyapi.com/api/episode/1", "https://rickandmortyapi.com/api/episode/2"],
      "url": "https://rickandmortyapi.com/api/character/1", "created": "2017-11-04T18:48:46.250Z"
    },
    {
      "id": 8, "name": "Adjudicator Rick", "status": "Dead", "species": "Human", "type": "", "gender": "Male",
      "origin": { "name": "unknown", "url": "" },
      "location": { "name": "Citadel of Ricks", "url": "https://rickandmortyapi.com/api/location/3" },
      "image": "https://rickandmortyapi.com/api/character/avatar/8.jpeg",
      "episode": ["https://rickandmortyapi.com/api/episode/28"],
      "url": "https://rickandmortyapi.com/api/character/8", "created": "2017-11-04T20:03:34.737Z"
    }
  ]
}
"""

internal fun character(id: Int, name: String = "Character $id") = Character(
    id = id, name = name, status = CharacterStatus.Alive, species = "Human", gender = "Male",
    originName = "Earth", locationName = "Earth", imageUrl = "https://img/$id.jpeg", episodeIds = listOf(1),
)

internal class FakeCharacterRepository : CharacterRepository {
    val pageCalls = mutableListOf<Pair<Int, String>>()
    var pageResult: (page: Int, query: String) -> ApiResult<CharactersPage> = { page, _ ->
        ApiResult.Success(CharactersPage(listOf(character(page * 10 + 1), character(page * 10 + 2)), nextPage = if (page < 3) page + 1 else null))
    }
    var detailResult: (Int) -> ApiResult<Character> = { ApiResult.Success(character(it)) }

    override suspend fun getCharacters(page: Int, query: String): ApiResult<CharactersPage> {
        pageCalls += page to query
        return pageResult(page, query)
    }

    override suspend fun getCharacter(id: Int): ApiResult<Character> = detailResult(id)
}

internal class RecordingTracker : AnalyticsTracker {
    val events = mutableListOf<AnalyticsEvent>()
    override fun track(event: AnalyticsEvent) { events += event }
    val names: List<String> get() = events.map { it.name }
}
