package com.dontsaybojio.reisje.platform

import kotlinx.browser.window

actual fun dataSafety(): DataSafety = dataSafetyOf(installed = isInstalled(), vendor = window.navigator.vendor)

/**
 * [vendor] names WebKit, the engine that clears a site's data after a week. That's every browser on an
 * iPhone, not only Safari. What was added to the home screen or Dock is left alone.
 */
internal fun dataSafetyOf(installed: Boolean, vendor: String): DataSafety = when {
    installed -> DataSafety.Safe
    vendor.startsWith("Apple") -> DataSafety.Expires
    else -> DataSafety.InBrowser
}

private fun isInstalled(): Boolean = js("window.matchMedia('(display-mode: standalone)').matches || navigator.standalone === true")

internal actual fun askToKeepData() {
    // Missing without HTTPS. A no changes nothing for the app, so the answer isn't used.
    js("{ if (navigator.storage && navigator.storage.persist) navigator.storage.persist().catch(() => {}); }")
}
