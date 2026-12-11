package com.example.kmp.characters.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import com.example.kmp.characters.api.CharactersStrings
import com.example.kmp.characters.domain.Character
import com.example.kmp.characters.domain.CharacterStatus
import com.example.kmp.characters.presentation.CharacterListEffect
import com.example.kmp.characters.presentation.CharacterListIntent
import com.example.kmp.characters.presentation.CharacterListStore
import com.example.kmp.characters.presentation.UiError
import com.example.kmp.core.designsystem.EmptyView
import com.example.kmp.core.designsystem.ErrorView
import com.example.kmp.core.designsystem.LoadingView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CharacterListScreen(
    store: CharacterListStore,
    strings: CharactersStrings,
    showCloseButton: Boolean,
    imageLoader: ImageLoader,
    onOpenDetail: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by store.state.collectAsState()
    val openDetail by rememberUpdatedState(onOpenDetail)
    val close by rememberUpdatedState(onClose)

    LaunchedEffect(store) { store.dispatch(CharacterListIntent.Start) }
    LaunchedEffect(store) {
        store.effects.collect { effect ->
            when (effect) {
                is CharacterListEffect.OpenDetail -> openDetail(effect.id)
                CharacterListEffect.Close -> close()
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(strings.title) },
                actions = {
                    if (showCloseButton) {
                        TextButton(onClick = { store.dispatch(CharacterListIntent.CloseClicked) }) { Text(strings.close) }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = { store.dispatch(CharacterListIntent.QueryChanged(it)) },
                placeholder = { Text(strings.searchPlaceholder) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            when {
                state.isLoading -> LoadingView(label = strings.loading)
                state.error != null -> ErrorView(
                    message = state.error!!.message(strings),
                    retryLabel = strings.retry,
                    onRetry = { store.dispatch(CharacterListIntent.Retry) },
                )
                state.isEmpty -> EmptyView(strings.emptyResults)
                else -> CharacterList(
                    items = state.items,
                    isAppending = state.isAppending,
                    appendError = state.appendError,
                    endReached = state.endReached,
                    strings = strings,
                    imageLoader = imageLoader,
                    onClick = { store.dispatch(CharacterListIntent.CharacterClicked(it)) },
                    onLoadMore = { store.dispatch(CharacterListIntent.LoadNextPage) },
                    onRetry = { store.dispatch(CharacterListIntent.Retry) },
                )
            }
        }
    }
}

@Composable
private fun CharacterList(
    items: List<Character>,
    isAppending: Boolean,
    appendError: UiError?,
    endReached: Boolean,
    strings: CharactersStrings,
    imageLoader: ImageLoader,
    onClick: (Int) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    val listState = rememberLazyListState()
    val loadMore by rememberUpdatedState(onLoadMore)
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - 5
        }
    }
    LaunchedEffect(nearEnd, items.size, endReached) {
        if (nearEnd && !endReached) loadMore()
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    ) {
        items(items, key = { it.id }) { character ->
            CharacterRow(character, strings, imageLoader, onClick)
        }
        item(key = "footer") {
            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                when {
                    isAppending -> CircularProgressIndicator(Modifier.size(24.dp))
                    appendError != null -> TextButton(onClick = onRetry) { Text("${appendError.message(strings)}  ${strings.retry}") }
                }
            }
        }
    }
}

@Composable
private fun CharacterRow(character: Character, strings: CharactersStrings, imageLoader: ImageLoader, onClick: (Int) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick(character.id) }
            .semantics(mergeDescendants = true) { contentDescription = "${character.name}, ${character.species}" },
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = character.imageUrl,
                imageLoader = imageLoader,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(64.dp).clip(MaterialTheme.shapes.medium),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(character.name, style = MaterialTheme.typography.titleMedium)
                Text(character.species, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                StatusLabel(character.status, strings)
            }
        }
    }
}

@Composable
internal fun StatusLabel(status: CharacterStatus, strings: CharactersStrings) {
    val (color, label) = when (status) {
        CharacterStatus.Alive -> Color(0xFF43A047) to strings.statusAlive
        CharacterStatus.Dead -> Color(0xFFE53935) to strings.statusDead
        CharacterStatus.Unknown -> Color(0xFF9E9E9E) to strings.statusUnknown
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

internal fun UiError.message(strings: CharactersStrings): String = when (this) {
    UiError.Network -> strings.errorNetwork
    UiError.Generic -> strings.errorGeneric
}
