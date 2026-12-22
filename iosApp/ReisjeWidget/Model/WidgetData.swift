import Foundation

/// Which route a widget shows, and from which trains. No WidgetKit here, so it's unit-tested.
enum WidgetState: Sendable, Equatable {
    case showing(WidgetSnapshot.Route)
    /// The widget's favourite was deleted: it asks for another route.
    case deleted
    /// No favourites at all.
    case noRoutes
    /// The app hasn't written a snapshot yet.
    case noData
}

enum WidgetData {
    /// Fetch again when the known trains are older than this…
    static let staleAfter: TimeInterval = 10 * 60
    /// …or cover less than this much time ahead.
    static let wantedAhead: TimeInterval = 45 * 60
    /// WidgetKit decides the real schedule; a widget looked at often gets about every 15 minutes.
    static let reloadEvery: TimeInterval = 15 * 60

    /// `favouriteId` is the widget's configured route; nil means "the first favourite".
    static func resolve(_ snapshot: WidgetSnapshot?, favouriteId: String?) -> WidgetState {
        guard let snapshot else { return .noData }
        // Also for a widget whose route is gone: there's no other route to pick.
        if snapshot.routes.isEmpty { return .noRoutes }
        if let favouriteId {
            return snapshot.route(id: favouriteId).map(WidgetState.showing) ?? .deleted
        }
        return snapshot.routes.first.map(WidgetState.showing) ?? .noRoutes
    }

    /// The app's trains and the widget's own fetch, joined: the newer list wins where they overlap.
    /// A list from the future (the phone's clock was moved back) doesn't count as newer.
    static func best(_ route: WidgetSnapshot.Route, cache: WidgetFetchCache, now: Date) -> WidgetSnapshot.Route {
        guard let own = cache.routes[route.routeKey] else { return route }
        var result = route
        let nowSeconds = Int64(now.timeIntervalSince1970)
        let appFetchedAt = route.fetchedAtEpochSeconds.flatMap { $0 > nowSeconds ? nil : $0 } ?? .min
        if own.fetchedAtEpochSeconds <= nowSeconds, own.fetchedAtEpochSeconds >= appFetchedAt {
            result.departures = WidgetCountdown.merge(newer: own.departures, older: route.departures)
            result.fetchedAtEpochSeconds = own.fetchedAtEpochSeconds
        } else {
            result.departures = WidgetCountdown.merge(newer: route.departures, older: own.departures)
        }
        return result
    }

    /// `ownFetch`: when the widget last fetched this route itself. Never more often than every
    /// `staleAfter`, even while the app (which fetches only half an hour ahead) keeps reloading it.
    static func needsFetch(_ route: WidgetSnapshot.Route, ownFetch: Date? = nil, now: Date) -> Bool {
        if let ownFetch, isRecent(ownFetch, now: now) { return false }
        guard let fetchedAt = route.fetchedAt, isRecent(fetchedAt, now: now) else { return true }
        let lastDeparture = route.departures.map(\.departure).max() ?? .distantPast
        return lastDeparture.timeIntervalSince(now) < wantedAhead
    }

    /// Less than `staleAfter` ago. A time still to come has an unknown age, so it isn't recent.
    private static func isRecent(_ date: Date, now: Date) -> Bool {
        (0..<staleAfter).contains(now.timeIntervalSince(date))
    }

    /// When to ask WidgetKit for a new timeline: every 15 minutes, sooner when the known trains run out.
    static func nextReload(_ route: WidgetSnapshot.Route?, now: Date) -> Date {
        var next = now.addingTimeInterval(reloadEvery)
        if let last = route?.departures.map(\.departure).max() {
            next = min(next, max(last.addingTimeInterval(-10 * 60), now.addingTimeInterval(5 * 60)))
        }
        return next
    }
}
