import Foundation

/// Mirror of shared/.../domain/WidgetSnapshot.kt (version 2): keep the two in sync.
/// The app writes it to `<App Group>/data/widget-snapshot.json`; times are epoch seconds.
struct WidgetSnapshot: Codable, Sendable, Equatable {
    static let version = 2
    static let fileName = "widget-snapshot.json"

    var version: Int
    var writtenAtEpochSeconds: Int64
    /// Every favourite, in the user's order.
    var routes: [Route]
    /// "nl" or "en" when picked in the app's Settings; nil follows the phone.
    var language: String?

    /// The locale the widget's own words are in.
    var locale: Locale { language.map(Locale.init(identifier:)) ?? .current }

    struct Route: Codable, Sendable, Equatable, Hashable {
        var id: String
        var fromCode: String
        var toCode: String
        /// Station names where space is tight: "Amsterdam C.".
        var from: String
        var to: String
        var name: String
        /// "blue", "orange", "green" or "ink".
        var color: String
        var fetchedAtEpochSeconds: Int64?
        var departures: [Item]

        /// Favourites with the same stations share one fetch.
        var routeKey: String { "\(fromCode)-\(toCode)" }
        var fetchedAt: Date? { fetchedAtEpochSeconds.map { Date(timeIntervalSince1970: TimeInterval($0)) } }
    }

    struct Item: Codable, Sendable, Equatable, Hashable {
        /// The actual departure, or the planned one when NS has none.
        var departureEpochSeconds: Int64
        var plannedEpochSeconds: Int64
        var rideMinutes: Int
        var trainType: String

        var departure: Date { Date(timeIntervalSince1970: TimeInterval(departureEpochSeconds)) }
    }

    func route(id: String) -> Route? { routes.first { $0.id == id } }

    /// Nil for a missing or unreadable file, or one from another version.
    static func decode(_ data: Data?) -> WidgetSnapshot? {
        guard let data, let snapshot = try? JSONDecoder().decode(WidgetSnapshot.self, from: data) else { return nil }
        return snapshot.version == version ? snapshot : nil
    }
}

/// What the widget fetched itself, per route ("ZD-ASD"), kept next to the app's snapshot in
/// `<App Group>/data/widget-fetched.json`. Only the widget writes it.
struct WidgetFetchCache: Codable, Sendable, Equatable {
    static let fileName = "widget-fetched.json"

    struct Entry: Codable, Sendable, Equatable {
        var fetchedAtEpochSeconds: Int64
        var departures: [WidgetSnapshot.Item]
    }

    var routes: [String: Entry] = [:]
}

/// The App Group's data folder, shared with the app (`MainViewController.kt`'s `dataDirectory()`).
enum SharedFiles {
    static var directory: URL? {
        guard
            let group = Bundle.main.object(forInfoDictionaryKey: "ReisjeAppGroup") as? String,
            let container = FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: group)
        else { return nil }
        return container.appendingPathComponent("data", isDirectory: true)
    }

    static func loadSnapshot() -> WidgetSnapshot? {
        WidgetSnapshot.decode(directory.flatMap { try? Data(contentsOf: $0.appendingPathComponent(WidgetSnapshot.fileName)) })
    }

    static func loadFetchCache() -> WidgetFetchCache {
        guard
            let url = directory?.appendingPathComponent(WidgetFetchCache.fileName),
            let data = try? Data(contentsOf: url),
            let cache = try? JSONDecoder().decode(WidgetFetchCache.self, from: data)
        else { return WidgetFetchCache() }
        return cache
    }

    static func saveFetchCache(_ cache: WidgetFetchCache) {
        guard let directory, let data = try? JSONEncoder().encode(cache) else { return }
        try? FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        try? data.write(to: directory.appendingPathComponent(WidgetFetchCache.fileName), options: .atomic)
    }
}
