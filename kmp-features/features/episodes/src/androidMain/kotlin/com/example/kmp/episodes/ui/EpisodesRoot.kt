package com.example.kmp.episodes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kmp.episodes.api.EpisodesFeatureConfig
import com.example.kmp.episodes.api.EpisodesFeatureDependencies
import com.example.kmp.episodes.api.EpisodesFeatureEvent
import com.example.kmp.episodes.api.EpisodesStrings
import com.example.kmp.episodes.di.EpisodesGraph
import com.example.kmp.episodes.presentation.EpisodeDetailEffect
import com.example.kmp.episodes.presentation.EpisodeDetailIntent
import com.example.kmp.episodes.presentation.EpisodeDetailStore
import com.example.kmp.episodes.presentation.EpisodeListEffect
import com.example.kmp.episodes.presentation.EpisodeListIntent
import com.example.kmp.episodes.presentation.EpisodeListStore
import com.example.kmp.episodes.presentation.EpisodeUiModel
import com.example.kmp.episodes.presentation.EpisodesUiError

internal class EpisodesFeatureViewModel(val graph: EpisodesGraph) : ViewModel() {
    val listStore = graph.listStore()

    /** Internal back stack: lives in the ViewModel so it survives while the host navigates away. */
    val backStack = mutableStateListOf<Screen>().apply {
        val initial = graph.config.initialEpisodeId
        if (initial > 0) add(Screen.Detail(initial)) else add(Screen.List)
    }
    override fun onCleared() {
        listStore.close()
        graph.close()
    }
}

internal sealed interface Screen {
    data object List : Screen
    data class Detail(val id: Int) : Screen
}

@Composable
internal fun EpisodesRoot(
    config: EpisodesFeatureConfig,
    dependencies: EpisodesFeatureDependencies,
    onEvent: (EpisodesFeatureEvent) -> Unit,
    modifier: Modifier,
) {
    val vm = viewModel { EpisodesFeatureViewModel(EpisodesGraph(config, dependencies)) }
    val event by rememberUpdatedState(onEvent)
    val backStack = vm.backStack
    fun back() = if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) else event(EpisodesFeatureEvent.Close)
    BackHandler(enabled = backStack.size > 1) { back() }

    EpisodesTheme(dependencies.theme) {
        when (val screen = backStack.last()) {
            Screen.List -> EpisodeListScreen(
                store = vm.listStore,
                strings = config.strings,
                showClose = config.showCloseButton,
                onOpenDetail = { backStack.add(Screen.Detail(it)) },
                onClose = { event(EpisodesFeatureEvent.Close) },
                modifier = modifier,
            )
            is Screen.Detail -> key(screen.id) {
                val store = remember { vm.graph.detailStore(screen.id) }
                DisposableEffect(store) { onDispose { store.close() } }
                EpisodeDetailScreen(store, config.strings, onBack = { back() }, onEvent = { event(it) }, modifier = modifier)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EpisodeListScreen(
    store: EpisodeListStore,
    strings: EpisodesStrings,
    showClose: Boolean,
    onOpenDetail: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier,
) {
    val state by store.state.collectAsState()
    val open by rememberUpdatedState(onOpenDetail)
    val close by rememberUpdatedState(onClose)
    LaunchedEffect(store) { store.dispatch(EpisodeListIntent.Start) }
    LaunchedEffect(store) {
        store.effects.collect {
            when (it) {
                is EpisodeListEffect.OpenDetail -> open(it.episodeId)
                EpisodeListEffect.Close -> close()
            }
        }
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(strings.title) },
                actions = { if (showClose) TextButton(onClick = { store.dispatch(EpisodeListIntent.CloseClicked) }) { Text(strings.close) } },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.error != null -> ErrorContent(state.error!!, strings) { store.dispatch(EpisodeListIntent.Retry) }
                state.isEmpty -> Text(strings.emptyResults, Modifier.align(Alignment.Center))
                else -> {
                    val listState = rememberLazyListState()
                    val nearEnd by remember {
                        derivedStateOf { (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= listState.layoutInfo.totalItemsCount - 5 }
                    }
                    LaunchedEffect(nearEnd, state.items.size) { if (nearEnd && !state.endReached) store.dispatch(EpisodeListIntent.LoadNextPage) }
                    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 16.dp)) {
                        items(state.items, key = { it.episodeId }) { episode ->
                            ListItem(
                                headlineContent = { Text(episode.name) },
                                overlineContent = { Text(episode.code) },
                                supportingContent = { Text("${episode.airDate} · ${episode.characterCount} ${strings.characters.lowercase()}") },
                                modifier = Modifier.clickable { store.dispatch(EpisodeListIntent.EpisodeClicked(episode.episodeId)) },
                            )
                            HorizontalDivider()
                        }
                        item {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                when {
                                    state.isAppending -> CircularProgressIndicator(Modifier.size(24.dp))
                                    state.appendError != null -> TextButton(onClick = { store.dispatch(EpisodeListIntent.Retry) }) { Text(strings.retry) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EpisodeDetailScreen(
    store: EpisodeDetailStore,
    strings: EpisodesStrings,
    onBack: () -> Unit,
    onEvent: (EpisodesFeatureEvent) -> Unit,
    modifier: Modifier,
) {
    val state by store.state.collectAsState()
    val event by rememberUpdatedState(onEvent)
    LaunchedEffect(store) { store.dispatch(EpisodeDetailIntent.Load) }
    LaunchedEffect(store) {
        store.effects.collect {
            when (it) {
                is EpisodeDetailEffect.OpenCharacter -> event(EpisodesFeatureEvent.OpenCharacter(it.characterId))
            }
        }
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(state.episode?.code ?: "") },
                navigationIcon = { TextButton(onClick = onBack) { Text("‹ ${strings.back}") } },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val episode: EpisodeUiModel? = state.episode
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.error != null -> ErrorContent(state.error!!, strings) { store.dispatch(EpisodeDetailIntent.Retry) }
                episode != null -> Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(episode.name, style = MaterialTheme.typography.headlineSmall)
                    Text("${strings.airDate}: ${episode.airDate}", style = MaterialTheme.typography.bodyLarge)
                    Text("${strings.characters} (${episode.characterCount})", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        episode.characterIds.forEach { id ->
                            AssistChip(onClick = { store.dispatch(EpisodeDetailIntent.CharacterClicked(id)) }, label = { Text("#$id") })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorContent(error: EpisodesUiError, strings: EpisodesStrings, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(if (error == EpisodesUiError.Network) strings.errorNetwork else strings.errorGeneric, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error)
        Button(onClick = onRetry) { Text(strings.retry) }
    }
}
