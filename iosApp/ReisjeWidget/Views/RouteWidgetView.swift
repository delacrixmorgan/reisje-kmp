import SwiftUI
import WidgetKit

/// The widget's colours. Mirror of `FavouriteColor.widgetColors` in shared/.../ui/theme/ReisjeColors.kt
/// (checked by `ContrastTest`): light fills the widget with the favourite colour; dark drops the colour
/// field and keeps the favourite colour on the number only.
struct WidgetPalette {
    var background: Color
    var text: Color
    var secondary: Color
    var number: Color
    var chipLine: Color
    var chipText: Color
    var panel: Color

    init(color: String?, dark: Bool) {
        let ink = Color(hex: 0x202221)
        let fill: Color, accent: Color
        switch color {
        case "orange": (fill, accent) = (Color(hex: 0xF26522), Color(hex: 0xFF9B6B))
        case "green": (fill, accent) = (Color(hex: 0x00712A), Color(hex: 0x5CC47F))
        case "ink": (fill, accent) = (ink, Color(hex: 0xF2F1EC))
        case "blue": (fill, accent) = (Color(hex: 0x005599), Color(hex: 0x6FB1EA))
        default: (fill, accent) = (.white, ink) // no route: a neutral card
        }
        if dark {
            background = Color(hex: 0x2C2E2D)
            text = Color(hex: 0xF2F1EC)
            secondary = Color(hex: 0xA8ABA9)
            number = color == nil ? text : accent
            chipLine = Color(hex: 0x5A5D5B)
            chipText = Color(hex: 0xC9CBCA)
            panel = .white.opacity(0.06)
        } else {
            let onColor = color == "orange" || color == nil ? ink : .white
            background = fill
            text = onColor
            secondary = color == nil ? Color(hex: 0x5F6361) : onColor
            number = onColor
            chipLine = color == "orange" ? ink.opacity(0.55) : .white.opacity(0.6)
            chipText = onColor
            panel = .white.opacity(color == "green" ? 0.12 : 0.16)
        }
    }
}

extension Color {
    init(hex: UInt32) {
        self.init(red: Double((hex >> 16) & 0xFF) / 255, green: Double((hex >> 8) & 0xFF) / 255, blue: Double(hex & 0xFF) / 255)
    }
}

/// Figtree, bundled with the extension (UIAppFonts). Fixed sizes: a widget has a fixed frame.
enum Figtree {
    static func medium(_ size: CGFloat) -> Font { .custom("Figtree-Medium", fixedSize: size) }
    static func semibold(_ size: CGFloat) -> Font { .custom("Figtree-SemiBold", fixedSize: size) }
    static func bold(_ size: CGFloat) -> Font { .custom("Figtree-Bold", fixedSize: size) }
    static func extraBold(_ size: CGFloat) -> Font { .custom("Figtree-ExtraBold", fixedSize: size) }
}

/// `String(localized:)` in the app's language instead of the phone's. (A `Text("…")` follows `\.locale` by itself.)
func translated(_ text: LocalizedStringResource, _ locale: Locale) -> String {
    var text = text
    text.locale = locale
    return String(localized: text)
}

/// "7 min", "1 h 2 min", or "Now".
func minutesText(_ minutes: Int, _ locale: Locale) -> String {
    if minutes <= 0 { return translated("Now", locale) }
    if minutes < 60 { return translated("\(minutes) min", locale) }
    return translated("\(minutes / 60) h \(minutes % 60) min", locale)
}

