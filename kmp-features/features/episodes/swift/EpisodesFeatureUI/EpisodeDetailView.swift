import SwiftUI
import KmpFeatures
import KmpFeaturesSupport

@Observable
final class EpisodeDetailModel {
    private(set) var state: EpisodeDetailState
    private let bridge: EpisodeDetailBridge

    init(session: EpisodesFeatureSession, episodeId: Int32) {
        bridge = session.detailBridge(episodeId: episodeId)
        state = bridge.state
        bridge.start(onState: { [weak self] in self?.state = $0 })
    }

    func retry() { bridge.retry() }
    func selectCharacter(_ id: Int32) { bridge.selectCharacter(characterId: id) }

    deinit { bridge.close() }
}

struct EpisodeDetailView: View {
    let feature: EpisodesFeatureModel
    let episodeId: Int32
    @State private var model: EpisodeDetailModel?

    var body: some View {
        let strings = feature.strings
        Group {
            if let model {
                let state = model.state
                if state.isLoading || (state.episode == nil && state.error == nil) {
                    ProgressView(strings.loading).frame(maxWidth: .infinity, maxHeight: .infinity)
                } else if let error = state.error {
                    ErrorStateView(message: error == EpisodesUiError.network ? strings.errorNetwork : strings.errorGeneric,
                                   retry: strings.retry, palette: feature.palette) { model.retry() }
                } else if let episode = state.episode {
                    List {
                        Section {
                            Text(episode.name).font(.title2.bold())
                            LabeledContent(strings.airDate, value: episode.airDate)
                        }
                        Section("\(strings.characters) (\(episode.characterCount))") {
                            ForEach(episode.characterIds, id: \.self) { id in
                                Button("Character #\(id)") { model.selectCharacter(id.int32Value) }
                            }
                        }
                    }
                    .navigationTitle(episode.code)
                }
            } else {
                ProgressView()
            }
        }
        .tint(feature.palette.primary)
        .onAppear { if model == nil { model = EpisodeDetailModel(session: feature.session, episodeId: episodeId) } }
    }
}
