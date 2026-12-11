package com.example.mobilepoc.host

/** Host navigation routes. Shared features are just destinations owned by the host NavHost. */
object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val PROFILE = "profile"
    const val SHARED_CHARACTERS = "shared/characters"
    const val SHARED_EPISODES = "shared/episodes?episodeId={episodeId}"
    const val LEGACY_CHARACTERS = "legacy/characters"
    const val LEGACY_CHARACTER = "legacy/character/{id}"
    const val LEGACY_EPISODES = "legacy/episodes"
    const val LEGACY_EPISODE = "legacy/episode/{id}"
    const val SHARE = "share/{id}?name={name}"

    fun share(id: Int, name: String) = "share/$id?name=${android.net.Uri.encode(name)}"
    fun legacyCharacter(id: Int) = "legacy/character/$id"
}

/**
 * Feature-toggle routing (the migration seam). Pure function: unit tested.
 * Flipping a flag switches between the legacy native implementation and the shared one
 * without touching the shared feature internals.
 */
object FeatureRouter {
    fun characters(flags: FeatureFlags): String =
        if (flags.sharedCharacters) Routes.SHARED_CHARACTERS else Routes.LEGACY_CHARACTERS

    fun episodes(flags: FeatureFlags, episodeId: Int? = null): String = when {
        flags.sharedEpisodes -> "shared/episodes?episodeId=${episodeId ?: 0}"
        episodeId != null -> "legacy/episode/$episodeId"
        else -> Routes.LEGACY_EPISODES
    }
}
