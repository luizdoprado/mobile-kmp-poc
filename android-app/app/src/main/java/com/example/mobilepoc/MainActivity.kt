package com.example.mobilepoc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.kmp.characters.api.CharactersFeature
import com.example.kmp.characters.api.CharactersFeatureConfig
import com.example.kmp.characters.api.CharactersFeatureDependencies
import com.example.kmp.characters.api.CharactersFeatureEvent
import com.example.kmp.characters.api.CharactersStrings
import com.example.kmp.core.designtokens.KmpThemeConfig
import com.example.kmp.episodes.api.EpisodesFeature
import com.example.kmp.episodes.api.EpisodesFeatureConfig
import com.example.kmp.episodes.api.EpisodesFeatureDependencies
import com.example.kmp.episodes.api.EpisodesFeatureEvent
import com.example.kmp.episodes.api.EpisodesStrings
import com.example.mobilepoc.host.FeatureRouter
import com.example.mobilepoc.host.HostLanguage
import com.example.mobilepoc.host.HostState
import com.example.mobilepoc.host.Route
import com.example.mobilepoc.legacy.LegacyCharacterDetailScreen
import com.example.mobilepoc.legacy.LegacyCharactersScreen
import com.example.mobilepoc.legacy.LegacyEpisodeDetailScreen
import com.example.mobilepoc.legacy.LegacyEpisodesScreen
import com.example.mobilepoc.ui.HomeScreen
import com.example.mobilepoc.ui.NativeShareScreen
import com.example.mobilepoc.ui.ProfileScreen
import com.example.mobilepoc.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val hostState = HostState(applicationContext)
        setContent { HostApp(hostState) }
    }
}

@Composable
fun HostApp(state: HostState) {
    val accent = Color(state.accent.argb)
    val colors = if (state.darkTheme) darkColorScheme(primary = accent) else lightColorScheme(primary = accent)
    MaterialTheme(colorScheme = colors) {
        val theme = colors.toKmpTheme(state.darkTheme)
        HostNavHost(state, theme)
    }
}

/** Host design tokens -> shared feature theme contract. */
private fun ColorScheme.toKmpTheme(isDark: Boolean): KmpThemeConfig {
    fun Color.argb(): Long = toArgb().toLong() and 0xFFFFFFFFL
    return KmpThemeConfig(
        isDark = isDark,
        primary = primary.argb(), onPrimary = onPrimary.argb(),
        background = background.argb(), onBackground = onBackground.argb(),
        surface = surface.argb(), onSurface = onSurface.argb(),
        surfaceVariant = surfaceVariant.argb(), onSurfaceVariant = onSurfaceVariant.argb(),
        error = error.argb(), onError = onError.argb(),
        cornerRadiusDp = 12,
    )
}

/**
 * Host navigation with Navigation 3: the host owns the back stack (a list of [Route] keys) and
 * renders it with [NavDisplay]. Shared features are entries like any native screen.
 *
 * Decorators:
 *  - saveable state per entry (scroll positions, text fields survive while the entry is on the stack);
 *  - a ViewModelStore per entry, so a shared feature's ViewModel (and its HttpClient/Stores) lives exactly
 *    as long as its entry and is cleared when the host pops it (Close event or system back).
 */
@Composable
private fun HostNavHost(state: HostState, theme: KmpThemeConfig) {
    val backStack = rememberNavBackStack(Route.Home)
    fun push(route: Route) { backStack.add(route) }
    fun pop() { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

    NavDisplay(
        backStack = backStack,
        onBack = { pop() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Route.Home> {
                HomeScreen(
                    state = state,
                    onCharacters = { push(FeatureRouter.characters(state.flags)) },
                    onEpisodes = { push(FeatureRouter.episodes(state.flags)) },
                    onSettings = { push(Route.Settings) },
                    onProfile = { push(Route.Profile) },
                )
            }
            entry<Route.Settings> { SettingsScreen(state) { pop() } }
            entry<Route.Profile> { ProfileScreen(state) { pop() } }

            // ---- Shared feature: Characters (Compose Multiplatform UI) ----
            entry<Route.SharedCharacters> {
                val dependencies = remember(theme) { CharactersFeatureDependencies(state.analytics, theme, state.analytics) }
                CharactersFeature(
                    config = CharactersFeatureConfig(
                        strings = if (state.language == HostLanguage.PortugueseBR) CharactersStrings.PortugueseBR else CharactersStrings.English,
                    ),
                    dependencies = dependencies,
                    onEvent = { event ->
                        when (event) {
                            CharactersFeatureEvent.Close -> pop()
                            is CharactersFeatureEvent.OpenEpisode -> push(FeatureRouter.episodes(state.flags, event.episodeId))
                            is CharactersFeatureEvent.OpenNativeShare -> push(Route.Share(event.characterId, event.characterName))
                            else -> Unit // forward compatibility: new events are MINOR changes (ADR-0008)
                        }
                    },
                )
            }

            // ---- Shared feature: Episodes (native Jetpack Compose UI over shared MVI) ----
            entry<Route.SharedEpisodes> { key ->
                val dependencies = remember(theme) { EpisodesFeatureDependencies(state.analytics, theme, state.analytics) }
                EpisodesFeature(
                    config = EpisodesFeatureConfig(
                        initialEpisodeId = key.episodeId,
                        strings = if (state.language == HostLanguage.PortugueseBR) EpisodesStrings.PortugueseBR else EpisodesStrings.English,
                    ),
                    dependencies = dependencies,
                    onEvent = { event ->
                        when (event) {
                            EpisodesFeatureEvent.Close -> pop()
                            // Host decides: the shared Characters feature has no deep link, so open the native detail.
                            is EpisodesFeatureEvent.OpenCharacter -> push(Route.LegacyCharacter(event.characterId))
                            else -> Unit
                        }
                    },
                )
            }

            // ---- Legacy native implementations (rollback targets) ----
            entry<Route.LegacyCharacters> {
                LegacyCharactersScreen(onBack = { pop() }, onOpen = { push(Route.LegacyCharacter(it)) })
            }
            entry<Route.LegacyCharacter> { key -> LegacyCharacterDetailScreen(key.id) { pop() } }
            entry<Route.LegacyEpisodes> {
                LegacyEpisodesScreen(onBack = { pop() }, onOpen = { push(Route.LegacyEpisode(it)) })
            }
            entry<Route.LegacyEpisode> { key -> LegacyEpisodeDetailScreen(key.id) { pop() } }

            // ---- Native screen opened through a shared-feature callback ----
            entry<Route.Share> { key -> NativeShareScreen(key.characterId, key.name) { pop() } }
        },
    )
}
