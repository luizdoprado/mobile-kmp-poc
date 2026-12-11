package com.example.mobilepoc.legacy

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Minimal native list with "load more" paging: the pre-migration implementation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> LegacyListScreen(
    title: String,
    onBack: () -> Unit,
    load: suspend (page: Int) -> Pair<List<T>, Boolean>,
    key: (T) -> Int,
    row: @Composable (T) -> Unit,
) {
    val items = remember { mutableStateListOf<T>() }
    var page by remember { mutableIntStateOf(1) }
    var hasMore by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var request by remember { mutableIntStateOf(0) }

    LaunchedEffect(request) {
        loading = true; error = null
        runCatching { load(page) }
            .onSuccess { (newItems, more) -> items.addAll(newItems); hasMore = more; page++ }
            .onFailure { error = it.message ?: "Error" }
        loading = false
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("$title (legacy native)") }, navigationIcon = { TextButton(onClick = onBack) { Text("‹ Back") } })
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            items(items, key = key) { row(it); HorizontalDivider() }
            item {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    when {
                        loading -> CircularProgressIndicator()
                        error != null -> Button(onClick = { request++ }) { Text("Retry ($error)") }
                        hasMore -> Button(onClick = { request++ }) { Text("Load more") }
                    }
                }
            }
        }
    }
}

@Composable
fun LegacyCharactersScreen(onBack: () -> Unit, onOpen: (Int) -> Unit) = LegacyListScreen(
    title = "Characters",
    onBack = onBack,
    load = { page -> LegacyApi.characters(page).let { it.results to (it.info.next != null) } },
    key = { it.id },
) { c ->
    ListItem(
        headlineContent = { Text(c.name) },
        supportingContent = { Text("${c.species} · ${c.status}") },
        modifier = Modifier.clickable { onOpen(c.id) },
    )
}

@Composable
fun LegacyEpisodesScreen(onBack: () -> Unit, onOpen: (Int) -> Unit) = LegacyListScreen(
    title = "Episodes",
    onBack = onBack,
    load = { page -> LegacyApi.episodes(page).let { it.results to (it.info.next != null) } },
    key = { it.id },
) { e ->
    ListItem(
        overlineContent = { Text(e.episode) },
        headlineContent = { Text(e.name) },
        supportingContent = { Text(e.airDate) },
        modifier = Modifier.clickable { onOpen(e.id) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LegacyDetail(title: String, onBack: () -> Unit, load: suspend () -> List<Pair<String, String>>) {
    var rows by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { runCatching { load() }.onSuccess { rows = it }.onFailure { error = it.message } }
    Scaffold(topBar = {
        TopAppBar(title = { Text("$title (legacy native)") }, navigationIcon = { TextButton(onClick = onBack) { Text("‹ Back") } })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                error != null -> Text("Error: $error", color = MaterialTheme.colorScheme.error)
                rows == null -> CircularProgressIndicator()
                else -> rows!!.forEach { (k, v) ->
                    Column { Text(k, style = MaterialTheme.typography.labelMedium); Text(v, style = MaterialTheme.typography.bodyLarge) }
                }
            }
        }
    }
}

@Composable
fun LegacyCharacterDetailScreen(id: Int, onBack: () -> Unit) = LegacyDetail("Character #$id", onBack) {
    LegacyApi.character(id).let { listOf("Name" to it.name, "Species" to it.species, "Status" to it.status) }
}

@Composable
fun LegacyEpisodeDetailScreen(id: Int, onBack: () -> Unit) = LegacyDetail("Episode #$id", onBack) {
    LegacyApi.episode(id).let { listOf("Name" to it.name, "Code" to it.episode, "Air date" to it.airDate) }
}
