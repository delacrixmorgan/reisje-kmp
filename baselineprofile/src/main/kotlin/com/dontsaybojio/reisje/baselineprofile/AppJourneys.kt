package com.dontsaybojio.reisje.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

/** The app under test: the build passes its id, so it follows `applicationId`. */
internal val targetAppId: String
    get() = InstrumentationRegistry.getArguments().getString("targetAppId")
        ?: error("targetAppId not passed as instrumentation runner argument")

private const val FROM = "Zaandam"
private const val TO = "Amsterdam Centraal"

/** Long enough for the splash, a slow emulator or the first answer from the proxy. */
private const val TIMEOUT_MS = 20_000L

// The buttons are found by their English text (values/strings.xml), so the device must be in English.
private val getStarted = By.text("Get started")
private val addFirstRoute = By.text("Add your first route")
private val settings = By.desc("Settings")

/** The main card once its trains are in: "Zaandam to Amsterdam Centraal. 08:14, …". */
private val mainCard = By.desc(Pattern.compile(".*$FROM to $TO.*\\d{2}:\\d{2}.*", Pattern.DOTALL))

/**
 * Back to a new install. The other runs keep the favourite, so only this one sees first launch every time.
 * Not UiAutomator's own `clearAppData()`: that clears this test app, not Reisje.
 */
internal fun MacrobenchmarkScope.resetToNewInstall() {
    val result = device.executeShellCommand("pm clear $targetAppId")
    check("Success" in result) { "Couldn't clear the app's data: $result" }
    // Clearing also removed Benchmark's marker that keeps ProfileInstaller off. Without it the app loads its
    // libraries' own profiles, and thousands of rules for code Reisje never runs end up in ours.
    val skipped = device.executeShellCommand(
        "am broadcast -a androidx.profileinstaller.action.SKIP_FILE -e EXTRA_SKIP_FILE_OPERATION WRITE_SKIP_FILE " +
            "$targetAppId/androidx.profileinstaller.ProfileInstallReceiver",
    )
    check("result=10" in skipped) { "ProfileInstaller is still on: $skipped" }
    // The broadcast started the app's process; the launch that follows must be a cold one.
    device.executeShellCommand("am force-stop $targetAppId")
}

/**
 * Leaves the app on Home with one favourite. A fresh install goes through Welcome, Nearest station
 * and New favourite first; the app data can be cleared between iterations, so every run checks.
 */
internal fun MacrobenchmarkScope.openHomeWithFavourite() {
    startActivityAndWait()
    waitForAny(getStarted, settings)
    if (device.hasObject(getStarted)) {
        tap(getStarted)
        tap(By.text("Skip"))
        waitFor(settings)
    }
    if (device.hasObject(addFirstRoute)) addFavourite()
    waitFor(mainCard)
}

private fun MacrobenchmarkScope.addFavourite() {
    tap(addFirstRoute)
    tap(By.text("From"))
    chooseStation(FROM)
    // Choosing From may move on to To by itself.
    if (!device.wait(Until.hasObject(focusedField), 2_000)) tap(By.text("To"))
    chooseStation(TO)
    // The button, not its label: only the button knows it is disabled while NS checks the route.
    tap(By.clickable(true).enabled(true).hasDescendant(By.text("Save favourite")))
    waitFor(By.text("Add a widget"))
    tap(By.desc("Close"))
    waitFor(settings)
}

private val focusedField = By.clazz("android.widget.EditText").focused(true)

private fun MacrobenchmarkScope.chooseStation(name: String) {
    waitFor(focusedField).text = name
    // The result in the list, not the search field that now holds the same text.
    tap(By.text(name).focused(false))
    device.waitForIdle()
}

/** Home › Route, down the later trains and back, then Settings and back. */
internal fun MacrobenchmarkScope.browse() {
    tap(mainCard)
    val later = By.text("Show later trains")
    waitFor(later)
    scrollDownAndUp()
    tap(later)
    device.waitForIdle()
    device.pressBack()

    tap(settings)
    waitFor(By.text("Glossary"))
    scrollDownAndUp()
    device.pressBack()
    waitFor(mainCard)
}

private fun MacrobenchmarkScope.scrollDownAndUp() {
    // Found again before each fling: recomposition can replace the node.
    listOf(Direction.DOWN, Direction.UP).forEach { direction ->
        val list = device.findObjects(By.scrollable(true)).lastOrNull() ?: return
        // Clear of the edges, where a swipe is the system's back or home gesture.
        list.setGestureMargin(device.displayWidth / 5)
        list.fling(direction)
        device.waitForIdle()
    }
}

private fun MacrobenchmarkScope.tap(selector: BySelector) = waitFor(selector).click()

private fun MacrobenchmarkScope.waitFor(selector: BySelector): UiObject2 =
    checkNotNull(device.wait(Until.findObject(selector), TIMEOUT_MS)) { "Not on screen: $selector" }

private fun MacrobenchmarkScope.waitForAny(vararg selectors: BySelector) {
    val found = device.wait({ d -> selectors.any { d.hasObject(it) } }, TIMEOUT_MS)
    check(found == true) { "None on screen: ${selectors.joinToString()}" }
}
