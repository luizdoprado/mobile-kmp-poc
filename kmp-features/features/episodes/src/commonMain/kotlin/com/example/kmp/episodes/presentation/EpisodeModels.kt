package com.example.kmp.episodes.presentation

import com.example.kmp.core.network.DataError
import com.example.kmp.episodes.api.EpisodesUiApi
import com.example.kmp.episodes.domain.Episode

/** UI model rendered by both native UIs (Jetpack Compose and SwiftUI). */
@EpisodesUiApi
public data class EpisodeUiModel(
    val episodeId: Int,
    val name: String,
    val code: String,
    val airDate: String,
    val characterIds: List<Int>,
) {
    val characterCount: Int get() = characterIds.size
}

@EpisodesUiApi
public enum class EpisodesUiError { Network, Generic }

internal fun Episode.toUi() = EpisodeUiModel(id, name, code, airDate, characterIds)

internal fun DataError.toUiError(): EpisodesUiError = if (this == DataError.Network) EpisodesUiError.Network else EpisodesUiError.Generic
