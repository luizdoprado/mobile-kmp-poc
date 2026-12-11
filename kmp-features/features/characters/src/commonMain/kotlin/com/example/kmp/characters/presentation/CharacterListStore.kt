package com.example.kmp.characters.presentation

import com.example.kmp.characters.domain.Character
import com.example.kmp.characters.domain.CharactersPage
import com.example.kmp.characters.domain.GetCharactersPageUseCase
import com.example.kmp.core.analytics.AnalyticsEvent
import com.example.kmp.core.analytics.AnalyticsTracker
import com.example.kmp.core.mvi.BaseStore
import com.example.kmp.core.network.ApiResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay

internal data class CharacterListState(
    val query: String = "",
    val items: List<Character> = emptyList(),
    val nextPage: Int? = 1,
    val isLoading: Boolean = false,
    val isAppending: Boolean = false,
    val error: UiError? = null,
    val appendError: UiError? = null,
) {
    val endReached: Boolean get() = nextPage == null
    val isEmpty: Boolean get() = !isLoading && error == null && items.isEmpty() && endReached
}

internal sealed interface CharacterListIntent {
    data object Start : CharacterListIntent
    data class QueryChanged(val query: String) : CharacterListIntent
    data object LoadNextPage : CharacterListIntent
    data object Retry : CharacterListIntent
    data class CharacterClicked(val id: Int) : CharacterListIntent
    data object CloseClicked : CharacterListIntent
}

internal sealed interface CharacterListMutation {
    data class QueryUpdated(val query: String) : CharacterListMutation
    data object FirstPageLoading : CharacterListMutation
    data object NextPageLoading : CharacterListMutation
    data class PageLoaded(val page: CharactersPage, val replace: Boolean) : CharacterListMutation
    data class FirstPageFailed(val error: UiError) : CharacterListMutation
    data class NextPageFailed(val error: UiError) : CharacterListMutation
}

internal sealed interface CharacterListEffect {
    data class OpenDetail(val id: Int) : CharacterListEffect
    data object Close : CharacterListEffect
}

internal class CharacterListStore(
    private val getCharactersPage: GetCharactersPageUseCase,
    private val analytics: AnalyticsTracker,
    initialQuery: String = "",
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val searchDebounceMillis: Long = 350,
) : BaseStore<CharacterListState, CharacterListIntent, CharacterListMutation, CharacterListEffect>(
    CharacterListState(query = initialQuery),
    dispatcher,
) {
    private var started = false

    override fun reduce(state: CharacterListState, mutation: CharacterListMutation): CharacterListState = when (mutation) {
        is CharacterListMutation.QueryUpdated -> state.copy(query = mutation.query)
        CharacterListMutation.FirstPageLoading -> state.copy(isLoading = true, error = null, appendError = null, items = emptyList(), nextPage = 1)
        CharacterListMutation.NextPageLoading -> state.copy(isAppending = true, appendError = null)
        is CharacterListMutation.PageLoaded -> state.copy(
            items = if (mutation.replace) mutation.page.items else state.items + mutation.page.items,
            nextPage = mutation.page.nextPage,
            isLoading = false,
            isAppending = false,
        )
        is CharacterListMutation.FirstPageFailed -> state.copy(isLoading = false, error = mutation.error)
        is CharacterListMutation.NextPageFailed -> state.copy(isAppending = false, appendError = mutation.error)
    }

    override suspend fun process(intent: CharacterListIntent) {
        when (intent) {
            CharacterListIntent.Start -> if (!started) {
                started = true
                track("characters_list_viewed")
                loadFirstPage(debounce = false)
            }
            is CharacterListIntent.QueryChanged -> if (intent.query != currentState.query) {
                mutate(CharacterListMutation.QueryUpdated(intent.query))
                loadFirstPage(debounce = true)
            }
            CharacterListIntent.LoadNextPage -> loadNextPage()
            CharacterListIntent.Retry -> if (currentState.error != null) loadFirstPage(debounce = false) else loadNextPage()
            is CharacterListIntent.CharacterClicked -> {
                track("character_selected", "character_id" to intent.id.toString())
                emitEffect(CharacterListEffect.OpenDetail(intent.id))
            }
            CharacterListIntent.CloseClicked -> {
                track("feature_closed")
                emitEffect(CharacterListEffect.Close)
            }
        }
    }

    private fun loadFirstPage(debounce: Boolean) {
        launchLatest(LOAD_KEY) {
            if (debounce) delay(searchDebounceMillis)
            val query = currentState.query
            if (debounce) track("characters_searched", "query" to query)
            mutate(CharacterListMutation.FirstPageLoading)
            when (val result = getCharactersPage(page = 1, query = query)) {
                is ApiResult.Success -> mutate(CharacterListMutation.PageLoaded(result.value, replace = true))
                is ApiResult.Failure -> {
                    track("characters_load_failed", "error" to result.error.toString())
                    mutate(CharacterListMutation.FirstPageFailed(result.error.toUiError()))
                }
            }
        }
    }

    private fun loadNextPage() {
        val state = currentState
        val page = state.nextPage ?: return
        if (state.isLoading || state.isAppending || state.error != null || isRunning(LOAD_KEY)) return
        launchLatest(LOAD_KEY) {
            mutate(CharacterListMutation.NextPageLoading)
            when (val result = getCharactersPage(page = page, query = state.query)) {
                is ApiResult.Success -> mutate(CharacterListMutation.PageLoaded(result.value, replace = false))
                is ApiResult.Failure -> mutate(CharacterListMutation.NextPageFailed(result.error.toUiError()))
            }
        }
    }

    private fun track(name: String, vararg params: Pair<String, String>) {
        analytics.track(AnalyticsEvent(name, mapOf("feature" to "characters") + params))
    }

    private companion object {
        const val LOAD_KEY = "load"
    }
}
