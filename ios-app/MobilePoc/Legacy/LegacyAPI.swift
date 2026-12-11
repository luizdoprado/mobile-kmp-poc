import Foundation

/// "Legacy" native implementation that existed before the migration (URLSession + Codable).
/// Kept as the rollback target behind the feature toggles.
enum LegacyAPI {
    struct Info: Decodable { let next: String? }
    struct Page<T: Decodable>: Decodable { let info: Info; let results: [T] }
    struct Character: Decodable, Identifiable { let id: Int; let name: String; let status: String; let species: String; let image: String }
    struct Episode: Decodable, Identifiable {
        let id: Int; let name: String; let episode: String; let airDate: String
        enum CodingKeys: String, CodingKey { case id, name, episode, airDate = "air_date" }
    }

    private static let base = "https://rickandmortyapi.com/api"

    static func characters(page: Int) async throws -> Page<Character> { try await get("\(base)/character?page=\(page)") }
    static func character(id: Int) async throws -> Character { try await get("\(base)/character/\(id)") }
    static func episodes(page: Int) async throws -> Page<Episode> { try await get("\(base)/episode?page=\(page)") }
    static func episode(id: Int) async throws -> Episode { try await get("\(base)/episode/\(id)") }

    private static func get<T: Decodable>(_ url: String) async throws -> T {
        let (data, response) = try await URLSession.shared.data(from: URL(string: url)!)
        guard (response as? HTTPURLResponse)?.statusCode == 200 else { throw URLError(.badServerResponse) }
        return try JSONDecoder().decode(T.self, from: data)
    }
}
