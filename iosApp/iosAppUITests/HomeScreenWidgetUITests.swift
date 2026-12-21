import XCTest

/// Phase 6: puts the Reisje widget on the simulator's Home Screen through SpringBoard, photographs it
/// (live trains through the proxy), taps it, then removes it again. SpringBoard's controls change
/// between iOS versions (checked on iOS 27.2), so look here first when this fails after an update.
@MainActor
final class HomeScreenWidgetUITests: XCTestCase {
    private let springboard = XCUIApplication(bundleIdentifier: "com.apple.springboard")
    private var app: XCUIApplication!

    override func setUp() async throws {
        continueAfterFailure = false
        app = XCUIApplication()
        app.launchArguments = ["-reisjeSkipFirstLaunch"]
        app.launch()
    }

    func testWidgetOnHomeScreen() {
        useSampleFavourites()
        XCUIDevice.shared.press(.home)
        removeReisjeWidgets()

        addWidget(medium: false)
        addWidget(medium: true)
        springboard.buttons["Done"].tap()
        sleep(3)

        // Both show the first favourite ("To work") until a route is picked, with its trains.
        let widgets = reisjeWidgets()
        XCTAssertTrue(widgets.firstMatch.waitForExistence(timeout: 20), "the widget's sentence")
        XCTAssertEqual(widgets.count, 2)
        XCTAssertTrue(widgets.firstMatch.label.contains("leaves in") || widgets.firstMatch.label.contains("leaving now"), widgets.firstMatch.label)
        screenshot("home-screen-widgets")

        // A minute later the timeline has moved on by itself.
        sleep(61)
        screenshot("home-screen-widgets-a-minute-later")

        // Tapping a widget opens its route.
        widgets.firstMatch.tap()
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: 10), "the tap opens Reisje")
        sleep(2)
        screenshot("after-widget-tap")
        XCTAssertTrue(app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS 'Later'")).firstMatch.waitForExistence(timeout: 10))
        XCTAssertTrue(app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS 'To work'")).firstMatch.exists, "the widget's own route")

        XCUIDevice.shared.press(.home)
        removeReisjeWidgets()
    }

    // MARK: SpringBoard

    private func reisjeWidgets() -> XCUIElementQuery {
        springboard.descendants(matching: .any).matching(NSPredicate(format: "label BEGINSWITH 'To work. Zaandam to Amsterdam C.'"))
    }

    /// Edit ▸ Add Widget ▸ search "Reisje" ▸ (swipe to medium) ▸ Add Widget.
    private func addWidget(medium: Bool) {
        enterEditMode()
        springboard.buttons.matching(NSPredicate(format: "label CONTAINS 'Add Widget'")).firstMatch.tap()
        let search = springboard.searchFields["Search Widgets"]
        XCTAssertTrue(search.waitForExistence(timeout: 5))
        search.tap()
        search.typeText("Reisje")
        let result = springboard.cells.matching(NSPredicate(format: "label == 'Reisje'")).firstMatch
        XCTAssertTrue(result.waitForExistence(timeout: 5), "Reisje in the widget gallery")
        result.tap()
        let add = springboard.buttons.matching(NSPredicate(format: "label CONTAINS 'Add Widget'")).firstMatch
        XCTAssertTrue(add.waitForExistence(timeout: 5))
        if medium {
            springboard.coordinate(withNormalizedOffset: CGVector(dx: 0.8, dy: 0.45))
                .press(forDuration: 0.05, thenDragTo: springboard.coordinate(withNormalizedOffset: CGVector(dx: 0.2, dy: 0.45)))
            sleep(1)
        }
        screenshot(medium ? "gallery-medium" : "gallery-small")
        add.tap()
        sleep(2)
    }

    private func enterEditMode() {
        if springboard.buttons["Edit"].exists && springboard.buttons["Done"].exists {
            springboard.buttons["Edit"].tap()
        } else {
            springboard.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.6)).press(forDuration: 1.5)
            XCTAssertTrue(springboard.buttons["Edit"].waitForExistence(timeout: 5))
            springboard.buttons["Edit"].tap()
        }
        sleep(1)
    }

    /// Touch and hold ▸ Remove Widget ▸ Remove, for every Reisje widget left from a run.
    private func removeReisjeWidgets() {
        let any = springboard.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS 'Zaandam to' OR label CONTAINS 'Route deleted' OR label CONTAINS 'No times yet'"))
        var guardCount = 0
        while any.firstMatch.waitForExistence(timeout: 2), guardCount < 6 {
            guardCount += 1
            any.firstMatch.press(forDuration: 1.5)
            let remove = springboard.buttons.matching(NSPredicate(format: "label CONTAINS 'Remove Widget'")).firstMatch
            guard remove.waitForExistence(timeout: 3) else { break }
            remove.tap()
            let confirm = springboard.alerts.buttons["Remove"]
            if confirm.waitForExistence(timeout: 3) { confirm.tap() }
            sleep(1)
        }
        if springboard.buttons["Done"].exists { springboard.buttons["Done"].tap() }
    }

    // MARK: App

    private func useSampleFavourites() {
        let logo = app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS 'Reisje'")).firstMatch
        XCTAssertTrue(logo.waitForExistence(timeout: 10))
        logo.press(forDuration: 1.2)
        let element = { [app = app!] (text: String) in app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", text)).firstMatch }
        XCTAssertTrue(element("Reisje · debug").waitForExistence(timeout: 5))
        element("Delete all favourites").tap()
        element("Add sample favourites").tap()
        XCTAssertTrue(element("3 saved now").waitForExistence(timeout: 5))
        // Let Home fetch, so the snapshot has trains before the widget reads it.
        app.coordinate(withNormalizedOffset: CGVector(dx: 0, dy: 0.5))
            .press(forDuration: 0.05, thenDragTo: app.coordinate(withNormalizedOffset: CGVector(dx: 0.85, dy: 0.5)))
        XCTAssertTrue(element("leaves in").waitForExistence(timeout: 20) || element("leaving now").exists, "needs `npm run dev` in proxy/")
        sleep(2)
    }

    private func screenshot(_ name: String) {
        let attachment = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }
}
