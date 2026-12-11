package com.example.kmp.characters.api

import com.example.kmp.core.analytics.AnalyticsTracker
import com.example.kmp.core.analytics.KmpLogger
import com.example.kmp.core.designtokens.KmpThemeConfig

/**
 * Public contract of the Characters feature (ADR-0004). Everything else in this module is internal.
 *
 * Evolution policy: only add parameters with defaults / new event subtypes within a MAJOR version.
 * Hosts must keep an `else` / `default` branch when handling [CharactersFeatureEvent].
 */
public data class CharactersFeatureConfig(
    public val apiBaseUrl: String = DEFAULT_BASE_URL,
    public val initialQuery: String = "",
    public val showCloseButton: Boolean = true,
    public val strings: CharactersStrings = CharactersStrings.English,
) {
    /** Swift-friendly constructor (ObjC export drops default arguments). */
    public constructor() : this(apiBaseUrl = DEFAULT_BASE_URL)

    public companion object {
        public const val DEFAULT_BASE_URL: String = "https://rickandmortyapi.com/api/"
    }
}

public class CharactersFeatureDependencies(
    public val analytics: AnalyticsTracker,
    public val theme: KmpThemeConfig,
    public val logger: KmpLogger,
) {
    public constructor(analytics: AnalyticsTracker, theme: KmpThemeConfig) : this(analytics, theme, KmpLogger.None)
}

/** Events the feature sends to the host. Navigation outside the feature is always the host's decision. */
public sealed interface CharactersFeatureEvent {
    /** The user left the feature from its root screen. */
    public data object Close : CharactersFeatureEvent

    /** Cross-feature navigation request; the host decides which Episodes implementation to open. */
    public data class OpenEpisode(val episodeId: Int) : CharactersFeatureEvent

    /** Asks the host to open its native share screen. */
    public data class OpenNativeShare(val characterId: Int, val characterName: String) : CharactersFeatureEvent
}

/** Localization contract. Hosts may pass their own translations. */
public data class CharactersStrings(
    val title: String,
    val searchPlaceholder: String,
    val emptyResults: String,
    val errorNetwork: String,
    val errorGeneric: String,
    val retry: String,
    val close: String,
    val back: String,
    val share: String,
    val loading: String,
    val episodes: String,
    val species: String,
    val gender: String,
    val origin: String,
    val lastLocation: String,
    val statusAlive: String,
    val statusDead: String,
    val statusUnknown: String,
) {
    public companion object {
        public val English: CharactersStrings = CharactersStrings(
            title = "Characters", searchPlaceholder = "Search by name", emptyResults = "No characters found",
            errorNetwork = "No connection. Check your network and try again.", errorGeneric = "Something went wrong.",
            retry = "Retry", close = "Close", back = "Back", share = "Share", loading = "Loading",
            episodes = "Episodes", species = "Species", gender = "Gender", origin = "Origin", lastLocation = "Last known location",
            statusAlive = "Alive", statusDead = "Dead", statusUnknown = "Unknown",
        )
        public val PortugueseBR: CharactersStrings = CharactersStrings(
            title = "Personagens", searchPlaceholder = "Buscar por nome", emptyResults = "Nenhum personagem encontrado",
            errorNetwork = "Sem conexão. Verifique sua rede e tente novamente.", errorGeneric = "Algo deu errado.",
            retry = "Tentar novamente", close = "Fechar", back = "Voltar", share = "Compartilhar", loading = "Carregando",
            episodes = "Episódios", species = "Espécie", gender = "Gênero", origin = "Origem", lastLocation = "Última localização",
            statusAlive = "Vivo", statusDead = "Morto", statusUnknown = "Desconhecido",
        )
    }
}
