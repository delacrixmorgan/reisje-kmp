package com.dontsaybojio.reisje.platform

import androidx.compose.ui.text.intl.Locale
import com.dontsaybojio.reisje.data.AppLanguage
import com.dontsaybojio.reisje.di.phoneLanguage
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Compose has no language setting of its own on the web: if an update changes how it asks the browser, this fails. */
class BrowserLanguageTest {

    private val browsers = Locale.current

    @AfterTest
    fun reset() = overrideBrowserLanguage(null)

    @Test
    fun composeFollowsTheLanguagePickedInSettings() {
        for (language in listOf(AppLanguage.Dutch, AppLanguage.English, AppLanguage.Dutch)) {
            overrideBrowserLanguage(language)
            assertEquals(language.tag, Locale.current.language)
            assertEquals(language, phoneLanguage())
        }
    }

    @Test
    fun withoutOneItIsTheBrowsersAgain() {
        overrideBrowserLanguage(AppLanguage.Dutch)
        overrideBrowserLanguage(null)
        assertEquals(browsers, Locale.current)
    }
}
