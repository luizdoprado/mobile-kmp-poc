import XCTest
import KmpFeatures
@testable import MobilePoc

/// Host integration smoke tests against the KmpFeatures binary (no KMP sources involved).
final class HostIntegrationTests: XCTestCase {

    func testToggleRoutesBetweenLegacyAndShared() {
        let on = FeatureFlags(sharedCharacters: true, sharedEpisodes: true)
        let off = FeatureFlags(sharedCharacters: false, sharedEpisodes: false)
        XCTAssertEqual(FeatureRouter.characters(on, available: true), .sharedCharacters)
        XCTAssertEqual(FeatureRouter.characters(off, available: true), .legacyCharacters)
        XCTAssertEqual(FeatureRouter.episodes(on, episodeId: 28, available: true), .sharedEpisodes(28))
        XCTAssertEqual(FeatureRouter.episodes(off, episodeId: 28, available: true), .legacyEpisode(28))
    }

    func testDisablingOneFeatureDoesNotAffectTheOther() {
        let flags = FeatureFlags(sharedCharacters: false, sharedEpisodes: true)
        XCTAssertEqual(FeatureRouter.characters(flags, available: true), .legacyCharacters)
        XCTAssertEqual(FeatureRouter.episodes(flags, available: true), .sharedEpisodes(0))
    }

    func testFeatureNotLinkedFallsBackToLegacy() {
        let flags = FeatureFlags(sharedCharacters: true, sharedEpisodes: true)
        XCTAssertEqual(FeatureRouter.episodes(flags, available: false), .legacyEpisodes)
    }

    func testManifestMatchesCompilationConditions() {
        XCTAssertEqual(KmpFeaturesManifest.shared.contains(feature: "characters"), FeatureRouter.charactersAvailable)
        XCTAssertEqual(KmpFeaturesManifest.shared.contains(feature: "episodes"), FeatureRouter.episodesAvailable)
    }

    func testSharedThemeIsBuiltFromHostTokens() {
        let theme = KmpThemeConfig.companion.dark(primary: Accent.orange.argb)
        XCTAssertTrue(theme.isDark)
        XCTAssertEqual(theme.primary, Accent.orange.argb)
    }

    #if KMP_FEATURE_CHARACTERS
    func testCharactersEntryPointCreatesViewController() {
        let vc = CharactersViewControllerKt.CharactersViewController(
            config: CharactersFeatureConfig(),
            dependencies: CharactersFeatureDependencies(analytics: HostAnalytics(), theme: KmpThemeConfig()),
            onEvent: { _ in }
        )
        XCTAssertNotNil(vc.view)
    }
    #endif

    #if KMP_FEATURE_EPISODES
    func testEpisodesBridgeDeliversStateOnMainThreadAndCloses() {
        let analytics = HostAnalytics()
        let session = EpisodesFeatureSession(
            config: EpisodesFeatureConfig(),
            dependencies: EpisodesFeatureDependencies(analytics: analytics, theme: KmpThemeConfig()),
            onEvent: { _ in }
        )
        let bridge = session.listBridge()
        let firstState = expectation(description: "state delivered")
        firstState.assertForOverFulfill = false
        bridge.start(onState: { _ in
            XCTAssertTrue(Thread.isMainThread)
            firstState.fulfill()
        }, onOpenDetail: { _ in })
        wait(for: [firstState], timeout: 5)
        XCTAssertEqual(analytics.events.first?.name, "episodes_list_viewed")
        bridge.close()
        session.close()
    }
    #endif
}
