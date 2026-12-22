import AppIntents
import SwiftUI
import WidgetKit

// MARK: - Configuration: which route a widget shows (App Intents, "Edit Widget")

struct RouteEntity: AppEntity {
    static let typeDisplayRepresentation: TypeDisplayRepresentation = TypeDisplayRepresentation(name: "Route")
    static let defaultQuery = RouteQuery()

    var id: String
    var title: String
    var name: String

    var displayRepresentation: DisplayRepresentation {
        name.isEmpty ? DisplayRepresentation(title: "\(title)") : DisplayRepresentation(title: "\(title)", subtitle: "\(name)")
    }

    init(_ route: WidgetSnapshot.Route) {
        id = route.id
        title = "\(route.from) → \(route.to)"
        name = route.name
    }
}

/// The routes come from the snapshot the app writes: every favourite, in the user's order.
struct RouteQuery: EntityQuery {
    func entities(for identifiers: [String]) async throws -> [RouteEntity] {
        let routes = SharedFiles.loadSnapshot()?.routes ?? []
        return identifiers.compactMap { id in routes.first { $0.id == id }.map(RouteEntity.init) }
    }

    func suggestedEntities() async throws -> [RouteEntity] {
        (SharedFiles.loadSnapshot()?.routes ?? []).map(RouteEntity.init)
    }

    func defaultResult() async -> RouteEntity? {
        SharedFiles.loadSnapshot()?.routes.first.map(RouteEntity.init)
    }
}

struct SelectRouteIntent: WidgetConfigurationIntent {
    static let title: LocalizedStringResource = "Route"
    static let description = IntentDescription("Pick the route this widget shows.")

    /// Nil: the first favourite.
    @Parameter(title: "Route")
    var route: RouteEntity?

    init() {}
}

// MARK: - Timeline

struct RouteEntry: TimelineEntry {
    let date: Date
    let state: WidgetState
    let content: WidgetContent
    /// The app's language (Settings), which can differ from the phone's.
    var locale: Locale = .current
}

/// One entry for every moment a shown minute changes (phase 0 decision): entries inside one timeline
/// don't spend WidgetKit's reload budget, and each is drawn as plain text in the design's layout.
struct RouteProvider: AppIntentTimelineProvider {
    func placeholder(in context: Context) -> RouteEntry {
        Self.sampleEntry(at: .now)
    }

    func snapshot(for configuration: SelectRouteIntent, in context: Context) async -> RouteEntry {
        if context.isPreview, SharedFiles.loadSnapshot()?.routes.isEmpty != false { return Self.sampleEntry(at: .now) }
        let now = Date.now
        let (state, route, locale) = await load(configuration, now: now, fetch: !context.isPreview)
        let content = route.map { WidgetCountdown.content($0.departures, at: now) } ?? .noTimes
        return RouteEntry(date: now, state: state, content: content, locale: locale)
    }

    func timeline(for configuration: SelectRouteIntent, in context: Context) async -> Timeline<RouteEntry> {
        let now = Date.now
        let (state, route, locale) = await load(configuration, now: now, fetch: true)
        guard let route else {
            return Timeline(entries: [RouteEntry(date: now, state: state, content: .noTimes, locale: locale)], policy: .after(now.addingTimeInterval(WidgetData.reloadEvery)))
        }
        let entries = WidgetCountdown.entryDates(route.departures, from: now).map { date in
            RouteEntry(date: date, state: .showing(route), content: WidgetCountdown.content(route.departures, at: date), locale: locale)
        }
        return Timeline(entries: entries, policy: .after(WidgetData.nextReload(route, now: now)))
    }

    /// The configured route with the best trains known, fetched first when they're old or run out soon.
    private func load(_ configuration: SelectRouteIntent, now: Date, fetch: Bool) async -> (WidgetState, WidgetSnapshot.Route?, Locale) {
        let snapshot = SharedFiles.loadSnapshot()
        let locale = snapshot?.locale ?? .current
        let state = WidgetData.resolve(snapshot, favouriteId: configuration.route?.id)
        guard case .showing(let snapshotRoute) = state else { return (state, nil, locale) }
        var cache = SharedFiles.loadFetchCache()
        var route = WidgetData.best(snapshotRoute, cache: cache, now: now)
        let ownFetch = cache.routes[route.routeKey].map { Date(timeIntervalSince1970: TimeInterval($0.fetchedAtEpochSeconds)) }
        if fetch, WidgetData.needsFetch(route, ownFetch: ownFetch, now: now), let fetcher = TripFetcher.fromBundle(locale: locale),
           let trains = try? await fetcher.trips(from: route.fromCode, to: route.toCode) {
            cache.routes[route.routeKey] = .init(fetchedAtEpochSeconds: Int64(now.timeIntervalSince1970), departures: trains)
            SharedFiles.saveFetchCache(cache)
            route = WidgetData.best(snapshotRoute, cache: cache, now: now)
        }
        return (.showing(route), route, locale)
    }

    static let sampleRoute: WidgetSnapshot.Route = {
        let minute = Int64(Date.now.timeIntervalSince1970) / 60 * 60
        let departures = [(2, "IC"), (7, "SPR"), (11, "IC"), (17, "SPR")].map { m, type in
            let t = minute + Int64(m + 1) * 60
            return WidgetSnapshot.Item(departureEpochSeconds: t, plannedEpochSeconds: t, rideMinutes: type == "IC" ? 11 : 14, trainType: type)
        }
        return WidgetSnapshot.Route(
            id: "sample", fromCode: "ZD", toCode: "ASD", from: "Zaandam", to: "Amsterdam C.", name: "",
            color: "blue", fetchedAtEpochSeconds: nil, departures: departures
        )
    }()

    static func sampleEntry(at date: Date) -> RouteEntry {
        RouteEntry(date: date, state: .showing(sampleRoute), content: WidgetCountdown.content(sampleRoute.departures, at: date))
    }
}

// MARK: - Widget

struct RouteWidget: Widget {
    var body: some WidgetConfiguration {
        AppIntentConfiguration(kind: "Route", intent: SelectRouteIntent.self, provider: RouteProvider()) { entry in
            RouteWidgetView(entry: entry)
        }
        .configurationDisplayName("Next train")
        .description("Minutes to the next train on one of your routes.")
        .supportedFamilies([.systemSmall, .systemMedium, .accessoryCircular, .accessoryRectangular, .accessoryInline])
    }
}

@main
struct ReisjeWidgetBundle: WidgetBundle {
    var body: some Widget {
        RouteWidget()
    }
}

#Preview(as: .systemSmall) {
    RouteWidget()
} timeline: {
    RouteProvider.sampleEntry(at: .now)
}

#Preview(as: .systemMedium) {
    RouteWidget()
} timeline: {
    RouteProvider.sampleEntry(at: .now)
}

#Preview(as: .accessoryRectangular) {
    RouteWidget()
} timeline: {
    RouteProvider.sampleEntry(at: .now)
}
