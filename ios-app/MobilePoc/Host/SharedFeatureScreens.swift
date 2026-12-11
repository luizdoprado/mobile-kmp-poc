import SwiftUI
import KmpFeatures
import KmpFeaturesSupport
import CharactersFeatureUI
import EpisodesFeatureUI

/// Integration of shared features: the host only builds config/dependencies and handles events.
struct SharedCharactersScreen: View {
    @Environment(HostState.self) private var host
    let router: Router

    var body: some View {
        #if KMP_FEATURE_CHARACTERS
        CharactersFeatureView(
            config: CharactersFeatureConfig(
                apiBaseUrl: CharactersFeatureConfig.companion.DEFAULT_BASE_URL,
                initialQuery: "",
                showCloseButton: true,
                strings: host.portuguese ? CharactersStrings.companion.PortugueseBR : CharactersStrings.companion.English
            ),
            dependencies: CharactersFeatureDependencies(analytics: host.analytics, theme: host.kmpTheme, logger: host.analytics),
            onEvent: { event in
                switch event {
                case is CharactersFeatureEventClose: router.pop()
                case let e as CharactersFeatureEventOpenEpisode:
                    router.push(FeatureRouter.episodes(host.flags, episodeId: Int(e.episodeId)))
                case let e as CharactersFeatureEventOpenNativeShare:
                    router.push(.share(Int(e.characterId), e.characterName))
                default: break // forward compatibility (ADR-0008)
                }
            }
        )
        #else
        Text("Characters is not linked into this KmpFeatures build")
        #endif
    }
}

struct SharedEpisodesScreen: View {
    @Environment(HostState.self) private var host
    let router: Router
    let episodeId: Int

    var body: some View {
        #if KMP_FEATURE_EPISODES
        EpisodesFeatureView(
            config: EpisodesFeatureConfig(
                apiBaseUrl: EpisodesFeatureConfig.companion.DEFAULT_BASE_URL,
                initialEpisodeId: Int32(episodeId),
                showCloseButton: false, // the native navigation bar already offers back
                strings: host.portuguese ? EpisodesStrings.companion.PortugueseBR : EpisodesStrings.companion.English
            ),
            dependencies: EpisodesFeatureDependencies(analytics: host.analytics, theme: host.kmpTheme, logger: host.analytics),
            onEvent: { event in
                switch event {
                case is EpisodesFeatureEventClose: router.pop()
                case let e as EpisodesFeatureEventOpenCharacter:
                    // Host decides: shared Characters has no deep link, so open the native detail.
                    router.push(.legacyCharacter(Int(e.characterId)))
                default: break
                }
            }
        )
        #else
        Text("Episodes is not linked into this KmpFeatures build")
        #endif
    }
}
