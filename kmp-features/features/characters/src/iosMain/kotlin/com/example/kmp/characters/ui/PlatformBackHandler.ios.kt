package com.example.kmp.characters.ui

import androidx.compose.runtime.Composable

@Composable
internal actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // No system back on iOS: the feature's top bar provides back navigation.
}