struct RouteWidgetView: View {
    @Environment(\.widgetFamily) private var family
    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.widgetRenderingMode) private var renderingMode
    let entry: RouteEntry

    private var route: WidgetSnapshot.Route? {
        if case .showing(let route) = entry.state { return route }
        return nil
    }

    /// Tinted (accented) Home Screens are drawn from the dark layout; iOS recolours it.
    private var palette: WidgetPalette {
        WidgetPalette(color: route?.color, dark: colorScheme == .dark || renderingMode != .fullColor)
    }

    var body: some View {
        content
            .environment(\.locale, entry.locale)
            .widgetURL(URL(string: route.map { "reisje://route/\($0.id)" } ?? "reisje://home"))
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(sentence)
            .containerBackground(for: .widget) {
                if family == .systemSmall || family == .systemMedium { palette.background } else { Color.clear }
            }
    }

    @ViewBuilder private var content: some View {
        switch family {
        case .accessoryCircular: CircularView(content: entry.content)
        case .accessoryRectangular: RectangularView(route: route, state: entry.state, content: entry.content)
        case .accessoryInline: InlineView(state: entry.state, content: entry.content)
        case .systemMedium: HomeView(entry: entry, palette: palette, medium: true)
        default: HomeView(entry: entry, palette: palette, medium: false)
        }
    }

    /// "To work. Zaandam to Amsterdam C. 08:14, leaves in 2 minutes." (DESIGN.md §9)
    private var sentence: String {
        let locale = entry.locale
        guard let route else { return messageLines(entry.state, entry.content, entry.locale).joined(separator: ". ") }
        var parts = [String]()
        if !route.name.isEmpty { parts.append(route.name) }
        parts.append(translated("\(route.from) to \(route.to)", locale))
        switch entry.content {
        case .trains(let next, _):
            let leaves = next.minutesLeft <= 0 ? translated("leaving now", locale) : translated("leaves in \(next.minutesLeft) minutes", locale)
            parts.append("\(next.time), \(leaves)")
        default:
            parts.append(contentsOf: messageLines(entry.state, entry.content, entry.locale))
        }
        return parts.joined(separator: ". ") + "."
    }
}

/// Title and body for everything that isn't a countdown.
func messageLines(_ state: WidgetState, _ content: WidgetContent, _ locale: Locale) -> [String] {
    switch state {
    case .deleted: return [translated("Route deleted", locale), translated("Touch and hold, then Edit Widget to pick another route.", locale)]
    case .noRoutes: return [translated("No routes yet", locale), translated("Add a route in Reisje.", locale)]
    case .noData: return [translated("No times yet", locale), translated("Open Reisje to update the times.", locale)]
    case .showing:
        if case .firstTomorrow(let train) = content {
            return [translated("No more trains tonight", locale), translated("First train \(train.time)", locale)]
        }
        return [translated("No times yet", locale), translated("Open Reisje to update the times.", locale)]
    }
}

// MARK: - Home Screen (DESIGN.md §8, 16-widget-small-component.png, 17-widget-medium-component.png)

private struct HomeView: View {
    let entry: RouteEntry
    let palette: WidgetPalette
    let medium: Bool

    var body: some View {
        if case .showing(let route) = entry.state {
            GeometryReader { geometry in
                HStack(spacing: 12) {
                    leftColumn(route)
                        // 134 of 364 in the design: about 40% of the space beside the gap.
                        .frame(width: medium ? (geometry.size.width - 12) * 0.4 : nil)
                    if medium, case .trains(_, let later) = entry.content, !later.isEmpty {
                        Panel(trains: later, palette: palette)
                    }
                }
            }
        } else {
            VStack(alignment: .leading) {
                Spacer(minLength: 0)
                Message(lines: messageLines(entry.state, entry.content, entry.locale), palette: palette)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private func leftColumn(_ route: WidgetSnapshot.Route) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            RouteLines(route: route, palette: palette)
            if medium, case .trains(let next, _) = entry.content {
                // Time and type belong to the route; the countdown has the bottom right to itself.
                BottomRow(train: next, then: [], chip: true, palette: palette)
                    .padding(.top, 4)
            }
            Spacer(minLength: medium ? 0 : 4)
            switch entry.content {
            case .trains(let next, let later):
                CountdownNumber(minutes: next.minutesLeft, color: palette.number)
                    .frame(maxWidth: .infinity, alignment: .trailing)
                if !medium {
                    // Whatever fits this phone's small widget (an iPhone's is narrower than the 170 mock-up):
                    // "08:14 [IC] then 7, 11", then one number, then without the chip, then the time and chip only.
                    let then = WidgetCountdown.thenMinutes(later)
                    let first = Array(then.prefix(1))
                    ViewThatFits(in: .horizontal) {
                        BottomRow(train: next, then: then, chip: true, palette: palette)
                        BottomRow(train: next, then: first, chip: true, palette: palette)
                        BottomRow(train: next, then: then, chip: false, palette: palette)
                        BottomRow(train: next, then: first, chip: false, palette: palette)
                        BottomRow(train: next, then: [], chip: true, palette: palette)
                    }
                }
            default:
                Message(lines: messageLines(entry.state, entry.content, entry.locale), palette: palette)
            }
        }
    }
}

/// "08:14 [IC] … then 7, 11": never wraps; ViewThatFits picks how much of it is shown.
private struct BottomRow: View {
    let train: WidgetTrain
    let then: [Int]
    let chip: Bool
    let palette: WidgetPalette

