package com.example.kmp.characters.presentation

import com.example.kmp.characters.domain.Character
import com.example.kmp.characters.domain.GetCharacterDetailUseCase
import com.example.kmp.core.analytics.AnalyticsEvent
import com.example.kmp.core.analytics.AnalyticsTracker
import com.example.kmp.core.mvi.BaseStore
import com.example.kmp.core.network.ApiResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

internal data class CharacterDetailState(
    val characterId: Int,
    val character: Character? = null,
    val isLoading: Boolean = false,
    val error: UiError? = null,
)

internal sealed interface CharacterDetailIntent {
    data object Load : CharacterDetailIntent
    data object Retry : CharacterDetailIntent
    data class EpisodeClicked(val episodeId: Int) : CharacterDetailIntent
    data object ShareClicked : CharacterDetailIntent
    data object BackClicked : CharacterDetailIntent
}

internal sealed interface CharacterDetailMutation {
    data object Loading : CharacterDetailMutation
    data class Loaded(val character: Character) : CharacterDetailMutation
    data class Failed(val error: UiError) : CharacterDetailMutation
}

internal sealed interface CharacterDetailEffect {
    data class OpenEpisode(val episodeId: Int) : CharacterDetailEffect
    data class Share(val id: Int, val name: String) : CharacterDetailEffect
    data object Back : CharacterDetailEffect
}

internal class CharacterDetailStore(
    characterId: Int,
    private val getCharacterDetail: GetCharacterDetailUseCase,
    private val analytics: AnalyticsTracker,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) : BaseStore<CharacterDetailState, CharacterDetailIntent, CharacterDetailMutation, CharacterDetailEffect>(
    CharacterDetailState(characterId),
    dispatcher,
) {
    override fun reduce(state: CharacterDetailState, mutation: CharacterDetailMutation): CharacterDetailState = when (mutation) {
        CharacterDetailMutation.Loading -> state.copy(isLoading = true, error = null)
        is CharacterDetailMutation.Loaded -> state.copy(isLoading = false, character = mutation.character)
        is CharacterDetailMutation.Failed -> state.copy(isLoading = false, error = mutation.error)
    }

    override suspend fun process(intent: CharacterDetailIntent) {
        when (intent) {
            CharacterDetailIntent.Load, CharacterDetailIntent.Retry -> launchLatest("load") {
                if (intent == CharacterDetailIntent.Load) track("character_detail_viewed")
                mutate(CharacterDetailMutation.Loading)
                when (val result = getCharacterDetail(currentState.characterId)) {
                    is ApiResult.Success -> mutate(CharacterDetailMutation.Loaded(result.value))
                    is ApiResult.Failure -> mutate(CharacterDetailMutation.Failed(result.error.toUiError()))
                }
            }
            is CharacterDetailIntent.EpisodeClicked -> {
                track("character_episode_tapped", "episode_id" to intent.episodeId.toString())
                emitEffect(CharacterDetailEffect.OpenEpisode(intent.episodeId))
            }
            CharacterDetailIntent.ShareClicked -> currentState.character?.let {
                track("character_share_tapped")
                emitEffect(CharacterDetailEffect.Share(it.id, it.name))
            }
            CharacterDetailIntent.BackClicked -> emitEffect(CharacterDetailEffect.Back)
        }
    }

    private fun track(name: String, vararg params: Pair<String, String>) {
        analytics.track(
            AnalyticsEvent(name, mapOf("feature" to "characters", "character_id" to currentState.characterId.toString()) + params),
        )
    }
}
