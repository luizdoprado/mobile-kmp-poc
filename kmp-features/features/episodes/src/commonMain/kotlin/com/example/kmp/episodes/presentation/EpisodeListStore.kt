package com.example.kmp.episodes.presentation

import com.example.kmp.core.analytics.AnalyticsEvent
import com.example.kmp.core.analytics.AnalyticsTracker
import com.example.kmp.core.mvi.BaseStore
import com.example.kmp.core.network.ApiResult
import com.example.kmp.episodes.api.EpisodesUiApi
import com.example.kmp.episodes.domain.EpisodesPage
import com.example.kmp.episodes.domain.GetEpisodesPageUseCase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@EpisodesUiApi
public data class EpisodeListState(
    val items: List<EpisodeUiModel> = emptyList(),
    val nextPage: Int? = 1,
    val isLoading: Boolean = false,
    val isAppending: Boolean = false,
    val error: EpisodesUiError? = null,
    val appendError: EpisodesUiError? = null,
) {
    val endReached: Boolean get() = nextPage == null
    val isEmpty: Boolean get() = !isLoading && error == null && items.isEmpty() && endReached
}

@EpisodesUiApi
public sealed interface EpisodeListIntent {
    public data object Start : EpisodeListIntent
    public data object LoadNextPage : EpisodeListIntent
    public data object Retry : EpisodeListIntent
    public data class EpisodeClicked(val episodeId: Int) : EpisodeListIntent
    public data object CloseClicked : EpisodeListIntent
}

@EpisodesUiApi
public sealed interface EpisodeListEffect {
    public data class OpenDetail(val episodeId: Int) : EpisodeListEffect
    public data object Close : EpisodeListEffect
}

internal sealed interface EpisodeListMutation {
    data object FirstPageLoading : EpisodeListMutation
    data object NextPageLoading : EpisodeListMutation
    data class PageLoaded(val page: EpisodesPage) : EpisodeListMutation
    data class FirstPageFailed(val error: EpisodesUiError) : EpisodeListMutation
    data class NextPageFailed(val error: EpisodesUiError) : EpisodeListMutation
}

internal class EpisodeListStore(
    private val getEpisodesPage: GetEpisodesPageUseCase,
    private val analytics: AnalyticsTracker,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) : BaseStore<EpisodeListState, EpisodeListIntent, EpisodeListMutation, EpisodeListEffect>(EpisodeListState(), dispatcher) {

    private var started = false

    override fun reduce(state: EpisodeListState, mutation: EpisodeListMutation): EpisodeListState = when (mutation) {
        EpisodeListMutation.FirstPageLoading -> state.copy(isLoading = true, error = null, appendError = null, items = emptyList(), nextPage = 1)
        EpisodeListMutation.NextPageLoading -> state.copy(isAppending = true, appendError = null)
        is EpisodeListMutation.PageLoaded -> state.copy(
            items = state.items + mutation.page.items.map { it.toUi() },
            nextPage = mutation.page.nextPage,
            isLoading = false,
            isAppending = false,
        )
        is EpisodeListMutation.FirstPageFailed -> state.copy(isLoading = false, error = mutation.error)
        is EpisodeListMutation.NextPageFailed -> state.copy(isAppending = false, appendError = mutation.error)
    }

    override suspend fun process(intent: EpisodeListIntent) {
        when (intent) {
            EpisodeListIntent.Start -> if (!started) {
                started = true
                track("episodes_list_viewed")
                loadFirstPage()
            }
            EpisodeListIntent.LoadNextPage -> loadNextPage()
            EpisodeListIntent.Retry -> if (currentState.error != null) loadFirstPage() else loadNextPage()
            is EpisodeListIntent.EpisodeClicked -> {
                track("episode_selected", "episode_id" to intent.episodeId.toString())
                emitEffect(EpisodeListEffect.OpenDetail(intent.episodeId))
            }
            EpisodeListIntent.CloseClicked -> {
                track("feature_closed")
                emitEffect(EpisodeListEffect.Close)
            }
        }
    }

    private fun loadFirstPage() = launchLatest(LOAD) {
        mutate(EpisodeListMutation.FirstPageLoading)
        when (val result = getEpisodesPage(1)) {
            is ApiResult.Success -> mutate(EpisodeListMutation.PageLoaded(result.value))
            is ApiResult.Failure -> mutate(EpisodeListMutation.FirstPageFailed(result.error.toUiError()))
        }
    }

    private fun loadNextPage() {
        val state = currentState
        val page = state.nextPage ?: return
        if (state.isLoading || state.isAppending || state.error != null || isRunning(LOAD)) return
        launchLatest(LOAD) {
            mutate(EpisodeListMutation.NextPageLoading)
            when (val result = getEpisodesPage(page)) {
                is ApiResult.Success -> mutate(EpisodeListMutation.PageLoaded(result.value))
                is ApiResult.Failure -> mutate(EpisodeListMutation.NextPageFailed(result.error.toUiError()))
            }
        }
    }

    private fun track(name: String, vararg params: Pair<String, String>) =
        analytics.track(AnalyticsEvent(name, mapOf("feature" to "episodes") + params))

    private companion object {
        const val LOAD = "load"
    }
}
