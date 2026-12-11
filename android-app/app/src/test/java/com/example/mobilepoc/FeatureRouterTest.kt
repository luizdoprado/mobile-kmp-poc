package com.example.mobilepoc

import com.example.mobilepoc.host.FeatureFlags
import com.example.mobilepoc.host.FeatureRouter
import com.example.mobilepoc.host.Route
import com.example.mobilepoc.legacy.LegacyApi
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/** Host-side migration seam: the toggle alone decides legacy vs shared, per feature. */
class FeatureRouterTest {
    @Test
    fun charactersRouteFollowsFlag() {
        assertEquals(Route.SharedCharacters, FeatureRouter.characters(FeatureFlags(sharedCharacters = true)))
        assertEquals(Route.LegacyCharacters, FeatureRouter.characters(FeatureFlags(sharedCharacters = false)))
    }

    @Test
    fun episodesRouteIsIndependentFromCharacters() {
        val flags = FeatureFlags(sharedCharacters = false, sharedEpisodes = true)
        assertEquals(Route.LegacyCharacters, FeatureRouter.characters(flags))
        assertEquals(Route.SharedEpisodes(0), FeatureRouter.episodes(flags))
        assertEquals(Route.SharedEpisodes(28), FeatureRouter.episodes(flags, 28))
    }

    @Test
    fun disabledSharedEpisodesFallsBackToLegacy() {
        val flags = FeatureFlags(sharedEpisodes = false)
        assertEquals(Route.LegacyEpisodes, FeatureRouter.episodes(flags))
        assertEquals(Route.LegacyEpisode(28), FeatureRouter.episodes(flags, 28))
    }

    @Test
    fun routesAreSerializableForBackStackRestoration() {
        val json = Json
        val routes: List<Route> = listOf(Route.Home, Route.SharedEpisodes(28), Route.Share(1, "Rick Sanchez"))
        routes.forEach { route ->
            val encoded = json.encodeToString(Route.serializer(), route)
            assertEquals(route, json.decodeFromString(Route.serializer(), encoded))
        }
    }

    @Test
    fun legacyJsonParses() {
        val page = Json { ignoreUnknownKeys = true }.decodeFromString<LegacyApi.EpisodePage>(
            """{"info":{"next":null},"results":[{"id":1,"name":"Pilot","episode":"S01E01","air_date":"December 2, 2013","extra":1}]}""",
        )
        assertEquals("S01E01", page.results.single().episode)
    }
}
