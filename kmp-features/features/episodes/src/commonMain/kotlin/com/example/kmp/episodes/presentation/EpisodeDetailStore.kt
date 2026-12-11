package com.example.kmp.episodes.presentation

import com.example.kmp.core.analytics.AnalyticsEvent
import com.example.kmp.core.analytics.AnalyticsTracker
import com.example.kmp.core.mvi.BaseStore
import com.example.kmp.core.network.ApiResult
import com.example.kmp.episodes.api.EpisodesUiApi
import com.example.kmp.episodes.domain.Episode
import com.example.kmp.episodes.domain.GetEpisodeDetailUseCase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@EpisodesUiApi
public data class EpisodeDetailState(
    val episodeId: Int,
    val episode: EpisodeUiModel? = null,
    val isLoading: Boolean = false,
    val error: EpisodesUiError? = null,
)

@EpisodesUiApi
public sealed interface EpisodeDetailIntent {
    public data object Load : EpisodeDetailIntent
    public data object Retry : EpisodeDetailIntent
    public data class CharacterClicked(val characterId: Int) : EpisodeDetailIntent
}

@EpisodesUiApi
public sealed interface EpisodeDetailEffect {
    public data class OpenCharacter(val characterId: Int) : EpisodeDetailEffect
}

internal sealed interface EpisodeDetailMutation {
    data object Loading : EpisodeDetailMutation
    data class Loaded(val episode: Episode) : EpisodeDetailMutation
    data class Failed(val error: EpisodesUiError) : EpisodeDetailMutation
}

internal class EpisodeDetailStore(
    episodeId: Int,
    private val getEpisodeDetail: GetEpisodeDetailUseCase,
    private val analytics: AnalyticsTracker,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) : BaseStore<EpisodeDetailState, EpisodeDetailIntent, EpisodeDetailMutation, EpisodeDetailEffect>(EpisodeDetailState(episodeId), dispatcher) {

    override fun reduce(state: EpisodeDetailState, mutation: EpisodeDetailMutation): EpisodeDetailState = when (mutation) {
        EpisodeDetailMutation.Loading -> state.copy(isLoading = true, error = null)
        is EpisodeDetailMutation.Loaded -> state.copy(isLoading = false, episode = mutation.episode.toUi())
        is EpisodeDetailMutation.Failed -> state.copy(isLoading = false, error = mutation.error)
    }

    override suspend fun process(intent: EpisodeDetailIntent) {
        when (intent) {
            EpisodeDetailIntent.Load, EpisodeDetailIntent.Retry -> launchLatest("load") {
                if (intent == EpisodeDetailIntent.Load) track("episode_detail_viewed")
                mutate(EpisodeDetailMutation.Loading)
                when (val result = getEpisodeDetail(currentState.episodeId)) {
                    is ApiResult.Success -> mutate(EpisodeDetailMutation.Loaded(result.value))
                    is ApiResult.Failure -> mutate(EpisodeDetailMutation.Failed(result.error.toUiError()))
                }
            }
            is EpisodeDetailIntent.CharacterClicked -> {
                track("episode_character_tapped", "character_id" to intent.characterId.toString())
                emitEffect(EpisodeDetailEffect.OpenCharacter(intent.characterId))
            }
        }
    }

    private fun track(name: String, vararg params: Pair<String, String>) = analytics.track(
        AnalyticsEvent(name, mapOf("feature" to "episodes", "episode_id" to currentState.episodeId.toString()) + params),
    )
}
