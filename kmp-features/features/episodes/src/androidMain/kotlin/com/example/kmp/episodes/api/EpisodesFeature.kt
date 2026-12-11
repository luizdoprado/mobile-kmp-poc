package com.example.kmp.episodes.api

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.kmp.episodes.ui.EpisodesRoot

/**
 * Android entry point. Same shape as every CMP feature's entry point (ADR-0011),
 * but implemented with native Jetpack Compose in androidMain.
 */
@Composable
public fun EpisodesFeature(
    config: EpisodesFeatureConfig,
    dependencies: EpisodesFeatureDependencies,
    onEvent: (EpisodesFeatureEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    EpisodesRoot(config, dependencies, onEvent, modifier)
}
