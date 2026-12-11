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
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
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
import com.example.mobilepoc.host.Routes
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
        val nav = rememberNavController()
        val theme = colors.toKmpTheme(state.darkTheme)
        HostNavHost(nav, state, theme)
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

@Composable
private fun HostNavHost(nav: NavHostController, state: HostState, theme: KmpThemeConfig) {
    NavHost(navController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                state = state,
                onCharacters = { nav.navigate(FeatureRouter.characters(state.flags)) },
                onEpisodes = { nav.navigate(FeatureRouter.episodes(state.flags)) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
                onProfile = { nav.navigate(Routes.PROFILE) },
            )
        }
        composable(Routes.SETTINGS) { SettingsScreen(state) { nav.popBackStack() } }
        composable(Routes.PROFILE) { ProfileScreen(state) { nav.popBackStack() } }

        // ---- Shared feature: Characters (Compose Multiplatform UI) ----
        composable(Routes.SHARED_CHARACTERS) {
            val dependencies = remember(theme) { CharactersFeatureDependencies(state.analytics, theme, state.analytics) }
            CharactersFeature(
                config = CharactersFeatureConfig(
                    strings = if (state.language == HostLanguage.PortugueseBR) CharactersStrings.PortugueseBR else CharactersStrings.English,
                ),
                dependencies = dependencies,
                onEvent = { event ->
                    when (event) {
                        CharactersFeatureEvent.Close -> nav.popBackStack()
                        is CharactersFeatureEvent.OpenEpisode -> nav.navigate(FeatureRouter.episodes(state.flags, event.episodeId))
                        is CharactersFeatureEvent.OpenNativeShare -> nav.navigate(Routes.share(event.characterId, event.characterName))
                        else -> Unit // forward compatibility: new events are MINOR changes (ADR-0008)
                    }
                },
            )
        }

        // ---- Shared feature: Episodes (native Jetpack Compose UI over shared MVI) ----
        composable(
            Routes.SHARED_EPISODES,
            arguments = listOf(navArgument("episodeId") { type = NavType.IntType; defaultValue = 0 }),
        ) { entry ->
            val episodeId = entry.arguments?.getInt("episodeId") ?: 0
            val dependencies = remember(theme) { EpisodesFeatureDependencies(state.analytics, theme, state.analytics) }
            EpisodesFeature(
                config = EpisodesFeatureConfig(
                    initialEpisodeId = episodeId,
                    strings = if (state.language == HostLanguage.PortugueseBR) EpisodesStrings.PortugueseBR else EpisodesStrings.English,
                ),
                dependencies = dependencies,
                onEvent = { event ->
                    when (event) {
                        EpisodesFeatureEvent.Close -> nav.popBackStack()
                        // Host decides: the shared Characters feature has no deep link, so open the native detail.
                        is EpisodesFeatureEvent.OpenCharacter -> nav.navigate(Routes.legacyCharacter(event.characterId))
                        else -> Unit
                    }
                },
            )
        }

        // ---- Legacy native implementations (rollback targets) ----
        composable(Routes.LEGACY_CHARACTERS) {
            LegacyCharactersScreen(onBack = { nav.popBackStack() }, onOpen = { nav.navigate(Routes.legacyCharacter(it)) })
        }
        composable(Routes.LEGACY_CHARACTER, arguments = listOf(navArgument("id") { type = NavType.IntType })) {
            LegacyCharacterDetailScreen(it.arguments!!.getInt("id")) { nav.popBackStack() }
        }
        composable(Routes.LEGACY_EPISODES) {
            LegacyEpisodesScreen(onBack = { nav.popBackStack() }, onOpen = { nav.navigate("legacy/episode/$it") })
        }
        composable(Routes.LEGACY_EPISODE, arguments = listOf(navArgument("id") { type = NavType.IntType })) {
            LegacyEpisodeDetailScreen(it.arguments!!.getInt("id")) { nav.popBackStack() }
        }

        // ---- Native screen opened through a shared-feature callback ----
        composable(
            Routes.SHARE,
            arguments = listOf(navArgument("id") { type = NavType.IntType }, navArgument("name") { type = NavType.StringType; defaultValue = "" }),
        ) {
            NativeShareScreen(it.arguments!!.getInt("id"), it.arguments!!.getString("name").orEmpty()) { nav.popBackStack() }
        }
    }
}
