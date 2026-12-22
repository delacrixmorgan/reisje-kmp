package com.dontsaybojio.reisje.web

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.dontsaybojio.reisje.App
import com.dontsaybojio.reisje.platform.AppVersion
import com.dontsaybojio.reisje.platform.BrowserLinkOpener
import com.dontsaybojio.reisje.platform.BrowserLocation
import com.dontsaybojio.reisje.platform.NoWidgets
import com.dontsaybojio.reisje.platform.PlatformHooks
import kotlinx.browser.document
import org.w3c.dom.events.Event

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val hooks = PlatformHooks(
        // The deployed proxy, like Android. It only answers browsers on our own domain and localhost (proxy/src/cors.ts).
        proxyBaseUrl = "https://reisje-api.dontsaybojio.com",
        widgetBridge = NoWidgets,
        dataDirectory = "reisje",
        debugScreens = null,
        location = BrowserLocation,
        links = BrowserLinkOpener(),
        version = AppVersion(name = "2026.1", build = "1"),
    )
    ComposeViewport(
        viewportContainer = document.getElementById("app")!!,
        // For a character Figtree lacks (an emoji in a route's name), Compose would fetch a font from
        // Google, which then sees the visitor's IP address. Now it shows as an empty box instead.
        configure = { fontFallbackUrl = null },
    ) {
        App(hooks)
        LaunchedEffect(Unit) {
            // The first frame, which is the same picture as index.html's, is on the canvas once the second one starts.
            repeat(2) { withFrameNanos { } }
            document.dispatchEvent(Event("reisje-launched"))
        }
    }
    keysReachTheApp()
}

/**
 * The app's keys work from the first press. Until something in it is clicked, the browser has the focus on the
 * page itself: the first Tab would only bring it to Compose's canvas, and an arrow key would do nothing.
 * Moving it there on opening is worse: screen readers would then start in the canvas, which says nothing.
 */
private fun keysReachTheApp() {
    js(
        """{
        window.addEventListener('keydown', (event) => {
            if (!event.isTrusted || event.ctrlKey || event.metaKey || event.altKey) return;
            if (document.activeElement !== document.body) return;
            const host = [...document.querySelectorAll('compose-component *')].find((element) => element.shadowRoot);
            const canvas = host?.shadowRoot.querySelector('canvas');
            if (!canvas) return;
            canvas.focus();
            // The browser sends this press to where the focus was. The release goes to the canvas by itself.
            if (!canvas.dispatchEvent(new KeyboardEvent('keydown', event))) event.preventDefault();
        }, true);
        }""",
    )
}
