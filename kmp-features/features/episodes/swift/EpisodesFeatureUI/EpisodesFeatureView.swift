import SwiftUI
import KmpFeatures
import KmpFeaturesSupport

/// SwiftUI entry point of the Episodes feature (native UI over the shared MVI stores, ADR-0011).
/// Pushed inside the host's NavigationStack; inner navigation uses native `navigationDestination`.
public struct EpisodesFeatureView: View {
    private let config: EpisodesFeatureConfig
    private let dependencies: EpisodesFeatureDependencies
    private let onEvent: (EpisodesFeatureEvent) -> Void
    @State private var model: EpisodesFeatureModel?

    public init(
        config: EpisodesFeatureConfig,
        dependencies: EpisodesFeatureDependencies,
        onEvent: @escaping (EpisodesFeatureEvent) -> Void
    ) {
        self.config = config
        self.dependencies = dependencies
        self.onEvent = onEvent
    }

    public var body: some View {
        Group {
            if let model {
                if config.initialEpisodeId > 0 {
                    EpisodeDetailView(feature: model, episodeId: config.initialEpisodeId)
                } else {
                    EpisodeListView(feature: model)
                }
            } else {
                Color.clear
            }
        }
        .onAppear {
            if model == nil {
                model = EpisodesFeatureModel(config: config, dependencies: dependencies, onEvent: onEvent)
            }
        }
    }
}

/// Owns the Kotlin session (HttpClient) for as long as the feature is on screen.
@Observable
final class EpisodesFeatureModel {
    let session: EpisodesFeatureSession
    let palette: KmpPalette
    let strings: EpisodesStrings
    let showCloseButton: Bool

    init(config: EpisodesFeatureConfig, dependencies: EpisodesFeatureDependencies, onEvent: @escaping (EpisodesFeatureEvent) -> Void) {
        session = EpisodesFeatureSession(config: config, dependencies: dependencies, onEvent: { onEvent($0) })
        palette = KmpPalette(dependencies.theme)
        strings = config.strings
        showCloseButton = config.showCloseButton
    }

    deinit { session.close() }
}