    var body: some View {
        // A size under the design's 17/15: iPhone small widgets are narrower than the 170 mock-up.
        HStack(spacing: 5) {
            Text(train.time).font(Figtree.extraBold(16)).monospacedDigit().fixedSize()
            if chip { Chip(type: train.trainType, palette: palette).fixedSize() }
            if !then.isEmpty {
                Spacer(minLength: 2)
                Text("then \(then.map(String.init).joined(separator: ", "))")
                    .font(Figtree.semibold(13)).monospacedDigit()
                    .foregroundStyle(palette.secondary)
                    .fixedSize()
            }
        }
        .foregroundStyle(palette.text)
    }
}

private struct RouteLines: View {
    let route: WidgetSnapshot.Route
    let palette: WidgetPalette

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(route.from)
            Text("→ \(route.to)")
        }
        .font(Figtree.bold(15))
        .lineLimit(1)
        .foregroundStyle(palette.secondary)
    }
}

/// "2 min" with a big number, "1 h 2 min", or "Now" (`countdownWidget`, 56 / 800).
private struct CountdownNumber: View {
    let minutes: Int
    let color: Color

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: 3) {
            if minutes <= 0 {
                Text("Now").font(Figtree.extraBold(44))
            } else if minutes < 60 {
                Text(verbatim: "\(minutes)").font(Figtree.extraBold(56)).monospacedDigit()
                Text("min").font(Figtree.bold(17))
            } else {
                Text(verbatim: "\(minutes / 60)").font(Figtree.extraBold(40)).monospacedDigit()
                Text("h").font(Figtree.bold(17))
                Text(verbatim: "\(minutes % 60)").font(Figtree.extraBold(40)).monospacedDigit()
                Text("min").font(Figtree.bold(17))
            }
        }
        .kerning(-1.5)
        .lineLimit(1)
        .minimumScaleFactor(0.6)
        .foregroundStyle(color)
        .widgetAccentable()
    }
}

/// The train-type chip: an outline only, identical for every type (DESIGN.md §6).
private struct Chip: View {
    let type: String
    let palette: WidgetPalette

    var body: some View {
        Text(type)
            .font(Figtree.bold(11))
            .foregroundStyle(palette.chipText)
            .padding(.horizontal, 5)
            .padding(.vertical, 1)
            .overlay(RoundedRectangle(cornerRadius: 5).strokeBorder(palette.chipLine, lineWidth: 1))
    }
}

/// The medium widget's panel: the three trains after the next one.
private struct Panel: View {
    @Environment(\.locale) private var locale
    let trains: [WidgetTrain]
    let palette: WidgetPalette

    var body: some View {
        VStack(spacing: 0) {
            ForEach(trains, id: \.self) { train in
                ViewThatFits(in: .horizontal) {
                    row(train, chip: true)
                    row(train, chip: false)
                }
                .frame(maxHeight: .infinity) // equal shares of the panel's height
            }
        }
        .foregroundStyle(palette.text)
        .padding(.horizontal, 12)
        .padding(.vertical, 6)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(RoundedRectangle(cornerRadius: 16).fill(palette.panel))
    }

