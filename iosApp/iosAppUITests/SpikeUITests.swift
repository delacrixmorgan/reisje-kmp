import CoreLocation
import XCTest

/// Widgets (phase 6), first launch (phase 5), managing favourites (phase 4), Home and Route (phase 3), plus the phase 0
/// spikes and phase 1 gallery on the debug menu. Favourites are stored, so each test that needs them
/// sets them up itself. Tests start past the first launch (`-reisjeSkipFirstLaunch`) unless they test it.
/// Needs the local proxy (`npm run dev` in proxy/) for live times.
@MainActor
final class SpikeUITests: XCTestCase {
    private var app: XCUIApplication!

    override func setUp() async throws {
        continueAfterFailure = false
        app = XCUIApplication()
        app.launchArguments = ["-reisjeSkipFirstLaunch"]
        app.launch()
    }

    /// Starts again as a fresh install: no favourites, Welcome first, location never asked.
    private func relaunchAsFreshInstall() {
        app.terminate()
        app.resetAuthorizationStatus(for: .location)
        app.launchArguments = ["-reisjeFirstLaunch"]
        app.launch()
    }

    /// Phase 5, "Done when": a fresh install to a saved first favourite in under a minute, with location.
    /// The simulator stands about 100 m from Zaandam station, so New favourite starts from there.
    func testFirstLaunchWithLocation() {
        XCUIDevice.shared.location = XCUILocation(location: CLLocation(latitude: 52.4380, longitude: 4.8140))
        relaunchAsFreshInstall()
        let start = Date()

        XCTAssertTrue(exact("Get started").waitForExistence(timeout: 10))
        attachScreenshot("welcome")
        exact("Get started").tap()
        XCTAssertTrue(exact("Use my location").waitForExistence(timeout: 5))
        attachScreenshot("nearest-station")
        exact("Use my location").tap()

        // The system prompt, with our NSLocationWhenInUseUsageDescription.
        let springboard = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        let allow = springboard.buttons.matching(NSPredicate(format: "label CONTAINS 'While Using'")).firstMatch
        XCTAssertTrue(allow.waitForExistence(timeout: 10), "the location prompt")
        XCTAssertTrue(springboard.staticTexts.matching(NSPredicate(format: "label CONTAINS 'nearest station'")).firstMatch.exists, "our reason is shown")
        attachScreenshot("location-prompt")
        allow.tap()

        XCTAssertTrue(element("No routes yet").waitForExistence(timeout: 5))
        XCTAssertTrue(element("Good to know").exists)
        attachScreenshot("empty-home")
        element("Add your first route").tap()

        // From is the nearest station, tagged; the search has moved on to To.
        XCTAssertTrue(element("Zaandam, Nearest").waitForExistence(timeout: 15), "From filled from location")
        attachScreenshot("new-favourite-nearest")
        search("ams c")
        XCTAssertTrue(exact("To, Amsterdam Centraal").waitForExistence(timeout: 10))
        element("Save favourite").tap()
        passAddWidget(screenshot: "add-widget-after-save")
        XCTAssertTrue(element("Also saved").waitForExistence(timeout: 20))
        let seconds = Date().timeIntervalSince(start)
        attachScreenshot("home-first-favourite")
        XCTAssertLessThan(seconds, 60, "launch to saved favourite took \(Int(seconds)) s")

        // Next launch: straight to Home.
        app.terminate()
        app.launchArguments = []
        app.launch()
        XCTAssertTrue(element("Also saved").waitForExistence(timeout: 20))
        XCTAssertFalse(exact("Get started").exists)
    }

