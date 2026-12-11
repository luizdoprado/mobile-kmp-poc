package com.example.kmp.characters.api

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.kmp.characters.ui.CharactersRoot

/**
 * Entry point of the Characters feature (Android hosts place it in a NavHost destination;
 * iOS hosts use [CharactersViewController] / the `CharactersFeatureView` Swift wrapper).
 */
@Composable
public fun CharactersFeature(
    config: CharactersFeatureConfig,
    dependencies: CharactersFeatureDependencies,
    onEvent: (CharactersFeatureEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    CharactersRoot(config, dependencies, onEvent, modifier)
}
