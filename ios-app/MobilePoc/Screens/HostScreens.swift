import SwiftUI
import KmpFeatures

struct RootView: View {
    @Environment(HostState.self) private var host
    @State private var router = Router()

    var body: some View {
        NavigationStack(path: $router.path) {
            HomeView(router: router)
                .navigationDestination(for: Route.self) { route in
                    switch route {
                    case .settings: SettingsView()
                    case .profile: ProfileView()
                    case .sharedCharacters: SharedCharactersScreen(router: router)
                    case .sharedEpisodes(let id): SharedEpisodesScreen(router: router, episodeId: id)
                    case .legacyCharacters: LegacyCharactersView(router: router)
                    case .legacyEpisodes: LegacyEpisodesView(router: router)
                    case .legacyCharacter(let id):
                        LegacyDetailView(title: "Character #\(id)") {
                            let c = try await LegacyAPI.character(id: id); return [("Name", c.name), ("Species", c.species), ("Status", c.status)]
                        }
                    case .legacyEpisode(let id):
                        LegacyDetailView(title: "Episode #\(id)") {
                            let e = try await LegacyAPI.episode(id: id); return [("Name", e.name), ("Code", e.episode), ("Air date", e.airDate)]
                        }
                    case .share(let id, let name): NativeShareView(characterId: id, name: name)
                    }
                }
        }
    }
}

struct HomeView: View {
    @Environment(HostState.self) private var host
    let router: Router

    var body: some View {
        List {
            Section {
                Text("Each entry opens either the legacy native implementation or the shared KMP feature, depending on the host-controlled toggles in Settings.")
                    .font(.subheadline).foregroundStyle(.secondary)
            }
            Section("Features") {
                entry("Characters", subtitle: charactersSubtitle) { router.push(FeatureRouter.characters(host.flags)) }
                entry("Episodes", subtitle: episodesSubtitle) { router.push(FeatureRouter.episodes(host.flags)) }
            }
            Section("Host") {
                entry("Settings", subtitle: "Feature toggles, theme, language") { router.push(.settings) }
                entry("Profile", subtitle: "Analytics forwarded by shared features, versions") { router.push(.profile) }
            }
        }
        .navigationTitle("Home (SwiftUI)")
    }

    private var charactersSubtitle: String {
        FeatureRouter.characters(host.flags) == .sharedCharacters ? "Shared KMP feature · Compose Multiplatform UI" : "Legacy native implementation"
    }

    private var episodesSubtitle: String {
        if case .sharedEpisodes = FeatureRouter.episodes(host.flags) { return "Shared KMP feature · native SwiftUI over shared MVI" }
        return "Legacy native implementation"
    }

    private func entry(_ title: String, subtitle: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 4) {
                Text(title).font(.headline).foregroundStyle(.primary)
                Text(subtitle).font(.caption).foregroundStyle(.secondary)
            }
        }
    }
}

struct SettingsView: View {
    @Environment(HostState.self) private var host

    var body: some View {
        @Bindable var host = host
        Form {
            Section("Feature toggles (host-controlled)") {
                Toggle("Shared Characters (CMP UI)", isOn: $host.flags.sharedCharacters)
                    .disabled(!FeatureRouter.charactersAvailable)
                Toggle("Shared Episodes (native SwiftUI)", isOn: $host.flags.sharedEpisodes)
                    .disabled(!FeatureRouter.episodesAvailable)
                if !FeatureRouter.episodesAvailable || !FeatureRouter.charactersAvailable {
                    Text("Some features are not linked into this KmpFeatures build; they always use the legacy implementation.")
                        .font(.caption).foregroundStyle(.secondary)
                }
            }
            Section("Theme passed to shared features") {
                Toggle("Dark theme", isOn: $host.darkTheme)
                Picker("Accent", selection: $host.accent) { ForEach(Accent.allCases) { Text($0.label).tag($0) } }
            }
            Section("Language passed to shared features") {
                Toggle("Português (BR)", isOn: $host.portuguese)
            }
        }
        .navigationTitle("Settings (native)")
    }
}

struct ProfileView: View {
    @Environment(HostState.self) private var host

    var body: some View {
        List {
            Section("Profile") {
                Text("Morty Smith").font(.title2.bold())
                LabeledContent("KmpFeatures", value: KmpFeaturesManifest.shared.version)
                ForEach(KmpFeaturesManifest.shared.features.sorted(by: { $0.key < $1.key }), id: \.key) {
                    LabeledContent("feature-\($0.key)", value: $0.value)
                }
            }
            Section("Analytics forwarded by shared features (\(host.analytics.events.count))") {
                ForEach(Array(host.analytics.events.enumerated()), id: \.offset) { _, e in
                    VStack(alignment: .leading) { Text(e.name).font(.headline); Text(e.params.description).font(.caption).foregroundStyle(.secondary) }
                }
            }
        }
        .navigationTitle("Profile (native)")
    }
}

/// Native screen opened through a host callback from the shared Characters feature.
struct NativeShareView: View {
    let characterId: Int
    let name: String

    var body: some View {
        VStack(spacing: 16) {
            Text("Opened by the host after the shared feature emitted OpenNativeShare.").font(.subheadline).foregroundStyle(.secondary)
            Text(name).font(.title.bold())
            Text("Character #\(characterId)")
            ShareLink(item: URL(string: "https://rickandmortyapi.com/api/character/\(characterId)")!) { Label("Share with iOS", systemImage: "square.and.arrow.up") }
                .buttonStyle(.borderedProminent)
        }
        .padding()
        .navigationTitle("Share (native)")
    }
}
