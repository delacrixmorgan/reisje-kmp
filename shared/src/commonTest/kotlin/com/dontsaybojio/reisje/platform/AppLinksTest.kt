package com.dontsaybojio.reisje.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppLinksTest {

    @Test
    fun feedbackIsAnEmailWithItsSubject() {
        assertEquals("mailto:reisje@dontsaybojio.com?subject=Reisje%20-%20App%20Feedback", AppLinks.feedback)
    }

    @Test
    fun ratingOpensEachPlatformsOwnStore() {
        assertTrue(AppLinks.rate(Platform.Android).first().startsWith("market://"))
        assertEquals(listOf("https://apps.apple.com/app/id123?action=write-review"), AppLinks.rate(Platform.Ios, appStoreId = "123"))
        assertEquals(emptyList(), AppLinks.rate(Platform.Ios, appStoreId = null))
        assertEquals(emptyList(), AppLinks.rate(Platform.Web, appStoreId = "123"))
    }

    @Test
    fun theNextAddressIsTriedWhenOneFails() {
        val tried = mutableListOf<String>()
        var failed = false
        val opener = LinkOpener { url, onFailed ->
            tried += url
            if (url != "b") onFailed()
        }
        opener.openFirst(listOf("a", "b", "c")) { failed = true }
        assertEquals(listOf("a", "b"), tried)
        assertEquals(false, failed)
        opener.openFirst(listOf("a")) { failed = true }
        assertEquals(true, failed)
    }
}
