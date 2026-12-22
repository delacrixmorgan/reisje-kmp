import Foundation

/// The subset of NS `/v3/trips` the widget needs. Mirror of shared/.../data/NsDtos.kt.
struct TripsResponse: Decodable, Sendable {
    var trips: [Trip]

    struct Trip: Decodable, Sendable {
        var transfers: Int?
        var status: String?
        var plannedDurationInMinutes: Int?
        var actualDurationInMinutes: Int?
        var legs: [Leg]
    }

    struct Leg: Decodable, Sendable {
        var cancelled: Bool?
        var origin: Stop
        var destination: Stop
        var product: Product?
    }

    struct Stop: Decodable, Sendable {
        var plannedDateTime: String?
        var actualDateTime: String?
    }

    struct Product: Decodable, Sendable {
        var categoryCode: String?
        var shortCategoryName: String?
    }
}

/// The product rules, as in shared/.../data/TripMapping.kt: direct trains only, cancelled trains never.
enum TripMapping {
    /// NS sends "2026-12-20T14:20:00+0100": a four-digit offset without a colon.
    static func parseNsDate(_ text: String?) -> Date? {
        guard let text else { return nil }
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.dateFormat = "yyyy-MM-dd'T'HH:mm:ssZ"
        return formatter.date(from: text)
    }

    static func items(_ response: TripsResponse) -> [WidgetSnapshot.Item] {
        response.trips.compactMap { trip in
            guard (trip.transfers ?? 0) == 0, trip.legs.count == 1, let leg = trip.legs.first else { return nil }
            guard trip.status != "CANCELLED", leg.cancelled != true else { return nil }
            guard let planned = parseNsDate(leg.origin.plannedDateTime), let arrival = parseNsDate(leg.destination.plannedDateTime) else { return nil }
            let actual = parseNsDate(leg.origin.actualDateTime)
            let ride = trip.actualDurationInMinutes ?? trip.plannedDurationInMinutes ?? Int(arrival.timeIntervalSince(planned) / 60)
            return WidgetSnapshot.Item(
                departureEpochSeconds: Int64((actual ?? planned).timeIntervalSince1970),
                plannedEpochSeconds: Int64(planned.timeIntervalSince1970),
                rideMinutes: ride,
                trainType: leg.product?.categoryCode ?? leg.product?.shortCategoryName ?? ""
            )
        }
    }

    /// "2026-12-20T14:20:00+01:00": Amsterdam time with its offset, as the proxy's allow-list expects.
    static func queryDate(_ date: Date) -> String {
        let formatter = ISO8601DateFormatter()
        formatter.timeZone = TimeZone(identifier: "Europe/Amsterdam")
        formatter.formatOptions = [.withInternetDateTime]
        return formatter.string(from: date)
    }
}

/// Fetches a route through the Reisje proxy (never NS directly): NS's first page, then a second one
/// from its last train, so the widget has about an hour of trains between reloads.
struct TripFetcher: Sendable {
    var baseURL: URL
    var language: String
    var session: URLSession = .shared

    static func fromBundle(locale: Locale) -> TripFetcher? {
        guard
            let text = Bundle.main.object(forInfoDictionaryKey: "ReisjeProxyBaseURL") as? String,
            let url = URL(string: text), url.scheme != nil
        else { return nil }
        let language = locale.language.languageCode?.identifier == "nl" ? "nl" : "en"
        return TripFetcher(baseURL: url, language: language)
    }

    func trips(from: String, to: String) async throws -> [WidgetSnapshot.Item] {
        let first = TripMapping.items(try await page(from: from, to: to, after: nil))
        guard let last = first.map(\.plannedEpochSeconds).max() else { return first }
        let after = Date(timeIntervalSince1970: TimeInterval(last))
        // A missing second page only shortens how far ahead the widget can count.
        let second = (try? await page(from: from, to: to, after: after)).map(TripMapping.items) ?? []
        return WidgetCountdown.merge(newer: first, older: second.filter { $0.plannedEpochSeconds > last })
    }

    func request(from: String, to: String, after: Date?) -> URLRequest {
        var components = URLComponents(url: baseURL.appendingPathComponent("v3/trips"), resolvingAgainstBaseURL: false)!
        components.queryItems = [
            URLQueryItem(name: "fromStation", value: from),
            URLQueryItem(name: "toStation", value: to),
            URLQueryItem(name: "lang", value: language),
        ] + (after.map { [URLQueryItem(name: "dateTime", value: TripMapping.queryDate($0))] } ?? [])
        // URLComponents leaves "+" alone, which servers read as a space: the offset needs it encoded.
        components.percentEncodedQuery = components.percentEncodedQuery?.replacingOccurrences(of: "+", with: "%2B")
        var request = URLRequest(url: components.url!)
        request.timeoutInterval = 10
        // Always ask the proxy: an answer from URLSession's cache would be stamped as fetched now.
        // `WidgetFetchCache` is the widget's cache.
        request.cachePolicy = .reloadIgnoringLocalCacheData
        return request
    }

    private func page(from: String, to: String, after: Date?) async throws -> TripsResponse {
        let (data, response) = try await session.data(for: request(from: from, to: to, after: after))
        guard let http = response as? HTTPURLResponse, (200..<300).contains(http.statusCode) else {
            throw URLError(.badServerResponse)
        }
        return try JSONDecoder().decode(TripsResponse.self, from: data)
    }
}
