import XCTest

/// The widget's Swift copies of the shared rules (WidgetContent.kt, TripMapping.kt, WidgetSync's merge):
/// the same cases as the Kotlin tests, so the two can't drift apart unnoticed.
final class ReisjeWidgetTests: XCTestCase {

    /// "2026-12-21T08:12" or "2026-12-21T08:12:40", Amsterdam time.
    private func ams(_ local: String) -> Date {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.timeZone = TimeZone(identifier: "Europe/Amsterdam")
        formatter.dateFormat = local.count > 16 ? "yyyy-MM-dd'T'HH:mm:ss" : "yyyy-MM-dd'T'HH:mm"
        return formatter.date(from: local)!
    }

    private func item(_ planned: String, delay: Int = 0, type: String = "IC") -> WidgetSnapshot.Item {
        let p = Int64(ams(planned).timeIntervalSince1970)
        return WidgetSnapshot.Item(departureEpochSeconds: p + Int64(delay * 60), plannedEpochSeconds: p, rideMinutes: 11, trainType: type)
    }

    private lazy var morning = [
        item("2026-12-21T08:14"), item("2026-12-21T08:19", type: "SPR"), item("2026-12-21T08:23"),
        item("2026-12-21T08:29", type: "SPR"), item("2026-12-21T08:33"),
    ]

    // MARK: Countdown rules

    func testNextTrainBigThenThreeInThePanel() {
        guard case .trains(let next, let later) = WidgetCountdown.content(morning, at: ams("2026-12-21T08:12:30")) else { return XCTFail() }
        XCTAssertEqual(next.minutesLeft, 1)
        XCTAssertEqual(next.time, "08:14")
        XCTAssertEqual(later.map(\.minutesLeft), [6, 10, 16])
        XCTAssertEqual(later.map(\.trainType), ["SPR", "IC", "SPR"])
    }

    func testExactlyEightMinutesBeforeShowsSeven() {
        XCTAssertEqual(WidgetCountdown.minutesLeft(ams("2026-12-21T08:20"), at: ams("2026-12-21T08:12")), 7)
        XCTAssertEqual(WidgetCountdown.minutesLeft(ams("2026-12-21T08:20"), at: ams("2026-12-21T08:12:40")), 7)
        XCTAssertEqual(WidgetCountdown.minutesLeft(ams("2026-12-21T08:20"), at: ams("2026-12-21T08:20:30")), 0)
    }

    func testCountsToTheActualDeparture() {
        guard case .trains(let next, _) = WidgetCountdown.content([item("2026-12-21T08:14", delay: 3)], at: ams("2026-12-21T08:12")) else { return XCTFail() }
        XCTAssertEqual(next.minutesLeft, 4)
    }

    func testNowForAMinuteAfterDepartureThenTheNextMovesUp() {
        guard case .trains(let leaving, _) = WidgetCountdown.content(morning, at: ams("2026-12-21T08:14:30")) else { return XCTFail() }
        XCTAssertEqual(leaving.minutesLeft, 0)
        guard case .trains(let moved, _) = WidgetCountdown.content(morning, at: ams("2026-12-21T08:15")) else { return XCTFail() }
        XCTAssertEqual(moved.time, "08:19")
    }

    func testFirstTrainTomorrowAfterTheLastOneTonight() {
        guard case .firstTomorrow(let train) = WidgetCountdown.content([item("2026-12-22T05:58", type: "SPR")], at: ams("2026-12-22T01:12")) else { return XCTFail() }
        XCTAssertEqual(train.time, "05:58")
    }

    func testNoTimesWhenEveryKnownTrainHasLeft() {
        XCTAssertEqual(WidgetCountdown.content(morning, at: ams("2026-12-21T09:00")), .noTimes)
        XCTAssertEqual(WidgetCountdown.content([], at: ams("2026-12-21T09:00")), .noTimes)
    }

