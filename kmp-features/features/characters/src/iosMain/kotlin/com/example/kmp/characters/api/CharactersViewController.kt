package com.example.kmp.characters.api

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** iOS entry point: a UIViewController hosting the CMP UI. The ViewModelStore is cleared when it is disposed. */
public fun CharactersViewController(
    config: CharactersFeatureConfig,
    dependencies: CharactersFeatureDependencies,
    onEvent: (CharactersFeatureEvent) -> Unit,
): UIViewController = ComposeUIViewController {
    CharactersFeature(config = config, dependencies = dependencies, onEvent = onEvent)
}
