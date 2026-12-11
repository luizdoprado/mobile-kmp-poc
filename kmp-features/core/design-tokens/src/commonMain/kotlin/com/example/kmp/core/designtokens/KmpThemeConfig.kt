package com.example.kmp.core.designtokens

/**
 * Host-provided theme tokens (ADR-0004). Pure Kotlin: no Compose dependency, so native-UI
 * features can map them to Material 3 (Android) or SwiftUI colors (iOS) without pulling
 * Compose Multiplatform into the iOS binary. Colors are ARGB (`0xAARRGGBB`).
 */
public data class KmpThemeConfig(
    public val isDark: Boolean,
    public val primary: Long,
    public val onPrimary: Long,
    public val background: Long,
    public val onBackground: Long,
    public val surface: Long,
    public val onSurface: Long,
    public val surfaceVariant: Long,
    public val onSurfaceVariant: Long,
    public val error: Long,
    public val onError: Long,
    public val cornerRadiusDp: Int,
) {
    /** Default light theme (Swift: `KmpThemeConfig()`). */
    public constructor() : this(
        isDark = false,
        primary = 0xFF00796B, onPrimary = 0xFFFFFFFF,
        background = 0xFFFAFAFA, onBackground = 0xFF1B1B1F,
        surface = 0xFFFFFFFF, onSurface = 0xFF1B1B1F,
        surfaceVariant = 0xFFE7E0EC, onSurfaceVariant = 0xFF49454F,
        error = 0xFFB3261E, onError = 0xFFFFFFFF,
        cornerRadiusDp = 12,
    )

    public companion object {
        public fun light(primary: Long = 0xFF00796B): KmpThemeConfig = KmpThemeConfig().copy(primary = primary)

        public fun dark(primary: Long = 0xFF4DB6AC): KmpThemeConfig = KmpThemeConfig(
            isDark = true,
            primary = primary, onPrimary = 0xFF00201C,
            background = 0xFF121212, onBackground = 0xFFE6E1E5,
            surface = 0xFF1E1E1E, onSurface = 0xFFE6E1E5,
            surfaceVariant = 0xFF49454F, onSurfaceVariant = 0xFFCAC4D0,
            error = 0xFFF2B8B5, onError = 0xFF601410,
            cornerRadiusDp = 12,
        )
    }
}

/** Splits an ARGB color into 0..1 components (handy for SwiftUI `Color(red:green:blue:opacity:)`). */
public data class RgbaComponents(val red: Double, val green: Double, val blue: Double, val alpha: Double)

public fun Long.toRgbaComponents(): RgbaComponents = RgbaComponents(
    red = ((this shr 16) and 0xFF) / 255.0,
    green = ((this shr 8) and 0xFF) / 255.0,
    blue = (this and 0xFF) / 255.0,
    alpha = ((this shr 24) and 0xFF) / 255.0,
)