    func testTimelineHasAnEntryAtEveryMinuteChange() {
        let dates = WidgetCountdown.entryDates([item("2026-12-21T08:14")], from: ams("2026-12-21T08:10:30"))
        // 08:10:30 now; 08:11, 08:12, 08:13 and 08:14 the minutes change; 08:15 the train is dropped.
        XCTAssertEqual(dates, [ams("2026-12-21T08:10:30"), ams("2026-12-21T08:11"), ams("2026-12-21T08:12"), ams("2026-12-21T08:13"), ams("2026-12-21T08:14"), ams("2026-12-21T08:15")])
        let shown = dates.map { date -> String in
            guard case .trains(let next, _) = WidgetCountdown.content([item("2026-12-21T08:14")], at: date) else { return "none" }
            return minutesTextForTest(next.minutesLeft)
        }
        XCTAssertEqual(shown, ["3", "2", "1", "0", "0", "none"])
    }

    private func minutesTextForTest(_ m: Int) -> String { "\(m)" }

    func testSmallWidgetThenLineNeverWraps() {
        func then(_ minutes: Int...) -> [Int] {
            WidgetCountdown.thenMinutes(minutes.map { WidgetTrain(departure: .now, trainType: "IC", rideMinutes: 11, minutesLeft: $0) })
        }
        XCTAssertEqual(then(7, 11, 17), [7, 11])
        XCTAssertEqual(then(13, 21), [13])
        XCTAssertEqual(then(45, 75), [45])
        XCTAssertEqual(then(75), [])
    }

    func testRingFillsAsDepartureNears() {
        XCTAssertEqual(WidgetCountdown.ringProgress(45), 0)
        XCTAssertEqual(WidgetCountdown.ringProgress(15), 0.5)
        XCTAssertEqual(WidgetCountdown.ringProgress(0), 1)
    }

    // MARK: Merging and data

    func testNewerListWinsWhereTheyOverlapAndTheOlderOneExtendsIt() {
        let older = [item("2026-12-21T08:14"), item("2026-12-21T08:19"), item("2026-12-21T08:29"), item("2026-12-21T08:44")]
        let newer = [item("2026-12-21T08:19", delay: 2), item("2026-12-21T08:23"), item("2026-12-21T08:33")]
        let merged = WidgetCountdown.merge(newer: newer, older: older)
        XCTAssertEqual(merged.map(\.departureEpochSeconds), [item("2026-12-21T08:21"), item("2026-12-21T08:23"), item("2026-12-21T08:33"), item("2026-12-21T08:44")].map(\.departureEpochSeconds))
        XCTAssertEqual(WidgetCountdown.merge(newer: [], older: older), [])
    }

    private func route(_ id: String, fetchedAt: Int64?, _ departures: [WidgetSnapshot.Item]) -> WidgetSnapshot.Route {
        WidgetSnapshot.Route(id: id, fromCode: "ZD", toCode: "ASD", from: "Zaandam", to: "Amsterdam C.", name: "", color: "blue", fetchedAtEpochSeconds: fetchedAt, departures: departures)
    }

    func testWidgetsOwnFetchJoinsTheAppsSnapshot() {
        let appRoute = route("work", fetchedAt: 100, [item("2026-12-21T08:14"), item("2026-12-21T08:19")])
        var cache = WidgetFetchCache()
        cache.routes["ZD-ASD"] = .init(fetchedAtEpochSeconds: 200, departures: [item("2026-12-21T08:19", delay: 1), item("2026-12-21T08:44")])
        let now = Date(timeIntervalSince1970: 300)
        let best = WidgetData.best(appRoute, cache: cache, now: now)
        XCTAssertEqual(best.fetchedAtEpochSeconds, 200)
        XCTAssertEqual(best.departures.count, 2, "the newer fetch covers 08:14 too")

        cache.routes["ZD-ASD"]!.fetchedAtEpochSeconds = 50
        let older = WidgetData.best(appRoute, cache: cache, now: now)
        XCTAssertEqual(older.fetchedAtEpochSeconds, 100)
        XCTAssertEqual(older.departures.last, item("2026-12-21T08:44"), "an older second page still extends it")
    }