    /// "08:19 [SPR] … 7 min"; without the chip when the panel is narrow. The minutes always fit.
    private func row(_ train: WidgetTrain, chip: Bool) -> some View {
        HStack(spacing: 6) {
            Text(train.time).font(Figtree.medium(16)).monospacedDigit().fixedSize()
            if chip { Chip(type: train.trainType, palette: palette).fixedSize() }
            Spacer(minLength: 4)
            Text(minutesText(train.minutesLeft, locale)).font(Figtree.extraBold(17)).monospacedDigit().fixedSize()
        }
    }
}

private struct Message: View {
    let lines: [String]
    let palette: WidgetPalette

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            if let title = lines.first { Text(title).font(Figtree.extraBold(16)).foregroundStyle(palette.text) }
            ForEach(lines.dropFirst(), id: \.self) { Text($0).font(Figtree.semibold(13)).foregroundStyle(palette.secondary) }
        }
        .lineLimit(3)
    }
}

// MARK: - Lock Screen (iOS tints these itself; colour lives on the Home Screen)

/// A ring that fills as departure nears, with the minutes inside.
private struct CircularView: View {
    @Environment(\.locale) private var locale
    let content: WidgetContent

    var body: some View {
        if case .trains(let next, _) = content {
            Gauge(value: WidgetCountdown.ringProgress(next.minutesLeft)) {
                EmptyView()
            } currentValueLabel: {
                if next.minutesLeft <= 0 {
                    Text("Now").font(Figtree.extraBold(14))
                } else if next.minutesLeft < 60 {
                    VStack(spacing: -3) {
                        Text(verbatim: "\(next.minutesLeft)").font(Figtree.extraBold(22)).monospacedDigit()
                        Text("min").font(Figtree.bold(11))
                    }
                } else {
                    Text(minutesText(next.minutesLeft, locale)).font(Figtree.bold(10)).minimumScaleFactor(0.6)
                }
            }
            .gaugeStyle(.accessoryCircularCapacity)
            .widgetAccentable()
        } else {
            ZStack {
                AccessoryWidgetBackground()
                Text(verbatim: "–").font(Figtree.extraBold(22))
            }
        }
    }
}

/// "→ Amsterdam C." / "08:14 · in 2 min" / "then 7, 11 min".
private struct RectangularView: View {
    @Environment(\.locale) private var locale
    let route: WidgetSnapshot.Route?
    let state: WidgetState
    let content: WidgetContent

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            if let route {
                Text("→ \(route.to)").font(Figtree.bold(15)).widgetAccentable()
            }
            switch (route, content) {
            case (.some, .trains(let next, let later)):
                Text(next.minutesLeft <= 0 ? "\(next.time) · \(minutesText(0, locale))" : "\(next.time) · in \(minutesText(next.minutesLeft, locale))")
                    .font(Figtree.extraBold(17)).monospacedDigit()
                let then = later.map(\.minutesLeft).filter { (1...59).contains($0) }.prefix(2)
                if !then.isEmpty {
                    Text("then \(then.map(String.init).joined(separator: ", ")) min").font(Figtree.semibold(14)).monospacedDigit()
                }
            default:
                ForEach(messageLines(state, content, locale), id: \.self) { Text($0).font(Figtree.semibold(14)) }
            }
        }
        .lineLimit(1)
        .minimumScaleFactor(0.8)
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// Above the clock: "08:14 · in 2 min". System font only.
private struct InlineView: View {
    @Environment(\.locale) private var locale
    let state: WidgetState
    let content: WidgetContent

    var body: some View {
        if case .trains(let next, _) = content {
            Text(next.minutesLeft <= 0 ? "\(next.time) · \(minutesText(0, locale))" : "\(next.time) · in \(minutesText(next.minutesLeft, locale))")
        } else {
            Text(messageLines(state, content, locale).first ?? "")
        }
    }
}