    /// Phase 5: Skip works, nothing asks for location, and the first favourite is picked by hand.
    func testFirstLaunchWithoutLocation() {
        relaunchAsFreshInstall()
        let start = Date()
        XCTAssertTrue(exact("Get started").waitForExistence(timeout: 10))
        exact("Get started").tap()
        XCTAssertTrue(exact("Skip").waitForExistence(timeout: 5))
        exact("Skip").tap()

        XCTAssertTrue(element("No routes yet").waitForExistence(timeout: 5))
        let springboard = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        XCTAssertFalse(springboard.alerts.firstMatch.exists, "no location prompt")
        element("Add your first route").tap()

        search("zaandam")
        XCTAssertTrue(exact("From, Zaandam").waitForExistence(timeout: 10), "From was empty: no Nearest")
        search("ams c")
        XCTAssertTrue(exact("To, Amsterdam Centraal").waitForExistence(timeout: 10))
        element("Save favourite").tap()
        passAddWidget()
        XCTAssertTrue(element("Also saved").waitForExistence(timeout: 20))
        let seconds = Date().timeIntervalSince(start)
        XCTAssertLessThan(seconds, 60, "launch to saved favourite took \(Int(seconds)) s")
    }

    /// Settings › Reset app: Cancel keeps everything; Reset goes back to Welcome, also after a restart.
    func testResetApp() {
        useSampleFavourites()
        XCTAssertTrue(element("Also saved").waitForExistence(timeout: 10))
        exact("Settings").tap()
        XCTAssertTrue(exact("Reset app").waitForExistence(timeout: 5))
        app.swipeUp()
        exact("Reset app").tap()
        XCTAssertTrue(exact("Cancel").waitForExistence(timeout: 5))
        attachScreenshot("reset-app")
        exact("Cancel").tap()
        XCTAssertTrue(exact("Cancel").waitForNonExistence(timeout: 5))

        exact("Reset app").tap()
        XCTAssertTrue(exact("Reset").waitForExistence(timeout: 5))
        exact("Reset").tap()
        XCTAssertTrue(exact("Get started").waitForExistence(timeout: 10))

        app.terminate()
        app.launchArguments = []
        app.launch()
        XCTAssertTrue(exact("Get started").waitForExistence(timeout: 10), "like a new install")
        exact("Get started").tap()
        XCTAssertTrue(exact("Skip").waitForExistence(timeout: 5))
        exact("Skip").tap()
        XCTAssertTrue(element("No routes yet").waitForExistence(timeout: 5), "the routes are gone")
    }

    /// Compose merges a clickable row's texts into one element, so match on "label contains".
    private func element(_ text: String) -> XCUIElement {
        app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", text)).firstMatch
    }

    private func swipeBackFromLeftEdge() {
        let start = app.coordinate(withNormalizedOffset: CGVector(dx: 0.0, dy: 0.5))
        let end = app.coordinate(withNormalizedOffset: CGVector(dx: 0.85, dy: 0.5))
        start.press(forDuration: 0.05, thenDragTo: end)
    }

    /// Debug builds: touch and hold the logo on Home.
    private func openDebugMenu() {
        let logo = element("Reisje")
        XCTAssertTrue(logo.waitForExistence(timeout: 10))
        logo.press(forDuration: 1.2)
        XCTAssertTrue(element("Reisje · debug").waitForExistence(timeout: 5))
    }

    /// An element whose label is exactly [text] (CONTAINS would also match "Delete To work?").
    private func exact(_ text: String) -> XCUIElement {
        app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", text)).firstMatch
    }

    /// Debug menu: replace whatever is stored with the sample favourites (To work, Home, Airport).
    private func useSampleFavourites() {
        openDebugMenu()
        element("Delete all favourites").tap()
        element("Add sample favourites").tap()
        XCTAssertTrue(element("3 saved now").waitForExistence(timeout: 5))
        swipeBackFromLeftEdge()
        XCTAssertTrue(element("Also saved").waitForExistence(timeout: 5))
    }

    private func deleteAllFavourites() {
        openDebugMenu()
        element("Delete all favourites").tap()
        XCTAssertTrue(element("0 saved now").waitForExistence(timeout: 5))
        swipeBackFromLeftEdge()
    }

