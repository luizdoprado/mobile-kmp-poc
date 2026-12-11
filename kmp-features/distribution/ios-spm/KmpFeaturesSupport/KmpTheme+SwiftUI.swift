import SwiftUI
import KmpFeatures

/// Shared Swift helpers for the feature UI targets (no feature logic).
public extension Color {
    /// ARGB `0xAARRGGBB`, as used by `KmpThemeConfig`.
    init(argb: Int64) {
        let value = UInt64(bitPattern: argb)
        self.init(
            .sRGB,
            red: Double((value >> 16) & 0xFF) / 255,
            green: Double((value >> 8) & 0xFF) / 255,
            blue: Double(value & 0xFF) / 255,
            opacity: Double((value >> 24) & 0xFF) / 255
        )
    }
}

/// SwiftUI view of the host-provided design tokens.
public struct KmpPalette {
    public let primary: Color
    public let onPrimary: Color
    public let background: Color
    public let onBackground: Color
    public let surface: Color
    public let onSurfaceVariant: Color
    public let error: Color
    public let cornerRadius: CGFloat
    public let colorScheme: ColorScheme

    public init(_ config: KmpThemeConfig) {
        primary = Color(argb: config.primary)
        onPrimary = Color(argb: config.onPrimary)
        background = Color(argb: config.background)
        onBackground = Color(argb: config.onBackground)
        surface = Color(argb: config.surface)
        onSurfaceVariant = Color(argb: config.onSurfaceVariant)
        error = Color(argb: config.error)
        cornerRadius = CGFloat(config.cornerRadiusDp)
        colorScheme = config.isDark ? .dark : .light
    }
}
