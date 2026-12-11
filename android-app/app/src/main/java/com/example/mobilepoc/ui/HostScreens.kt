package com.example.mobilepoc.ui

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.mobilepoc.BuildConfig
import com.example.mobilepoc.host.Accent
import com.example.mobilepoc.host.HostLanguage
import com.example.mobilepoc.host.HostState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(state: HostState, onCharacters: () -> Unit, onEpisodes: () -> Unit, onSettings: () -> Unit, onProfile: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("Home (native Compose)") }) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Incremental KMP adoption", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Each entry opens either the legacy native implementation or the shared KMP feature, depending on the host-controlled toggles in Settings.",
                style = MaterialTheme.typography.bodyMedium,
            )
            EntryCard("Characters", if (state.flags.sharedCharacters) "Shared KMP feature · Compose Multiplatform UI" else "Legacy native implementation", onCharacters)
            EntryCard("Episodes", if (state.flags.sharedEpisodes) "Shared KMP feature · native Jetpack Compose UI over shared MVI" else "Legacy native implementation", onEpisodes)
            EntryCard("Settings", "Feature toggles, theme, language", onSettings)
            EntryCard("Profile", "Analytics forwarded by shared features, library versions", onProfile)
        }
    }
}

@Composable
private fun EntryCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(state: HostState, onBack: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("Settings (native)") }, navigationIcon = { TextButton(onClick = onBack) { Text("‹ Back") } }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Feature toggles (host-controlled)", style = MaterialTheme.typography.titleMedium)
            ToggleRow("Shared Characters (KMP · CMP UI)", state.flags.sharedCharacters) { state.updateFlags(state.flags.copy(sharedCharacters = it)) }
            ToggleRow("Shared Episodes (KMP · native UI)", state.flags.sharedEpisodes) { state.updateFlags(state.flags.copy(sharedEpisodes = it)) }
            HorizontalDivider()
            Text("Theme passed to shared features", style = MaterialTheme.typography.titleMedium)
            ToggleRow("Dark theme", state.darkTheme, state::updateDarkTheme)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Accent.entries.forEach { FilterChip(selected = state.accent == it, onClick = { state.updateAccent(it) }, label = { Text(it.label) }) }
            }
            HorizontalDivider()
            Text("Language passed to shared features", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.language == HostLanguage.English, onClick = { state.updateLanguage(HostLanguage.English) }, label = { Text("English") })
                FilterChip(selected = state.language == HostLanguage.PortugueseBR, onClick = { state.updateLanguage(HostLanguage.PortugueseBR) }, label = { Text("Português") })
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(state: HostState, onBack: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("Profile (native)") }, navigationIcon = { TextButton(onClick = onBack) { Text("‹ Back") } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Morty Smith", style = MaterialTheme.typography.headlineSmall)
                    Text("kmp-features artifacts: ${BuildConfig.KMP_FEATURES_VERSION}")
                    Text("Analytics forwarded by shared features (${state.analytics.events.size}):", style = MaterialTheme.typography.titleMedium)
                }
            }
            items(state.analytics.events) { e ->
                ListItem(headlineContent = { Text(e.name) }, supportingContent = { Text(e.params.toString()) })
            }
        }
    }
}

/** Native screen opened through a host callback from the shared Characters feature. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NativeShareScreen(characterId: Int, name: String, onBack: () -> Unit) {
    val context = LocalContext.current
    Scaffold(topBar = { TopAppBar(title = { Text("Share (native)") }, navigationIcon = { TextButton(onClick = onBack) { Text("‹ Back") } }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Opened by the host after the shared feature emitted OpenNativeShare.", style = MaterialTheme.typography.bodyMedium)
            Text(name, style = MaterialTheme.typography.headlineSmall)
            Text("Character #$characterId")
            Button(onClick = {
                val intent = Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, "Check out $name: https://rickandmortyapi.com/api/character/$characterId")
                context.startActivity(Intent.createChooser(intent, "Share character"))
            }) { Text("Share with Android") }
        }
    }
}