    /// Types into the station search field that has just appeared, then presses the search key.
    private func search(_ text: String) {
        XCTAssertTrue(exact("Search for a station").waitForExistence(timeout: 5))
        XCTAssertTrue(app.keyboards.firstMatch.waitForExistence(timeout: 5))
        Thread.sleep(forTimeInterval: 0.5) // the field takes focus a frame after it appears
        app.typeText(text + "\n")
    }

    private func attachScreenshot(_ name: String) {
        let attachment = XCTAttachment(screenshot: app.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }

    /// Phase 4: New favourite (with the way back), Edit mode, Edit favourite, delete with Undo, and
    /// everything still there after the app restarts. Live NS answers through the proxy.
    func testManageFavourites() {
        deleteAllFavourites()
        XCTAssertTrue(element("No routes yet").waitForExistence(timeout: 5))
        attachScreenshot("empty-home")

        // New favourite: the From search has focus; the keyboard's search key takes the best match.
        element("Add your first route").tap()
        XCTAssertTrue(exact("New favourite").waitForExistence(timeout: 5))
        search("zaandam")
        XCTAssertTrue(exact("From, Zaandam").waitForExistence(timeout: 10))
        search("ams c")
        XCTAssertTrue(exact("To, Amsterdam Centraal").waitForExistence(timeout: 10))
        XCTAssertTrue(element("Also adds Amsterdam Centraal → Zaandam").exists)

        // Zaandam → Haarlem has no direct trains: NS says so, and Save is off.
        exact("To, Amsterdam Centraal").tap()
        search("haarlem")
        XCTAssertTrue(element("No direct trains between these stations").waitForExistence(timeout: 20), "needs `npm run dev` in proxy/")
        XCTAssertFalse(exact("Save favourite").isEnabled)
        attachScreenshot("new-favourite-no-direct")
        exact("To, Haarlem").tap()
        search("ams c")
        XCTAssertTrue(exact("To, Amsterdam Centraal").waitForExistence(timeout: 10))
        XCTAssertFalse(element("No direct trains").exists)

        app.textViews.matching(NSPredicate(format: "label BEGINSWITH 'Name'")).firstMatch.tap()
        app.typeText("To work")
        attachScreenshot("new-favourite")
        element("Save favourite").tap()
        passAddWidget()
        XCTAssertTrue(element("Also saved").waitForExistence(timeout: 20))
        XCTAssertTrue(element("To work").exists)
        XCTAssertTrue(element("Amsterdam C. to Zaandam").exists, "the way back was saved too")
        attachScreenshot("home-after-save")

        // Edit mode: the big countdown is pinned at the top, so dragging the way back above it does nothing.
        exact("Edit").tap()
        XCTAssertTrue(element("Edit favourites").waitForExistence(timeout: 5))
        XCTAssertTrue(element("Big countdown").exists)
        let back = element("Amsterdam C. → Zaandam")
        let work = element("To work, Zaandam")
        XCTAssertTrue(back.exists && work.exists)
        // The handle sits just left of the row's tappable middle.
        let handle = back.coordinate(withNormalizedOffset: CGVector(dx: 0, dy: 0.5)).withOffset(CGVector(dx: -24, dy: 0))
        handle.press(forDuration: 0.1, thenDragTo: handle.withOffset(CGVector(dx: 0, dy: -(back.frame.height + 30))))
        Thread.sleep(forTimeInterval: 1)
        XCTAssertTrue(element("To work, Zaandam → Amsterdam C., Big countdown").exists, "still pinned")
        XCTAssertLessThan(work.frame.minY, back.frame.minY)

        // "Make big countdown" puts it at the top instead.
        exact("Make big countdown, Amsterdam C. → Zaandam").tap()
        XCTAssertTrue(element("Amsterdam C. → Zaandam, Big countdown").waitForExistence(timeout: 5), "chosen as the big countdown")
        Thread.sleep(forTimeInterval: 1)
        XCTAssertLessThan(back.frame.minY, work.frame.minY)
        attachScreenshot("edit-mode-reordered")

        // Edit favourite: name the way back and put it on top at set times.
        back.tap()
        XCTAssertTrue(exact("Edit favourite").waitForExistence(timeout: 5))
        app.textViews.matching(NSPredicate(format: "label BEGINSWITH 'Name'")).firstMatch.tap()
        app.typeText("Home")
        element("Put on top at set times").tap()
        XCTAssertTrue(element("Start time").waitForExistence(timeout: 5))
        attachScreenshot("edit-favourite")
        element("Save changes").tap()
        XCTAssertTrue(element("Home, Amsterdam C. → Zaandam").waitForExistence(timeout: 5))

        // Delete from Edit favourite: dialog, then back here with Undo. The rows have no delete button.
        XCTAssertFalse(element("Delete To work").exists)
        element("To work, Zaandam").tap()
        XCTAssertTrue(exact("Delete favourite").waitForExistence(timeout: 5))
        exact("Delete favourite").tap()
        XCTAssertTrue(element("Keep it").waitForExistence(timeout: 5))
        attachScreenshot("delete-dialog")
        exact("Delete").tap()
        XCTAssertTrue(element("To work deleted").waitForExistence(timeout: 5))
        XCTAssertFalse(element("To work, Zaandam").exists)
        exact("Undo").tap()
        XCTAssertTrue(element("To work, Zaandam").waitForExistence(timeout: 5))

        // Swipe the route left: deleted at once, with Undo.
        element("To work, Zaandam").swipeLeft()
        XCTAssertTrue(element("To work deleted").waitForExistence(timeout: 5))
        XCTAssertFalse(element("Keep it").exists, "a swipe doesn't ask")
        XCTAssertFalse(element("To work, Zaandam").exists)
        exact("Undo").tap()
        XCTAssertTrue(element("To work, Zaandam").waitForExistence(timeout: 5))

        // Everything survives a restart.
        app.terminate()
        app.launch()
        XCTAssertTrue(element("Also saved").waitForExistence(timeout: 20))
        XCTAssertTrue(element("Home").exists && element("To work").exists)
        attachScreenshot("home-after-restart")
    }

    /// Bottom dialogs close when dragged down; a short drag springs back, and the time wheels keep their own drags.
    func testDragBottomDialogDown() {
        useSampleFavourites()
        exact("Edit").tap()
        XCTAssertTrue(element("Edit favourites").waitForExistence(timeout: 5))
        element("To work, Zaandam").tap()
        XCTAssertTrue(exact("Delete favourite").waitForExistence(timeout: 5))

        exact("Delete favourite").tap()
        let title = element("Delete To work?")
        XCTAssertTrue(title.waitForExistence(timeout: 5))
        settle()
        let restingY = title.frame.minY
        dragSlowly(title, by: 60)
        settle()
        XCTAssertTrue(title.exists, "a short drag springs back")
        XCTAssertEqual(title.frame.minY, restingY, accuracy: 1)
        dragSlowly(title, by: 260)
        XCTAssertTrue(title.waitForNonExistence(timeout: 5), "a long drag closes it")
        XCTAssertTrue(exact("Delete favourite").exists, "nothing was deleted")

        // It opens in place again after a drag, and a flick closes it too.
        exact("Delete favourite").tap()
        XCTAssertTrue(title.waitForExistence(timeout: 5))
        settle()
        XCTAssertEqual(title.frame.minY, restingY, accuracy: 1)
        attachScreenshot("delete-dialog-reopened")
        // Not `title.swipeDown`: that stays inside the title, too short for a flick. 80 is too short to close it by distance.
        let grip = title.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5))
        grip.press(forDuration: 0.05, thenDragTo: grip.withOffset(CGVector(dx: 0, dy: 80)), withVelocity: 1200, thenHoldForDuration: 0)
        XCTAssertTrue(title.waitForNonExistence(timeout: 5), "a flick closes it")

