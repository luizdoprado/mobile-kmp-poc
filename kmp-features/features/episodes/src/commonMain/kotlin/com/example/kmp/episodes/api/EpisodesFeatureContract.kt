package com.example.kmp.episodes.api

import com.example.kmp.core.analytics.AnalyticsTracker
import com.example.kmp.core.analytics.KmpLogger
import com.example.kmp.core.designtokens.KmpThemeConfig

/** Public contract of the Episodes feature (ADR-0004). Same shape as every other feature. */
public data class EpisodesFeatureConfig(
    public val apiBaseUrl: String = DEFAULT_BASE_URL,
    /** Opens the feature directly on this episode's detail (`0` = start on the list). */
    public val initialEpisodeId: Int = 0,
    public val showCloseButton: Boolean = true,
    public val strings: EpisodesStrings = EpisodesStrings.English,
) {
    public constructor() : this(apiBaseUrl = DEFAULT_BASE_URL)

    /** Swift helper: same config opening a given episode. */
    public fun openingEpisode(episodeId: Int): EpisodesFeatureConfig = copy(initialEpisodeId = episodeId)

    public companion object {
        public const val DEFAULT_BASE_URL: String = "https://rickandmortyapi.com/api/"
    }
}

public class EpisodesFeatureDependencies(
    public val analytics: AnalyticsTracker,
    public val theme: KmpThemeConfig,
    public val logger: KmpLogger,
) {
    public constructor(analytics: AnalyticsTracker, theme: KmpThemeConfig) : this(analytics, theme, KmpLogger.None)
}

public sealed interface EpisodesFeatureEvent {
    public data object Close : EpisodesFeatureEvent

    /** Cross-feature navigation request; the host decides which Characters implementation to open. */
    public data class OpenCharacter(val characterId: Int) : EpisodesFeatureEvent
}

public data class EpisodesStrings(
    val title: String,
    val loading: String,
    val emptyResults: String,
    val errorNetwork: String,
    val errorGeneric: String,
    val retry: String,
    val close: String,
    val back: String,
    val airDate: String,
    val characters: String,
) {
    public companion object {
        public val English: EpisodesStrings = EpisodesStrings(
            title = "Episodes", loading = "Loading", emptyResults = "No episodes",
            errorNetwork = "No connection. Check your network and try again.", errorGeneric = "Something went wrong.",
            retry = "Retry", close = "Close", back = "Back", airDate = "Air date", characters = "Characters",
        )
        public val PortugueseBR: EpisodesStrings = EpisodesStrings(
            title = "Episódios", loading = "Carregando", emptyResults = "Nenhum episódio",
            errorNetwork = "Sem conexão. Verifique sua rede e tente novamente.", errorGeneric = "Algo deu errado.",
            retry = "Tentar novamente", close = "Fechar", back = "Voltar", airDate = "Data de exibição", characters = "Personagens",
        )
    }
}

/**
 * Presentation API reserved for this feature's own native UIs (Jetpack Compose in androidMain,
 * SwiftUI in the EpisodesFeatureUI Swift target). Hosts must not use it (ADR-0011).
 */
@RequiresOptIn(
    message = "Internal presentation API of the Episodes feature. Hosts integrate EpisodesFeature / EpisodesFeatureView instead.",
    level = RequiresOptIn.Level.ERROR,
)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY, AnnotationTarget.CONSTRUCTOR)
public annotation class EpisodesUiApi
