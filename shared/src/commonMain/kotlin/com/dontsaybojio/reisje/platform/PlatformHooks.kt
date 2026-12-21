package com.dontsaybojio.reisje.platform

/** What each host app (androidApp / iosApp) hands to the shared UI. */
data class PlatformHooks(
    val proxyBaseUrl: String,
    val platformName: String,
    val widgetBridge: WidgetBridge,
    /**
     * Where the data caches live (stations, departures, favourites, the widget snapshot).
     * Android: app storage. iOS: the App Group container, so the widget extension reads the same files.
     */
    val dataDirectory: String,
    /** Debug builds show developer screens such as the component gallery. */
    val isDebugBuild: Boolean,
    /** The phone's location, for New favourite's "Nearest" (phase 5). */
    val location: LocationProvider = NoLocation,
    /**
     * Debug builds only, for UI tests: [LaunchFlags.FIRST_LAUNCH] starts as a fresh install (no
     * favourites, Welcome first); [LaunchFlags.SKIP_FIRST_LAUNCH] goes straight to Home.
     */
    val launchFlags: Set<String> = emptySet(),
) {
    val isIos: Boolean get() = platformName == "iOS"
}

object LaunchFlags {
    const val FIRST_LAUNCH = "-reisjeFirstLaunch"
    const val SKIP_FIRST_LAUNCH = "-reisjeSkipFirstLaunch"
}

/** The widget sizes the app offers (DESIGN.md §8). Lock Screen is iOS only. */
enum class WidgetSize { Small, Medium, LockScreen }

/**
 * The host's widget side. The shared code writes `widget-snapshot.json` itself (`WidgetSync`);
 * the host redraws its widgets and, on Android, pins new ones. Kotlin on Android, Swift on iOS.
 */
interface WidgetBridge {
    /** The snapshot changed: redraw every widget (iOS: reload the timelines; Android: re-render). */
    fun reloadWidgets()

    /** True when the app can put a widget on the home screen itself (Android launchers that support pinning). */
    val canPinWidgets: Boolean

    /**
     * Asks the launcher to pin a [size] widget showing [favouriteId]; the phone shows its own dialog.
     * True only means the dialog was asked for: [WidgetPins] reports the widget once it's placed.
     * False where that isn't possible (iOS, or a launcher without pinning).
     */
    fun requestPinWidget(favouriteId: String, size: WidgetSize): Boolean
}

/** For tests, previews and hosts without widgets. */
object NoWidgets : WidgetBridge {
    override fun reloadWidgets() {}
    override val canPinWidgets: Boolean = false
    override fun requestPinWidget(favouriteId: String, size: WidgetSize): Boolean = false
}