        if !element("Start time").exists { element("Put on top at set times").tap() }
        XCTAssertTrue(element("Start time").waitForExistence(timeout: 5))
        element("Start time").tap()
        let done = exact("Done")
        XCTAssertTrue(done.waitForExistence(timeout: 5))
        settle()
        exact("Hours").swipeDown()
        settle()
        XCTAssertTrue(done.exists, "a drag on a wheel turns it")
        attachScreenshot("time-dialog")
        dragSlowly(exact("Hours"), at: CGVector(dx: -0.4, dy: 0.2), by: 300)
        XCTAssertTrue(done.waitForNonExistence(timeout: 5), "a drag beside the wheels closes it")
    }

    /// Drags down without a flick: holds still before letting go.
    private func dragSlowly(_ element: XCUIElement, at offset: CGVector = CGVector(dx: 0.5, dy: 0.5), by dy: CGFloat) {
        let start = element.coordinate(withNormalizedOffset: offset)
        start.press(forDuration: 0.05, thenDragTo: start.withOffset(CGVector(dx: 0, dy: dy)), withVelocity: .slow, thenHoldForDuration: 0.3)
    }

    /// Edit mode on the sample favourites, without live data: the big countdown is pinned, another route
    /// can take its place, the rest reorder, and a swipe deletes with Undo.
    func testEditModeBigCountdown() {
        useSampleFavourites()
        exact("Edit").tap()
        XCTAssertTrue(element("Edit favourites").waitForExistence(timeout: 5))
        let work = element("To work, Zaandam")
        let home = element("Home, Amsterdam C.")
        let airport = element("Airport, Zaandam")
        XCTAssertTrue(element("To work, Zaandam → Amsterdam C., Big countdown").exists)
        XCTAssertFalse(exact("Make big countdown, To work").exists, "it already is")
        attachScreenshot("edit-mode")

        // The pinned row can't be dragged, by its pin or by touch and hold.
        drag(work, by: 260)
        work.press(forDuration: 0.8, thenDragTo: airport)
        settle()
        XCTAssertLessThan(work.frame.minY, home.frame.minY)
        XCTAssertLessThan(home.frame.minY, airport.frame.minY)

        // The others swap with each other, but never go above it.
        drag(airport, by: -400)
        settle()
        XCTAssertLessThan(work.frame.minY, airport.frame.minY)
        XCTAssertLessThan(airport.frame.minY, home.frame.minY)

        exact("Make big countdown, Home").tap()
        XCTAssertTrue(element("Home, Amsterdam C. → Zaandam, Big countdown").waitForExistence(timeout: 5))
        settle()
        XCTAssertLessThan(home.frame.minY, work.frame.minY)
        XCTAssertLessThan(work.frame.minY, airport.frame.minY)
        XCTAssertTrue(exact("Make big countdown, To work").exists)
        attachScreenshot("edit-mode-home-pinned")

        // A short swipe springs back; a full one deletes, on the pinned row too. Undo puts it back on top.
        let start = home.coordinate(withNormalizedOffset: CGVector(dx: 0.9, dy: 0.3))
        start.press(forDuration: 0.05, thenDragTo: start.withOffset(CGVector(dx: -50, dy: 0)), withVelocity: .slow, thenHoldForDuration: 0.3)
        settle()
        XCTAssertTrue(home.exists)
        home.swipeLeft()
        XCTAssertTrue(element("Home deleted").waitForExistence(timeout: 5))
        XCTAssertFalse(home.exists)
        XCTAssertTrue(element("To work, Zaandam → Amsterdam C., Big countdown").exists, "the next one takes over")
        attachScreenshot("edit-mode-swiped")
        exact("Undo").tap()
        XCTAssertTrue(element("Home, Amsterdam C. → Zaandam, Big countdown").waitForExistence(timeout: 5))
    }

    /// Drags an Edit mode row by its handle, which sits just left of the row's tappable middle.
    private func drag(_ row: XCUIElement, by dy: CGFloat) {
        let handle = row.coordinate(withNormalizedOffset: CGVector(dx: 0, dy: 0.5)).withOffset(CGVector(dx: -24, dy: 0))
        handle.press(forDuration: 0.1, thenDragTo: handle.withOffset(CGVector(dx: 0, dy: dy)))
    }

    /// Waits for rows to slide into place.
    private func settle() {
        Thread.sleep(forTimeInterval: 1)
    }

    /// Phase 3: Home shows live times; the main card opens Route; later trains, Reverse and back work.
    func testHomeAndRoute() {
        useSampleFavourites()
        XCTAssertTrue(element("Also saved").waitForExistence(timeout: 20), "needs `npm run dev` in proxy/")
        XCTAssertTrue(element("leaves in").waitForExistence(timeout: 20) || element("leaving now").exists, "a live countdown")
        attachScreenshot("home")

        // The main card sits under the app bar.
        app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.25)).tap()
        XCTAssertTrue(element("Later").waitForExistence(timeout: 5))
        attachScreenshot("route")

        element("Show later trains").tap()
        XCTAssertTrue(element("Show later trains").waitForExistence(timeout: 10), "the button keeps its label")
        attachScreenshot("route-later")

        element("Reverse direction").tap()
        XCTAssertTrue(element("Later").waitForExistence(timeout: 5))
        attachScreenshot("route-reversed")

        swipeBackFromLeftEdge()
        XCTAssertTrue(element("Also saved").waitForExistence(timeout: 5), "back goes Home, not to the other direction")
    }

    func testEdgeSwipeGoesBack() {
        useSampleFavourites()
        openDebugMenu()
        element("Back gestures").tap()
        XCTAssertTrue(element("Depth 1").waitForExistence(timeout: 5))
        element("Push depth 2").tap()
        XCTAssertTrue(element("Depth 2").waitForExistence(timeout: 5))

        swipeBackFromLeftEdge()
        XCTAssertTrue(element("Depth 1").waitForExistence(timeout: 5), "edge swipe should pop to depth 1")
        XCTAssertFalse(element("Depth 2").exists)

        swipeBackFromLeftEdge()
        XCTAssertTrue(element("Reisje · debug").waitForExistence(timeout: 5), "second swipe should reach the debug menu")

        swipeBackFromLeftEdge()
        XCTAssertTrue(element("Also saved").waitForExistence(timeout: 5), "third swipe should reach Home")
    }

    func testLiveTripsThroughProxy() {
        openDebugMenu()
        element("Trips ZD").tap()
        XCTAssertTrue(element("trips from NS").waitForExistence(timeout: 20), "needs `npm run dev` in proxy/")
        attachScreenshot("trips")
    }

    /// Phase 2: repositories on live proxy data, the station list in the App Group cache, local search.
    func testDataLayer() {
        openDebugMenu()
        element("Data layer").tap()
        XCTAssertTrue(element("Station list: 785").waitForExistence(timeout: 20), element("Station list").label)
        XCTAssertTrue(element("fetched ").waitForExistence(timeout: 20), "needs `npm run dev` in proxy/")
        XCTAssertFalse(element("fetched never").exists)
        XCTAssertTrue(element("★").exists, "one favourite is on top")
        attachScreenshot("data-layer")

        // Compose exposes the field by its placeholder, not as a TextField.
        let field = element("Search: try")
        app.swipeUp()
        XCTAssertTrue(field.waitForExistence(timeout: 5))
        field.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
        _ = app.keyboards.firstMatch.waitForExistence(timeout: 3)
        app.typeText("den bosch")
        XCTAssertTrue(element("'s-Hertogenbosch").waitForExistence(timeout: 5))
        attachScreenshot("station-search")
    }

    /// Phase 6: the app fetches every favourite (two pages) and writes the snapshot into the App Group.
    func testWidgetSnapshotIsWrittenToAppGroup() {
        useSampleFavourites()
        openDebugMenu()
        element("Trips ZD").tap()
        XCTAssertTrue(element("trips from NS").waitForExistence(timeout: 20), "needs `npm run dev` in proxy/")
        element("Refresh widgets").tap()
        let status = element("Widget snapshot written")
        attachScreenshot("widget-snapshot")
        XCTAssertTrue(status.waitForExistence(timeout: 30), "needs `npm run dev` in proxy/")
        XCTAssertTrue(status.label.contains("3 routes · 0 failed"), status.label)
    }

    /// Phase 6: Add a widget from Route's ··· menu (sizes, preview, steps), and the widget's link.
    func testAddWidgetAndWidgetLink() {
        useSampleFavourites()
        app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.25)).tap()
        XCTAssertTrue(element("Later").waitForExistence(timeout: 5))
        element("More").tap()
        element("Add as widget").tap()

        XCTAssertTrue(exact("Add a widget").waitForExistence(timeout: 5))
        XCTAssertFalse(element("is saved").exists, "only right after New favourite")
        XCTAssertTrue(element("Preview of the widget. To work. Zaandam to Amsterdam C.").exists)
        XCTAssertTrue(element("Search for Reisje, choose this size").exists)
        attachScreenshot("add-widget-small")
        exact("Medium").tap()
        attachScreenshot("add-widget-medium")
        exact("Lock Screen").tap()
        XCTAssertTrue(element("Touch and hold your Lock Screen").waitForExistence(timeout: 5))
        attachScreenshot("add-widget-lock-screen")
        exact("Done").tap()
        XCTAssertTrue(element("Later").waitForExistence(timeout: 5), "Done goes back to Route")

        // A widget tap opens reisje://…: an unknown route lands on Home rather than failing.
        app.open(URL(string: "reisje://route/doesnotexist")!)
        XCTAssertTrue(element("Also saved").waitForExistence(timeout: 10))
        XCTAssertFalse(element("Later").exists)
    }

    /// After saving a New favourite, Add a widget shows "… is saved."; Done goes on to Home.
    private func passAddWidget(screenshot: String? = nil) {
        XCTAssertTrue(element("is saved.").waitForExistence(timeout: 20), "Add a widget follows Save favourite")
        if let screenshot { attachScreenshot(screenshot) }
        exact("Done").tap()
    }

    /// Phase 1: the gallery in light, dark and the largest text size, plus the Home and Route mock-ups.
    func testComponentGallery() {
        openDebugMenu()
        element("Components").tap()
        XCTAssertTrue(element("2× largest").waitForExistence(timeout: 5))
        element("Light").tap()
        attachScreenshot("gallery-light")

        element("Home (06)").tap()
        XCTAssertTrue(element("Also saved").waitForExistence(timeout: 5))
        attachScreenshot("home-light")
        swipeBackFromLeftEdge()

        element("Route (07a)").tap()
        XCTAssertTrue(element("Show later trains").waitForExistence(timeout: 5))
        attachScreenshot("route-light")
        element("More").tap()
        XCTAssertTrue(element("Add as widget").waitForExistence(timeout: 5))
        attachScreenshot("route-menu")
        element("Delete").tap()
        XCTAssertTrue(element("Keep it").waitForExistence(timeout: 5))
        attachScreenshot("delete-dialog")
        element("Keep it").tap()
        swipeBackFromLeftEdge()

        element("Dark").tap()
        element("Home (06)").tap()
        XCTAssertTrue(element("Also saved").waitForExistence(timeout: 5))
        attachScreenshot("home-dark")
        swipeBackFromLeftEdge()

        element("2× largest").tap()
        element("Light").tap()
        element("Home (06)").tap()
        XCTAssertTrue(element("Also saved").waitForExistence(timeout: 5))
        attachScreenshot("home-largest")
        swipeBackFromLeftEdge()
        element("Route (07a)").tap()
        XCTAssertTrue(element("Later").waitForExistence(timeout: 5))
        attachScreenshot("route-largest")
    }
}
