package com.example.kmp.episodes.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.kmp.core.designtokens.KmpThemeConfig

/** Native (Jetpack Compose) mapping of the shared design tokens. */
@Composable
internal fun EpisodesTheme(config: KmpThemeConfig, content: @Composable () -> Unit) {
    val base = if (config.isDark) darkColorScheme() else lightColorScheme()
    MaterialTheme(
        colorScheme = base.copy(
            primary = Color(config.primary), onPrimary = Color(config.onPrimary),
            background = Color(config.background), onBackground = Color(config.onBackground),
            surface = Color(config.surface), onSurface = Color(config.onSurface),
            surfaceVariant = Color(config.surfaceVariant), onSurfaceVariant = Color(config.onSurfaceVariant),
            error = Color(config.error), onError = Color(config.onError),
        ),
        shapes = Shapes(medium = RoundedCornerShape(config.cornerRadiusDp.dp)),
        content = content,
    )
}
