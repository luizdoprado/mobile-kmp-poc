package com.example.kmp.characters

import app.cash.turbine.test
import com.example.kmp.characters.domain.GetCharactersPageUseCase
import com.example.kmp.characters.presentation.CharacterListEffect
import com.example.kmp.characters.presentation.CharacterListIntent
import com.example.kmp.characters.presentation.CharacterListMutation
import com.example.kmp.characters.presentation.CharacterListState
import com.example.kmp.characters.presentation.CharacterListStore
import com.example.kmp.characters.presentation.UiError
import com.example.kmp.core.network.ApiResult
import com.example.kmp.core.network.DataError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CharacterListStoreTest {
    private val repo = FakeCharacterRepository()
    private val tracker = RecordingTracker()
    private var store: CharacterListStore? = null

    private fun TestScope.createStore(initialQuery: String = "") =
        CharacterListStore(GetCharactersPageUseCase(repo), tracker, initialQuery, StandardTestDispatcher(testScheduler))
            .also { store = it }

    @AfterTest
    fun tearDown() { store?.close() }

    @Test
    fun startLoadsFirstPageOnce() = runTest {
        val store = createStore()
        store.dispatch(CharacterListIntent.Start)
        store.dispatch(CharacterListIntent.Start)
        advanceUntilIdle()
        val state = store.state.value
        assertEquals(listOf(11, 12), state.items.map { it.id })
        assertEquals(2, state.nextPage)
        assertFalse(state.isLoading)
        assertEquals(listOf(1 to ""), repo.pageCalls)
        assertEquals("characters_list_viewed", tracker.names.first())
    }

    @Test
    fun paginationAppendsUntilEnd() = runTest {
        val store = createStore()
        store.dispatch(CharacterListIntent.Start); advanceUntilIdle()
        store.dispatch(CharacterListIntent.LoadNextPage); advanceUntilIdle()
        store.dispatch(CharacterListIntent.LoadNextPage); advanceUntilIdle()
        store.dispatch(CharacterListIntent.LoadNextPage); advanceUntilIdle() // end reached: ignored
        val state = store.state.value
        assertEquals(listOf(11, 12, 21, 22, 31, 32), state.items.map { it.id })
        assertTrue(state.endReached)
        assertEquals(listOf(1, 2, 3), repo.pageCalls.map { it.first })
    }

    @Test
    fun searchIsDebouncedAndResetsPaging() = runTest {
        val store = createStore()
        store.dispatch(CharacterListIntent.Start); advanceUntilIdle()
        store.dispatch(CharacterListIntent.LoadNextPage); advanceUntilIdle()
        store.dispatch(CharacterListIntent.QueryChanged("ri"))
        advanceTimeBy(100)
        store.dispatch(CharacterListIntent.QueryChanged("rick"))
        advanceUntilIdle()
        assertEquals(listOf(1 to "", 2 to "", 1 to "rick"), repo.pageCalls)
        assertEquals("rick", store.state.value.query)
        assertEquals(listOf(11, 12), store.state.value.items.map { it.id })
        assertEquals(1, tracker.names.count { it == "characters_searched" })
    }

    @Test
    fun emptySearchShowsEmptyState() = runTest {
        repo.pageResult = { _, _ -> ApiResult.Success(com.example.kmp.characters.domain.CharactersPage(emptyList(), null)) }
        val store = createStore(initialQuery = "zzz")
        store.dispatch(CharacterListIntent.Start); advanceUntilIdle()
        assertTrue(store.state.value.isEmpty)
    }

    @Test
    fun errorThenRetrySucceeds() = runTest {
        var fail = true
        val default = repo.pageResult
        repo.pageResult = { p, q -> if (fail) ApiResult.Failure(DataError.Network) else default(p, q) }
        val store = createStore()
        store.dispatch(CharacterListIntent.Start); advanceUntilIdle()
        assertEquals(UiError.Network, store.state.value.error)
        fail = false
        store.dispatch(CharacterListIntent.Retry); advanceUntilIdle()
        assertNull(store.state.value.error)
        assertEquals(2, store.state.value.items.size)
        assertTrue("characters_load_failed" in tracker.names)
    }

    @Test
    fun nextPageErrorKeepsItemsAndCanBeRetried() = runTest {
        val default = repo.pageResult
        var failPage2 = true
        repo.pageResult = { p, q -> if (p == 2 && failPage2) ApiResult.Failure(DataError.Server(500)) else default(p, q) }
        val store = createStore()
        store.dispatch(CharacterListIntent.Start); advanceUntilIdle()
        store.dispatch(CharacterListIntent.LoadNextPage); advanceUntilIdle()
        assertEquals(UiError.Generic, store.state.value.appendError)
        assertEquals(2, store.state.value.items.size)
        failPage2 = false
        store.dispatch(CharacterListIntent.Retry); advanceUntilIdle()
        assertNull(store.state.value.appendError)
        assertEquals(4, store.state.value.items.size)
    }

    @Test
    fun clicksAndCloseBecomeEffects() = runTest {
        val store = createStore()
        store.effects.test {
            store.dispatch(CharacterListIntent.CharacterClicked(42))
            store.dispatch(CharacterListIntent.CloseClicked)
            advanceUntilIdle()
            assertEquals(CharacterListEffect.OpenDetail(42), awaitItem())
            assertEquals(CharacterListEffect.Close, awaitItem())
        }
        assertEquals(mapOf("feature" to "characters", "character_id" to "42"), tracker.events.first { it.name == "character_selected" }.params)
    }
}
