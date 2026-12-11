package com.example.kmp.episodes

import com.example.kmp.episodes.api.EpisodesFeatureConfig
import com.example.kmp.episodes.api.EpisodesFeatureEvent
import com.example.kmp.episodes.api.EpisodesStrings
import kotlin.test.Test
import kotlin.test.assertEquals

class EpisodesContractTest {
    @Test
    fun configDefaultsAndHelpers() {
        val config = EpisodesFeatureConfig()
        assertEquals(EpisodesFeatureConfig.DEFAULT_BASE_URL, config.apiBaseUrl)
        assertEquals(0, config.initialEpisodeId)
        assertEquals(EpisodesStrings.English, config.strings)
        assertEquals(28, config.openingEpisode(28).initialEpisodeId)
    }

    @Test
    fun eventsAreValueObjects() {
        assertEquals(EpisodesFeatureEvent.OpenCharacter(1), EpisodesFeatureEvent.OpenCharacter(1))
    }
}
