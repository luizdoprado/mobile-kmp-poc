package com.example.kmp.characters.ui

import androidx.compose.runtime.Composable

/** System back inside the feature (Android). iOS uses the in-feature top bar back button. */
@Composable
internal expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
