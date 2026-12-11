package com.example.mobilepoc

import com.example.mobilepoc.host.FeatureFlags
import com.example.mobilepoc.host.FeatureRouter
import com.example.mobilepoc.host.Routes
import com.example.mobilepoc.legacy.LegacyApi
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/** Host-side migration seam: the toggle alone decides legacy vs shared, per feature. */
class FeatureRouterTest {
    @Test
    fun charactersRouteFollowsFlag() {
        assertEquals(Routes.SHARED_CHARACTERS, FeatureRouter.characters(FeatureFlags(sharedCharacters = true)))
        assertEquals(Routes.LEGACY_CHARACTERS, FeatureRouter.characters(FeatureFlags(sharedCharacters = false)))
    }

    @Test
    fun episodesRouteIsIndependentFromCharacters() {
        val flags = FeatureFlags(sharedCharacters = false, sharedEpisodes = true)
        assertEquals(Routes.LEGACY_CHARACTERS, FeatureRouter.characters(flags))
        assertEquals("shared/episodes?episodeId=0", FeatureRouter.episodes(flags))
        assertEquals("shared/episodes?episodeId=28", FeatureRouter.episodes(flags, 28))
    }

    @Test
    fun disabledSharedEpisodesFallsBackToLegacy() {
        val flags = FeatureFlags(sharedEpisodes = false)
        assertEquals(Routes.LEGACY_EPISODES, FeatureRouter.episodes(flags))
        assertEquals("legacy/episode/28", FeatureRouter.episodes(flags, 28))
    }

    @Test
    fun legacyJsonParses() {
        val page = Json { ignoreUnknownKeys = true }.decodeFromString<LegacyApi.EpisodePage>(
            """{"info":{"next":null},"results":[{"id":1,"name":"Pilot","episode":"S01E01","air_date":"December 2, 2013","extra":1}]}""",
        )
        assertEquals("S01E01", page.results.single().episode)
    }
}
