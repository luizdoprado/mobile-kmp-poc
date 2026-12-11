package com.example.kmp.episodes.api

import com.example.kmp.core.mvi.Cancellable
import com.example.kmp.core.mvi.observe
import com.example.kmp.episodes.di.EpisodesGraph
import com.example.kmp.episodes.presentation.EpisodeDetailEffect
import com.example.kmp.episodes.presentation.EpisodeDetailIntent
import com.example.kmp.episodes.presentation.EpisodeDetailState
import com.example.kmp.episodes.presentation.EpisodeDetailStore
import com.example.kmp.episodes.presentation.EpisodeListEffect
import com.example.kmp.episodes.presentation.EpisodeListIntent
import com.example.kmp.episodes.presentation.EpisodeListState
import com.example.kmp.episodes.presentation.EpisodeListStore

/**
 * iOS bridge used by the feature's own SwiftUI layer (EpisodesFeatureUI). Not meant for hosts:
 * hosts use `EpisodesFeatureView`. One session per presented feature; [close] releases the HttpClient.
 *
 * Host-directed effects (close, open character) are translated into [EpisodesFeatureEvent] here,
 * so the mapping is shared Kotlin code, not duplicated in Swift.
 */
@EpisodesUiApi
public class EpisodesFeatureSession(
    public val config: EpisodesFeatureConfig,
    dependencies: EpisodesFeatureDependencies,
    private val onEvent: (EpisodesFeatureEvent) -> Unit,
) {
    private val graph = EpisodesGraph(config, dependencies)

    public val strings: EpisodesStrings get() = config.strings

    public fun listBridge(): EpisodeListBridge = EpisodeListBridge(graph.listStore(), onEvent)

    public fun detailBridge(episodeId: Int): EpisodeDetailBridge = EpisodeDetailBridge(graph.detailStore(episodeId), onEvent)

    /** Called when the feature's root SwiftUI view goes away. */
    public fun close() {
        graph.close()
    }
}

/** Concrete (non-generic) bridge: ObjC export does not keep generics on interfaces. */
@EpisodesUiApi
public class EpisodeListBridge internal constructor(
    private val store: EpisodeListStore,
    private val onEvent: (EpisodesFeatureEvent) -> Unit,
) {
    private var subscription: Cancellable? = null

    public val state: EpisodeListState get() = store.state.value

    /** Starts observing; callbacks run on the main thread. [onOpenDetail] drives native SwiftUI navigation. */
    public fun start(onState: (EpisodeListState) -> Unit, onOpenDetail: (Int) -> Unit) {
        subscription?.cancel()
        subscription = store.observe(
            onState = onState,
            onEffect = { effect ->
                when (effect) {
                    is EpisodeListEffect.OpenDetail -> onOpenDetail(effect.episodeId)
                    EpisodeListEffect.Close -> onEvent(EpisodesFeatureEvent.Close)
                }
            },
        )
        store.dispatch(EpisodeListIntent.Start)
    }

    public fun loadNextPage(): Unit = store.dispatch(EpisodeListIntent.LoadNextPage)
    public fun retry(): Unit = store.dispatch(EpisodeListIntent.Retry)
    public fun select(episodeId: Int): Unit = store.dispatch(EpisodeListIntent.EpisodeClicked(episodeId))
    public fun closeFeature(): Unit = store.dispatch(EpisodeListIntent.CloseClicked)

    public fun close() {
        subscription?.cancel()
        store.close()
    }
}

@EpisodesUiApi
public class EpisodeDetailBridge internal constructor(
    private val store: EpisodeDetailStore,
    private val onEvent: (EpisodesFeatureEvent) -> Unit,
) {
    private var subscription: Cancellable? = null

    public val state: EpisodeDetailState get() = store.state.value

    public fun start(onState: (EpisodeDetailState) -> Unit) {
        subscription?.cancel()
        subscription = store.observe(
            onState = onState,
            onEffect = { effect ->
                when (effect) {
                    is EpisodeDetailEffect.OpenCharacter -> onEvent(EpisodesFeatureEvent.OpenCharacter(effect.characterId))
                }
            },
        )
        store.dispatch(EpisodeDetailIntent.Load)
    }

    public fun retry(): Unit = store.dispatch(EpisodeDetailIntent.Retry)
    public fun selectCharacter(characterId: Int): Unit = store.dispatch(EpisodeDetailIntent.CharacterClicked(characterId))

    public fun close() {
        subscription?.cancel()
        store.close()
    }
}
