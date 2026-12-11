package com.example.kmp.characters.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.ImageLoader
import coil3.compose.LocalPlatformContext
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import com.example.kmp.characters.api.CharactersFeatureConfig
import com.example.kmp.characters.api.CharactersFeatureDependencies
import com.example.kmp.characters.api.CharactersFeatureEvent
import com.example.kmp.characters.di.CharactersGraph
import com.example.kmp.core.designsystem.KmpTheme

/** Feature-scoped ViewModel: owns the graph (HttpClient) and the list store. */
internal class CharactersFeatureViewModel(val graph: CharactersGraph) : ViewModel() {
    val listStore = graph.listStore()

    /** Internal back stack: lives in the ViewModel so it survives while the host navigates away (e.g. native Share). */
    val backStack = mutableStateListOf<CharactersScreen>(CharactersScreen.List)

    override fun onCleared() {
        graph.dependencies.logger.debug("Characters", "feature scope cleared")
        listStore.close()
        graph.close()
    }
}

internal sealed interface CharactersScreen {
    data object List : CharactersScreen
    data class Detail(val id: Int) : CharactersScreen
}

@Composable
internal fun CharactersRoot(
    config: CharactersFeatureConfig,
    dependencies: CharactersFeatureDependencies,
    onEvent: (CharactersFeatureEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = viewModel { CharactersFeatureViewModel(CharactersGraph(config, dependencies)) }
    val currentOnEvent by rememberUpdatedState(onEvent)

    val platformContext = LocalPlatformContext.current
    val imageLoader = remember(viewModel) {
        ImageLoader.Builder(platformContext)
            .components { add(KtorNetworkFetcherFactory(httpClient = { viewModel.graph.httpClient })) }
            .crossfade(true)
            .build()
    }
    DisposableEffect(imageLoader) { onDispose { imageLoader.shutdown() } }

    // Internal navigation: a state-driven back stack owned by the feature (ADR-0004).
    val backStack = viewModel.backStack
    PlatformBackHandler(enabled = backStack.size > 1) { backStack.removeAt(backStack.lastIndex) }

    KmpTheme(dependencies.theme) {
        when (val screen = backStack.last()) {
            CharactersScreen.List -> CharacterListScreen(
                store = viewModel.listStore,
                strings = config.strings,
                showCloseButton = config.showCloseButton,
                imageLoader = imageLoader,
                onOpenDetail = { backStack.add(CharactersScreen.Detail(it)) },
                onClose = { currentOnEvent(CharactersFeatureEvent.Close) },
                modifier = modifier,
            )
            is CharactersScreen.Detail -> key(screen.id) {
                CharacterDetailRoute(
                    characterId = screen.id,
                    graph = viewModel.graph,
                    strings = config.strings,
                    imageLoader = imageLoader,
                    onBack = { backStack.removeAt(backStack.lastIndex) },
                    onEvent = { currentOnEvent(it) },
                    modifier = modifier,
                )
            }
        }
    }
}
