package com.example.kmp.characters

import app.cash.turbine.test
import com.example.kmp.characters.domain.GetCharacterDetailUseCase
import com.example.kmp.characters.presentation.CharacterDetailEffect
import com.example.kmp.characters.presentation.CharacterDetailIntent
import com.example.kmp.characters.presentation.CharacterDetailStore
import com.example.kmp.characters.presentation.UiError
import com.example.kmp.core.network.ApiResult
import com.example.kmp.core.network.DataError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class CharacterDetailStoreTest {
    private val repo = FakeCharacterRepository()
    private val tracker = RecordingTracker()

    @Test
    fun loadErrorRetry() = runTest {
        var fail = true
        repo.detailResult = { if (fail) ApiResult.Failure(DataError.Network) else ApiResult.Success(character(it, "Rick")) }
        val store = CharacterDetailStore(1, GetCharacterDetailUseCase(repo), tracker, StandardTestDispatcher(testScheduler))
        store.dispatch(CharacterDetailIntent.Load); advanceUntilIdle()
        assertEquals(UiError.Network, store.state.value.error)
        fail = false
        store.dispatch(CharacterDetailIntent.Retry); advanceUntilIdle()
        assertEquals("Rick", store.state.value.character?.name)
        assertEquals(listOf("character_detail_viewed"), tracker.names)
        store.close()
    }

    @Test
    fun shareEpisodeAndBackAreEffects() = runTest {
        val store = CharacterDetailStore(7, GetCharacterDetailUseCase(repo), tracker, StandardTestDispatcher(testScheduler))
        store.dispatch(CharacterDetailIntent.Load); advanceUntilIdle()
        store.effects.test {
            store.dispatch(CharacterDetailIntent.ShareClicked)
            store.dispatch(CharacterDetailIntent.EpisodeClicked(28))
            store.dispatch(CharacterDetailIntent.BackClicked)
            advanceUntilIdle()
            assertEquals(CharacterDetailEffect.Share(7, "Character 7"), awaitItem())
            assertEquals(CharacterDetailEffect.OpenEpisode(28), awaitItem())
            assertEquals(CharacterDetailEffect.Back, awaitItem())
        }
        store.close()
    }
}
