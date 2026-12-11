package com.example.mobilepoc.host

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Host navigation keys (Navigation 3). The back stack is a plain list of these keys owned by the host;
 * shared features are just entries in it. Keys are @Serializable so the back stack survives
 * configuration changes and process death.
 */
@Serializable
sealed interface Route : NavKey {
    @Serializable data object Home : Route
    @Serializable data object Settings : Route
    @Serializable data object Profile : Route

    /** Shared KMP feature (Compose Multiplatform UI). */
    @Serializable data object SharedCharacters : Route

    /** Shared KMP feature (native Jetpack Compose UI); 0 = open on the list. */
    @Serializable data class SharedEpisodes(val episodeId: Int = 0) : Route

    // Legacy native implementations (rollback targets).
    @Serializable data object LegacyCharacters : Route
    @Serializable data class LegacyCharacter(val id: Int) : Route
    @Serializable data object LegacyEpisodes : Route
    @Serializable data class LegacyEpisode(val id: Int) : Route

    /** Native screen opened through a host callback from a shared feature. */
    @Serializable data class Share(val characterId: Int, val name: String) : Route
}

/**
 * Feature-toggle routing (the migration seam). Pure function: unit tested.
 * Flipping a flag switches between the legacy native implementation and the shared one
 * without touching the shared feature internals.
 */
object FeatureRouter {
    fun characters(flags: FeatureFlags): Route =
        if (flags.sharedCharacters) Route.SharedCharacters else Route.LegacyCharacters

    fun episodes(flags: FeatureFlags, episodeId: Int? = null): Route = when {
        flags.sharedEpisodes -> Route.SharedEpisodes(episodeId ?: 0)
        episodeId != null -> Route.LegacyEpisode(episodeId)
        else -> Route.LegacyEpisodes
    }
}
