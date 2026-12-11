package com.example.kmp.episodes

import com.example.kmp.core.analytics.AnalyticsTracker
import com.example.kmp.core.designtokens.KmpThemeConfig
import com.example.kmp.episodes.api.EpisodeListBridge
import com.example.kmp.episodes.api.EpisodesFeatureConfig
import com.example.kmp.episodes.api.EpisodesFeatureDependencies
import com.example.kmp.episodes.api.EpisodesFeatureEvent
import com.example.kmp.episodes.api.EpisodesFeatureSession
import com.example.kmp.episodes.domain.GetEpisodesPageUseCase
import com.example.kmp.episodes.presentation.EpisodeListState
import com.example.kmp.episodes.presentation.EpisodeListStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** iOS-only: the bridge consumed by the SwiftUI layer (iosMain). */
@OptIn(ExperimentalCoroutinesApi::class)
class EpisodesBridgeTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun bridgeDeliversStateNavigationAndHostEvents() = runTest(dispatcher) {
        val events = mutableListOf<EpisodesFeatureEvent>()
        val bridge = EpisodeListBridge(EpisodeListStore(GetEpisodesPageUseCase(FakeEpisodeRepository()), RecordingTracker(), dispatcher)) { events += it }
        val states = mutableListOf<EpisodeListState>()
        val opened = mutableListOf<Int>()
        bridge.start(onState = { states += it }, onOpenDetail = { opened += it })
        assertEquals(listOf(11, 12), bridge.state.items.map { it.episodeId })
        bridge.select(11)
        bridge.closeFeature()
        assertEquals(listOf(11), opened)
        assertEquals(listOf<EpisodesFeatureEvent>(EpisodesFeatureEvent.Close), events)
        bridge.close()
        val count = states.size
        bridge.retry() // store closed: no more updates
        assertEquals(count, states.size)
        assertTrue(states.last().items.isNotEmpty())
    }

    @Test
    fun sessionCreatesBridgesAndCloses() {
        val session = EpisodesFeatureSession(EpisodesFeatureConfig(), EpisodesFeatureDependencies(AnalyticsTracker.None, KmpThemeConfig())) {}
        session.listBridge().close()
        session.detailBridge(1).close()
        session.close()
    }
}
