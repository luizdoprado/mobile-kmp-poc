package com.example.kmp.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.kmp.core.designtokens.KmpThemeConfig

/** Maps host-provided tokens to a Material 3 theme for Compose Multiplatform UIs. */
@Composable
public fun KmpTheme(config: KmpThemeConfig, content: @Composable () -> Unit) {
    val base = if (config.isDark) darkColorScheme() else lightColorScheme()
    val colors = base.copy(
        primary = Color(config.primary),
        onPrimary = Color(config.onPrimary),
        background = Color(config.background),
        onBackground = Color(config.onBackground),
        surface = Color(config.surface),
        onSurface = Color(config.onSurface),
        surfaceVariant = Color(config.surfaceVariant),
        onSurfaceVariant = Color(config.onSurfaceVariant),
        error = Color(config.error),
        onError = Color(config.onError),
    )
    val radius = config.cornerRadiusDp.dp
    MaterialTheme(
        colorScheme = colors,
        shapes = Shapes(
            small = RoundedCornerShape(radius / 2),
            medium = RoundedCornerShape(radius),
            large = RoundedCornerShape(radius * 2),
        ),
        content = content,
    )
}
