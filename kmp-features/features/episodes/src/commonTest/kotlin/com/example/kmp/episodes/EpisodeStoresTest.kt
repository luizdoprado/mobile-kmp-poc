package com.example.kmp.episodes

import app.cash.turbine.test
import com.example.kmp.core.network.ApiResult
import com.example.kmp.core.network.DataError
import com.example.kmp.episodes.domain.GetEpisodeDetailUseCase
import com.example.kmp.episodes.domain.GetEpisodesPageUseCase
import com.example.kmp.episodes.presentation.EpisodeDetailEffect
import com.example.kmp.episodes.presentation.EpisodeDetailIntent
import com.example.kmp.episodes.presentation.EpisodeDetailStore
import com.example.kmp.episodes.presentation.EpisodeListEffect
import com.example.kmp.episodes.presentation.EpisodeListIntent
import com.example.kmp.episodes.presentation.EpisodeListStore
import com.example.kmp.episodes.presentation.EpisodesUiError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class EpisodeStoresTest {
    private val repo = FakeEpisodeRepository()
    private val tracker = RecordingTracker()

    @Test
    fun listLoadsPaginatesAndStopsAtEnd() = runTest {
        val store = EpisodeListStore(GetEpisodesPageUseCase(repo), tracker, StandardTestDispatcher(testScheduler))
        store.dispatch(EpisodeListIntent.Start); advanceUntilIdle()
        store.dispatch(EpisodeListIntent.LoadNextPage); advanceUntilIdle()
        store.dispatch(EpisodeListIntent.LoadNextPage); advanceUntilIdle()
        assertEquals(listOf(11, 12, 21, 22), store.state.value.items.map { it.episodeId })
        assertTrue(store.state.value.endReached)
        assertEquals(listOf(1, 2), repo.pageCalls)
        assertEquals(listOf("episodes_list_viewed"), tracker.names)
        store.close()
    }

    @Test
    fun listErrorThenRetry() = runTest {
        var fail = true
        val default = repo.pageResult
        repo.pageResult = { if (fail) ApiResult.Failure(DataError.Network) else default(it) }
        val store = EpisodeListStore(GetEpisodesPageUseCase(repo), tracker, StandardTestDispatcher(testScheduler))
        store.dispatch(EpisodeListIntent.Start); advanceUntilIdle()
        assertEquals(EpisodesUiError.Network, store.state.value.error)
        fail = false
        store.dispatch(EpisodeListIntent.Retry); advanceUntilIdle()
        assertNull(store.state.value.error)
        assertEquals(2, store.state.value.items.size)
        store.close()
    }

    @Test
    fun listEffects() = runTest {
        val store = EpisodeListStore(GetEpisodesPageUseCase(repo), tracker, StandardTestDispatcher(testScheduler))
        store.effects.test {
            store.dispatch(EpisodeListIntent.EpisodeClicked(5))
            store.dispatch(EpisodeListIntent.CloseClicked)
            advanceUntilIdle()
            assertEquals(EpisodeListEffect.OpenDetail(5), awaitItem())
            assertEquals(EpisodeListEffect.Close, awaitItem())
        }
        store.close()
    }

    @Test
    fun detailLoadsAndEmitsCharacterEffect() = runTest {
        val store = EpisodeDetailStore(3, GetEpisodeDetailUseCase(repo), tracker, StandardTestDispatcher(testScheduler))
        store.dispatch(EpisodeDetailIntent.Load); advanceUntilIdle()
        assertEquals("Episode 3", store.state.value.episode?.name)
        assertEquals(2, store.state.value.episode?.characterCount)
        store.effects.test {
            store.dispatch(EpisodeDetailIntent.CharacterClicked(1)); advanceUntilIdle()
            assertEquals(EpisodeDetailEffect.OpenCharacter(1), awaitItem())
        }
        assertEquals(listOf("episode_detail_viewed", "episode_character_tapped"), tracker.names)
        store.close()
    }

    @Test
    fun detailErrorThenRetry() = runTest {
        var fail = true
        repo.detailResult = { if (fail) ApiResult.Failure(DataError.Server(500)) else ApiResult.Success(episode(it)) }
        val store = EpisodeDetailStore(3, GetEpisodeDetailUseCase(repo), tracker, StandardTestDispatcher(testScheduler))
        store.dispatch(EpisodeDetailIntent.Load); advanceUntilIdle()
        assertEquals(EpisodesUiError.Generic, store.state.value.error)
        fail = false
        store.dispatch(EpisodeDetailIntent.Retry); advanceUntilIdle()
        assertEquals(3, store.state.value.episode?.episodeId)
        store.close()
    }
}
