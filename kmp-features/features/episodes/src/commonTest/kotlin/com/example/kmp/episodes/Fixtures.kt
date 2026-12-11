package com.example.kmp.episodes

import com.example.kmp.core.analytics.AnalyticsEvent
import com.example.kmp.core.analytics.AnalyticsTracker
import com.example.kmp.core.network.ApiResult
import com.example.kmp.episodes.domain.Episode
import com.example.kmp.episodes.domain.EpisodeRepository
import com.example.kmp.episodes.domain.EpisodesPage

/** Trimmed copy of a real `GET /api/episode?page=1` response. */
internal const val EPISODE_PAGE_JSON = """
{
  "info": { "count": 51, "pages": 3, "next": "https://rickandmortyapi.com/api/episode?page=2", "prev": null },
  "results": [
    {
      "id": 1, "name": "Pilot", "air_date": "December 2, 2013", "episode": "S01E01",
      "characters": ["https://rickandmortyapi.com/api/character/1", "https://rickandmortyapi.com/api/character/2"],
      "url": "https://rickandmortyapi.com/api/episode/1", "created": "2017-11-10T12:56:33.798Z"
    },
    {
      "id": 2, "name": "Lawnmower Dog", "air_date": "December 9, 2013", "episode": "S01E02",
      "characters": ["https://rickandmortyapi.com/api/character/38"],
      "url": "https://rickandmortyapi.com/api/episode/2", "created": "2017-11-10T12:56:33.916Z"
    }
  ]
}
"""

internal fun episode(id: Int) = Episode(id, "Episode $id", "S01E%02d".format(id), "2013", listOf(1, 2))

private fun String.format(vararg args: Int): String = replace("%02d", args[0].toString().padStart(2, '0'))

internal class FakeEpisodeRepository : EpisodeRepository {
    val pageCalls = mutableListOf<Int>()
    var pageResult: (Int) -> ApiResult<EpisodesPage> = { page ->
        ApiResult.Success(EpisodesPage(listOf(episode(page * 10 + 1), episode(page * 10 + 2)), if (page < 2) page + 1 else null))
    }
    var detailResult: (Int) -> ApiResult<Episode> = { ApiResult.Success(episode(it)) }
    override suspend fun getEpisodes(page: Int) = pageResult(page).also { pageCalls += page }
    override suspend fun getEpisode(id: Int) = detailResult(id)
}

internal class RecordingTracker : AnalyticsTracker {
    val events = mutableListOf<AnalyticsEvent>()
    override fun track(event: AnalyticsEvent) { events += event }
    val names get() = events.map { it.name }
}
