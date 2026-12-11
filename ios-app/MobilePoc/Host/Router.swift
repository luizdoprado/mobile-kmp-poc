import SwiftUI

/// Host navigation. Shared features are destinations of the host's NavigationStack.
enum Route: Hashable {
    case settings, profile
    case sharedCharacters
    case legacyCharacters, legacyCharacter(Int)
    case sharedEpisodes(Int)          // 0 = list
    case legacyEpisodes, legacyEpisode(Int)
    case share(Int, String)
}

/// Feature-toggle routing (the migration seam). Features not linked into the current
/// KmpFeatures build always fall back to the legacy native implementation.
enum FeatureRouter {
    static var charactersAvailable: Bool {
        #if KMP_FEATURE_CHARACTERS
        return true
        #else
        return false
        #endif
    }

    static var episodesAvailable: Bool {
        #if KMP_FEATURE_EPISODES
        return true
        #else
        return false
        #endif
    }

    static func characters(_ flags: FeatureFlags, available: Bool = charactersAvailable) -> Route {
        flags.sharedCharacters && available ? .sharedCharacters : .legacyCharacters
    }

    static func episodes(_ flags: FeatureFlags, episodeId: Int? = nil, available: Bool = episodesAvailable) -> Route {
        if flags.sharedEpisodes && available { return .sharedEpisodes(episodeId ?? 0) }
        if let episodeId { return .legacyEpisode(episodeId) }
        return .legacyEpisodes
    }
}

@Observable
final class Router {
    var path: [Route] = []
    func push(_ route: Route) { path.append(route) }
    func pop() { if !path.isEmpty { path.removeLast() } }
}
