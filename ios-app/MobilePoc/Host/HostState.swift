import SwiftUI
import os
import KmpFeatures

/// Host-owned feature toggles (simulated remote config). Independent from Android's flags.
struct FeatureFlags: Equatable {
    var sharedCharacters: Bool
    var sharedEpisodes: Bool
}

enum Accent: Int, CaseIterable, Identifiable {
    case teal, indigo, orange
    var id: Int { rawValue }
    var argb: Int64 { [0xFF00796B, 0xFF3949AB, 0xFFEF6C00][rawValue] }
    var color: Color { Color(argb: argb) }
    var label: String { ["Teal", "Indigo", "Orange"][rawValue] }
}

@Observable
final class HostState {
    private let defaults = UserDefaults.standard
    let analytics = HostAnalytics()

    var flags: FeatureFlags {
        didSet {
            defaults.set(flags.sharedCharacters, forKey: "flag_shared_characters")
            defaults.set(flags.sharedEpisodes, forKey: "flag_shared_episodes")
            analytics.track(event: AnalyticsEvent(name: "host_flags_changed",
                                                  params: ["characters": "\(flags.sharedCharacters)", "episodes": "\(flags.sharedEpisodes)"]))
        }
    }
    var darkTheme: Bool { didSet { defaults.set(darkTheme, forKey: "dark") } }
    var accent: Accent { didSet { defaults.set(accent.rawValue, forKey: "accent") } }
    var portuguese: Bool { didSet { defaults.set(portuguese, forKey: "pt") } }

    init() {
        defaults.register(defaults: ["flag_shared_characters": true, "flag_shared_episodes": true])
        flags = FeatureFlags(sharedCharacters: defaults.bool(forKey: "flag_shared_characters"),
                             sharedEpisodes: defaults.bool(forKey: "flag_shared_episodes"))
        darkTheme = defaults.bool(forKey: "dark")
        accent = Accent(rawValue: defaults.integer(forKey: "accent")) ?? .teal
        portuguese = defaults.bool(forKey: "pt")
    }

    /// Host design tokens -> shared feature theme contract.
    var kmpTheme: KmpThemeConfig {
        darkTheme ? KmpThemeConfig.companion.dark(primary: accent.argb) : KmpThemeConfig.companion.light(primary: accent.argb)
    }
}

/// Host analytics: implements the shared `AnalyticsTracker` / `KmpLogger` contracts.
@Observable
final class HostAnalytics: AnalyticsTracker, KmpLogger {
    private(set) var events: [AnalyticsEvent] = []
    @ObservationIgnored private let log = Logger(subsystem: "com.example.mobilepoc", category: "analytics")

    func track(event: AnalyticsEvent) {
        log.debug("\(event.name, privacy: .public) \(event.params.description, privacy: .public)")
        let append = { self.events.insert(event, at: 0) }
        if Thread.isMainThread { append() } else { DispatchQueue.main.async(execute: append) }
    }

    func debug(tag: String, message: String) { log.debug("[\(tag, privacy: .public)] \(message, privacy: .public)") }
    func error(tag: String, message: String, throwable: KotlinThrowable?) { log.error("[\(tag, privacy: .public)] \(message, privacy: .public)") }
}
