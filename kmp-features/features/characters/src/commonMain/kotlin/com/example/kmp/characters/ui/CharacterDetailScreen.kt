package com.example.kmp.characters.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import com.example.kmp.characters.api.CharactersFeatureEvent
import com.example.kmp.characters.api.CharactersStrings
import com.example.kmp.characters.di.CharactersGraph
import com.example.kmp.characters.domain.Character
import com.example.kmp.characters.presentation.CharacterDetailEffect
import com.example.kmp.characters.presentation.CharacterDetailIntent
import com.example.kmp.characters.presentation.CharacterDetailStore
import com.example.kmp.core.designsystem.ErrorView
import com.example.kmp.core.designsystem.LoadingView

/** The detail store lives as long as the detail screen is in the composition. */
@Composable
internal fun CharacterDetailRoute(
    characterId: Int,
    graph: CharactersGraph,
    strings: CharactersStrings,
    imageLoader: ImageLoader,
    onBack: () -> Unit,
    onEvent: (CharactersFeatureEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val store = remember(characterId) { graph.detailStore(characterId) }
    DisposableEffect(store) { onDispose { store.close() } }
    val back by rememberUpdatedState(onBack)
    val event by rememberUpdatedState(onEvent)
    LaunchedEffect(store) { store.dispatch(CharacterDetailIntent.Load) }
    LaunchedEffect(store) {
        store.effects.collect { effect ->
            when (effect) {
                CharacterDetailEffect.Back -> back()
                is CharacterDetailEffect.OpenEpisode -> event(CharactersFeatureEvent.OpenEpisode(effect.episodeId))
                is CharacterDetailEffect.Share -> event(CharactersFeatureEvent.OpenNativeShare(effect.id, effect.name))
            }
        }
    }
    CharacterDetailScreen(store, strings, imageLoader, modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CharacterDetailScreen(store: CharacterDetailStore, strings: CharactersStrings, imageLoader: ImageLoader, modifier: Modifier) {
    val state by store.state.collectAsState()
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(state.character?.name ?: "") },
                navigationIcon = { TextButton(onClick = { store.dispatch(CharacterDetailIntent.BackClicked) }) { Text("‹ ${strings.back}") } },
            )
        },
    ) { padding ->
        val character = state.character
        when {
            state.isLoading -> LoadingView(Modifier.padding(padding), strings.loading)
            state.error != null -> ErrorView(
                message = state.error!!.message(strings),
                retryLabel = strings.retry,
                onRetry = { store.dispatch(CharacterDetailIntent.Retry) },
                modifier = Modifier.padding(padding),
            )
            character != null -> CharacterDetailContent(character, strings, imageLoader, Modifier.padding(padding), store::dispatch)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CharacterDetailContent(
    character: Character,
    strings: CharactersStrings,
    imageLoader: ImageLoader,
    modifier: Modifier,
    dispatch: (CharacterDetailIntent) -> Unit,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AsyncImage(
            model = character.imageUrl,
            imageLoader = imageLoader,
            contentDescription = character.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.large),
        )
        Text(character.name, style = MaterialTheme.typography.headlineSmall)
        StatusLabel(character.status, strings)
        InfoRow(strings.species, character.species)
        InfoRow(strings.gender, character.gender)
        InfoRow(strings.origin, character.originName)
        InfoRow(strings.lastLocation, character.locationName)
        Button(onClick = { dispatch(CharacterDetailIntent.ShareClicked) }, modifier = Modifier.fillMaxWidth()) { Text(strings.share) }
        Text("${strings.episodes} (${character.episodeIds.size})", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            character.episodeIds.forEach { id ->
                AssistChip(onClick = { dispatch(CharacterDetailIntent.EpisodeClicked(id)) }, label = { Text("#$id") })
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