    func testFetchesWhenOldOrRunningOut() {
        let now = ams("2026-12-21T08:12")
        let fresh = Int64(now.timeIntervalSince1970) - 60
        XCTAssertTrue(WidgetData.needsFetch(route("w", fetchedAt: nil, []), now: now))
        XCTAssertTrue(WidgetData.needsFetch(route("w", fetchedAt: fresh - 3600, [item("2026-12-21T09:30")]), now: now))
        XCTAssertTrue(WidgetData.needsFetch(route("w", fetchedAt: fresh, [item("2026-12-21T08:40")]), now: now), "less than 45 minutes ahead")
        XCTAssertFalse(WidgetData.needsFetch(route("w", fetchedAt: fresh, [item("2026-12-21T09:05")]), now: now))
        // The app's snapshot reaches only half an hour ahead, but the widget fetched 5 minutes ago itself.
        XCTAssertFalse(WidgetData.needsFetch(route("w", fetchedAt: fresh, [item("2026-12-21T08:40")]), ownFetch: now.addingTimeInterval(-300), now: now))
        XCTAssertTrue(WidgetData.needsFetch(route("w", fetchedAt: fresh, [item("2026-12-21T08:40")]), ownFetch: now.addingTimeInterval(-900), now: now))
    }

    func testAClockMovedBackDoesNotFreezeTheTimes() {
        let now = ams("2026-12-21T08:12")
        let seconds = Int64(now.timeIntervalSince1970)
        let later = item("2026-12-21T09:30")
        XCTAssertTrue(WidgetData.needsFetch(route("w", fetchedAt: seconds + 3600, [later]), now: now))
        XCTAssertTrue(WidgetData.needsFetch(route("w", fetchedAt: seconds + 3600, [later]), ownFetch: now.addingTimeInterval(3600), now: now))

        // Whichever list is stamped in the future loses to the one that isn't.
        var cache = WidgetFetchCache()
        cache.routes["ZD-ASD"] = .init(fetchedAtEpochSeconds: seconds, departures: [item("2026-12-21T08:19", delay: 2)])
        XCTAssertEqual(WidgetData.best(route("w", fetchedAt: seconds + 3600, [item("2026-12-21T08:19")]), cache: cache, now: now).departures, [item("2026-12-21T08:19", delay: 2)])
        cache.routes["ZD-ASD"]!.fetchedAtEpochSeconds = seconds + 3600
        XCTAssertEqual(WidgetData.best(route("w", fetchedAt: seconds, [item("2026-12-21T08:19")]), cache: cache, now: now).departures, [item("2026-12-21T08:19")])
    }

    func testReloadsBeforeTheTrainsRunOut() {
        let now = ams("2026-12-21T08:12")
        XCTAssertEqual(WidgetData.nextReload(route("w", fetchedAt: 1, [item("2026-12-21T09:30")]), now: now), ams("2026-12-21T08:27"))
        XCTAssertEqual(WidgetData.nextReload(route("w", fetchedAt: 1, [item("2026-12-21T08:30")]), now: now), ams("2026-12-21T08:20"))
        XCTAssertEqual(WidgetData.nextReload(route("w", fetchedAt: 1, [item("2026-12-21T08:14")]), now: now), ams("2026-12-21T08:17"))
    }

    func testConfiguredRouteFirstOneOrDeleted() {
        let snapshot = WidgetSnapshot(version: 2, writtenAtEpochSeconds: 1, routes: [route("work", fetchedAt: nil, []), route("home", fetchedAt: nil, [])])
        XCTAssertEqual(WidgetData.resolve(snapshot, favouriteId: "home"), .showing(snapshot.routes[1]))
        XCTAssertEqual(WidgetData.resolve(snapshot, favouriteId: nil), .showing(snapshot.routes[0]))
        XCTAssertEqual(WidgetData.resolve(snapshot, favouriteId: "gone"), .deleted)
        XCTAssertEqual(WidgetData.resolve(WidgetSnapshot(version: 2, writtenAtEpochSeconds: 1, routes: []), favouriteId: nil), .noRoutes)
        XCTAssertEqual(WidgetData.resolve(WidgetSnapshot(version: 2, writtenAtEpochSeconds: 1, routes: []), favouriteId: "gone"), .noRoutes, "after Reset app")
        XCTAssertEqual(WidgetData.resolve(nil, favouriteId: nil), .noData)
    }

