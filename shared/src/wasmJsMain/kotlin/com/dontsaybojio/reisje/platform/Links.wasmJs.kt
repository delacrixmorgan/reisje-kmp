package com.dontsaybojio.reisje.platform

import kotlinx.browser.document
import kotlinx.browser.window

/** Web pages open in a new tab, so the app stays where it is. */
class BrowserLinkOpener : LinkOpener {
    override fun open(url: String, onFailed: () -> Unit) {
        if (url.startsWith("mailto:")) return openEmail(url, onFailed)
        // Null when the browser blocked it.
        if (!openTab(url)) onFailed()
    }

    /**
     * The browser doesn't say whether anything opened a `mailto:`. An email app takes the focus and webmail
     * opens a tab; when neither has happened after a moment, there's probably no email app.
     */
    private fun openEmail(url: String, onFailed: () -> Unit) {
        var left = false
        val onLeave: (org.w3c.dom.events.Event) -> Unit = { left = true }
        window.addEventListener("blur", onLeave)
        window.location.href = url
        window.setTimeout(
            {
                window.removeEventListener("blur", onLeave)
                if (!left && document.hasFocus()) onFailed()
                null
            },
            EMAIL_APP_WAIT_MS,
        )
    }

    private companion object {
        const val EMAIL_APP_WAIT_MS = 1500
    }
}

/** The new page gets no way back into this one (`opener`). */
private fun openTab(url: String): Boolean = js("{ const tab = window.open(url, '_blank'); if (tab) tab.opener = null; return tab != null; }")
