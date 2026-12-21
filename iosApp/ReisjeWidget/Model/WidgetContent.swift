import Foundation

/// One train as a widget shows it.
struct WidgetTrain: Sendable, Equatable, Hashable {
    var departure: Date
    var trainType: String
    var rideMinutes: Int
    /// Whole minutes left, rounded down; 0 shows "Now".
    var minutesLeft: Int
}

/// What a widget shows for one route at one moment.
/// Mirror of shared/.../domain/WidgetContent.kt and the Countdown rules it builds on (PLAN.md phase 2).
enum WidgetContent: Sendable, Equatable {
    /// `next` is the big countdown; `later` are up to three trains after it.
    case trains(next: WidgetTrain, later: [WidgetTrain])
    /// The last train of the travel day has gone: "No more trains tonight", then the first one tomorrow.
    case firstTomorrow(WidgetTrain)
    /// Never fetched, NS lists no direct trains, or every known train has left.
    case noTimes
}

enum WidgetCountdown {
    static let panelRows = 3
    static let ringWindowMinutes = 30
    /// A train keeps showing "Now" for a minute after it leaves, then the next one moves up.
    static let leavingGrace: TimeInterval = 60

    static let amsterdam: Calendar = {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Europe/Amsterdam")!
        return calendar
    }()

    /// Rounded down; exactly 8 minutes before departure it shows 7, so a minute tick lands on the change.
    static func minutesLeft(_ departure: Date, at now: Date) -> Int {
        let nanos = Int64((departure.timeIntervalSince(now) * 1_000_000_000).rounded(.towardZero))
        return nanos <= 0 ? 0 : Int((nanos - 1) / 60_000_000_000)
    }

    static func isGone(_ item: WidgetSnapshot.Item, at now: Date) -> Bool {
        now >= item.departure.addingTimeInterval(leavingGrace)
    }

    /// A travel day runs from 04:00 to 04:00 Amsterdam time, so a train at 00:40 belongs to the evening before.
    static func travelDay(_ date: Date) -> Date {
        let day = amsterdam.startOfDay(for: date)
        return amsterdam.component(.hour, from: date) < 4 ? amsterdam.date(byAdding: .day, value: -1, to: day)! : day
    }

    static func nextTravelDayStart(after date: Date) -> Date {
        let next = amsterdam.date(byAdding: .day, value: 1, to: travelDay(date))!
        return amsterdam.date(bySettingHour: 4, minute: 0, second: 0, of: next)!
    }

    static func content(_ items: [WidgetSnapshot.Item], at now: Date) -> WidgetContent {
        let upcoming = items.filter { !isGone($0, at: now) }.sorted { $0.departureEpochSeconds < $1.departureEpochSeconds }
        guard let first = upcoming.first else { return .noTimes }
        let today = travelDay(now)
        let todays = upcoming.filter { travelDay($0.departure) <= today }
        let train = { (item: WidgetSnapshot.Item) in
            WidgetTrain(departure: item.departure, trainType: item.trainType, rideMinutes: item.rideMinutes, minutesLeft: minutesLeft(item.departure, at: now))
        }
        guard let next = todays.first else { return .firstTomorrow(train(first)) }
        return .trains(next: train(next), later: todays.dropFirst().prefix(panelRows).map(train))
    }

    /// The next moment `content` can change on its own; nil when no train is left to watch.
    static func nextChange(_ items: [WidgetSnapshot.Item], after now: Date) -> Date? {
        let watched = items.filter { !isGone($0, at: now) }
        guard !watched.isEmpty else { return nil }
        var candidates: [Date] = [nextTravelDayStart(after: now)]
        for item in watched {
            let left = item.departure.timeIntervalSince(now)
            if left > 0 {
                let toBoundary = left.truncatingRemainder(dividingBy: 60)
                candidates.append(now.addingTimeInterval(toBoundary < 0.001 ? 60 : toBoundary))
            }
            candidates.append(item.departure.addingTimeInterval(leavingGrace))
        }
        return candidates.min()
    }

    /// "then 7, 11" on the small widget: two numbers only when they have at most three digits between them.
    static func thenMinutes(_ later: [WidgetTrain]) -> [Int] {
        let minutes = Array(later.map(\.minutesLeft).filter { (1...59).contains($0) }.prefix(2))
        return minutes.map { String($0).count }.reduce(0, +) <= 3 ? minutes : Array(minutes.prefix(1))
    }

    /// 0 at 30 minutes or more, 1 when it leaves.
    static func ringProgress(_ minutesLeft: Int) -> Double {
        1 - Double(min(max(minutesLeft, 0), ringWindowMinutes)) / Double(ringWindowMinutes)
    }

    /// The newer list is the truth for the span it covers; the older one only adds trains planned after it.
    static func merge(newer: [WidgetSnapshot.Item], older: [WidgetSnapshot.Item]) -> [WidgetSnapshot.Item] {
        guard let lastPlanned = newer.map(\.plannedEpochSeconds).max() else { return [] }
        var seen = Set<String>()
        return (newer + older.filter { $0.plannedEpochSeconds > lastPlanned })
            .filter { seen.insert("\($0.plannedEpochSeconds)-\($0.trainType)").inserted }
            .sorted { $0.departureEpochSeconds < $1.departureEpochSeconds }
    }

    /// The moments a timeline needs an entry: now, then every change, for up to `horizon`.
    static func entryDates(_ items: [WidgetSnapshot.Item], from now: Date, horizon: TimeInterval = 2 * 60 * 60, limit: Int = 200) -> [Date] {
        var dates = [now]
        var cursor = now
        let end = now.addingTimeInterval(horizon)
        while dates.count < limit, let next = nextChange(items, after: cursor), next <= end {
            dates.append(next)
            cursor = next
        }
        return dates
    }
}

extension WidgetTrain {
    /// "08:14", Amsterdam time.
    var time: String {
        let c = WidgetCountdown.amsterdam.dateComponents([.hour, .minute], from: departure)
        return String(format: "%02d:%02d", c.hour ?? 0, c.minute ?? 0)
    }
}