    func testReadsTheFileTheKotlinSideWrites() throws {
        // As WidgetSnapshot.encode writes it (WidgetContentTest.snapshotFileHasEveryFieldForSwift).
        let json = #"{"version":2,"writtenAtEpochSeconds":1,"routes":[{"id":"work","fromCode":"ZD","toCode":"ASD","from":"Zaandam","to":"Amsterdam C.","name":"","color":"blue","departures":[{"departureEpochSeconds":1797837240,"plannedEpochSeconds":1797837240,"rideMinutes":11,"trainType":"IC"}]}]}"#
        let snapshot = try XCTUnwrap(WidgetSnapshot.decode(Data(json.utf8)))
        XCTAssertNil(snapshot.routes[0].fetchedAtEpochSeconds)
        XCTAssertEqual(snapshot.routes[0].departures.count, 1)
        XCTAssertNil(snapshot.language, "written before the app had a language setting")
        let dutch = json.replacingOccurrences(of: "\"routes\":", with: "\"language\":\"nl\",\"routes\":")
        XCTAssertEqual(WidgetSnapshot.decode(Data(dutch.utf8))?.language, "nl")
        XCTAssertNil(WidgetSnapshot.decode(Data(json.replacingOccurrences(of: "\"version\":2", with: "\"version\":1").utf8)))
    }

    // MARK: NS mapping (the same fixture as TripMappingTest.kt)

    func testCancelledAndTransferTripsNeverReachTheWidget() throws {
        let url = try XCTUnwrap(Bundle(for: Self.self).url(forResource: "trips-zd-asd", withExtension: "json"))
        let response = try JSONDecoder().decode(TripsResponse.self, from: Data(contentsOf: url))
        let items = TripMapping.items(response)
        XCTAssertEqual(items.map(\.trainType), ["SPR", "IC", "SPR"])
        let first = try XCTUnwrap(items.first)
        XCTAssertEqual(first.plannedEpochSeconds, Int64(ISO8601DateFormatter().date(from: "2026-12-20T13:20:00Z")!.timeIntervalSince1970))
        XCTAssertEqual(first.departureEpochSeconds - first.plannedEpochSeconds, 60, "counts to the actual time")
        XCTAssertEqual(first.rideMinutes, 11)
    }

    func testParsesNsOffsetFormat() {
        XCTAssertEqual(TripMapping.parseNsDate("2026-03-29T03:00:00+0200"), ISO8601DateFormatter().date(from: "2026-03-29T01:00:00Z"))
        XCTAssertNil(TripMapping.parseNsDate("not a date"))
    }

    func testNeverReusesAnAnswerFromTheHttpCache() {
        let fetcher = TripFetcher(baseURL: URL(string: "http://localhost:8787")!, language: "nl")
        XCTAssertEqual(fetcher.request(from: "ZD", to: "ASD", after: nil).cachePolicy, .reloadIgnoringLocalCacheData)
        XCTAssertEqual(fetcher.request(from: "ZD", to: "ASD", after: ams("2026-12-21T08:23")).cachePolicy, .reloadIgnoringLocalCacheData)
    }

    func testLaterTrainsQueryEncodesThePlus() {
        let fetcher = TripFetcher(baseURL: URL(string: "http://localhost:8787")!, language: "nl")
        let request = fetcher.request(from: "ZD", to: "ASD", after: ams("2026-12-21T08:23"))
        XCTAssertEqual(request.url?.absoluteString, "http://localhost:8787/v3/trips?fromStation=ZD&toStation=ASD&lang=nl&dateTime=2026-12-21T08:23:00%2B01:00")
    }
}
