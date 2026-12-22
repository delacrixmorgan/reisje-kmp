package com.dontsaybojio.reisje.platform

/** Where the app runs. For what differs in the UI: the texts, the store to rate it in, widgets. */
enum class Platform {
    Android,
    Ios,
    Web;

    /** Browsers have no home-screen widgets, so there the app doesn't mention them either. */
    val hasWidgets: Boolean get() = this != Web

    /**
     * Whether everything done with a gesture has a button too. In a browser there may be no touch screen, and
     * Compose doesn't pass a row's extra actions (Move up, Delete) on to screen readers there.
     */
    val hasButtonsForGestures: Boolean get() = this == Web
}

expect val currentPlatform: Platform
