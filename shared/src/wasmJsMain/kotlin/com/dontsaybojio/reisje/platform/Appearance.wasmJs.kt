package com.dontsaybojio.reisje.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.dontsaybojio.reisje.data.AppLanguage
import com.dontsaybojio.reisje.data.AppTheme
import com.dontsaybojio.reisje.data.browserErrorsAsIo
import com.dontsaybojio.reisje.data.runCatchingNonCancellation
import com.dontsaybojio.reisje.di.phoneLanguage
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.allPluralStringResources
import com.dontsaybojio.reisje.resources.allStringResources
import com.dontsaybojio.reisje.ui.theme.DarkColors
import com.dontsaybojio.reisje.ui.theme.LightColors
import kotlinx.browser.document
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.awaitPendingResourceStateLoads
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import org.w3c.dom.HTMLElement

/**
 * Compose asks the browser for its languages (`navigator.languages`), and again after `languagechange`.
 * So a language picked in Settings takes the place of the browser's own list, for this page only.
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
actual fun ProvideAppLanguage(language: AppLanguage?, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val current = remember(density, language) {
        // During composition: the strings below are read from the browser's languages straight after this.
        overrideBrowserLanguage(language)
        // As on iOS: every string reads the density, so a new (but identical) one makes them all look up their language again.
        SameDensity(density)
    }
    // Every language, once the screen itself is in: picking the other one then works at once, and without a connection.
    LaunchedEffect(Unit) {
        awaitPendingResourceStateLoads()
        for (each in AppLanguage.entries) runCatchingNonCancellation { loadTexts(each) }
    }
    // Screen readers pick their voice by it, and the browser decides whether to offer a translation.
    SideEffect { document.documentElement?.setAttribute("lang", (language ?: phoneLanguage()).tag) }
    CompositionLocalProvider(LocalDensity provides current, content = content)
}

/** Not a data class on purpose: each instance counts as a change. */
private class SameDensity(density: Density) : Density by density

/** Null gives the browser's own languages back. */
internal fun overrideBrowserLanguage(language: AppLanguage?) {
    overridden = language
    setNavigatorLanguage(language?.tag)
    languageChanged()
}

private var overridden: AppLanguage? = null

@OptIn(ExperimentalResourceApi::class)
actual suspend fun loadTexts(language: AppLanguage) = browserErrorsAsIo {
    val environment = resourcesIn(language)
    // Compose keeps every text it has read in memory.
    for (text in Res.allStringResources.values) getString(environment, text)
    for (text in Res.allPluralStringResources.values) getPluralString(environment, text, quantity = 1)
}

/** Compose can only describe the browser's language, so it's changed while Compose looks. Nothing is told about it. */
private fun resourcesIn(language: AppLanguage): ResourceEnvironment {
    setNavigatorLanguage(language.tag)
    return getSystemResourceEnvironment().also { setNavigatorLanguage(overridden?.tag) }
}

private fun setNavigatorLanguage(tag: String?) {
    js(
        """{
        if (tag == null) {
            // The browser's own are on the prototype, behind these.
            delete navigator.language;
            delete navigator.languages;
        } else {
            Object.defineProperty(navigator, 'language', { value: tag, configurable: true });
            Object.defineProperty(navigator, 'languages', { value: Object.freeze([tag]), configurable: true });
        }
        }""",
    )
}

private fun languageChanged() {
    js("window.dispatchEvent(new Event('languagechange'))")
}

actual fun startLanguage(stored: AppLanguage?): AppLanguage? = stored

/** The browser's own parts: the bar round the page (`theme-color`; Safari takes the page's background), scroll bars and menus. */
@Composable
actual fun SystemTheme(theme: AppTheme, dark: Boolean) {
    SideEffect {
        val background = (if (dark) DarkColors else LightColors).background.css()
        document.querySelector("meta[name=theme-color]")?.setAttribute("content", background)
        document.body?.style?.backgroundColor = background
        (document.documentElement as? HTMLElement)?.style?.setProperty("color-scheme", if (dark) "dark" else "light")
    }
}

private fun Color.css(): String = "#" + (toArgb() and 0xFFFFFF).toString(16).padStart(6, '0')
