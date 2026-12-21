package com.dontsaybojio.reisje.platform

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DeepLinksTest {

    @AfterTest
    fun clear() = DeepLinks.consume()

    @Test
    fun widgetLinksOpenTheirRoute() {
        assertEquals("reisje://route/k3x9a0b2c4d1", DeepLinks.route("k3x9a0b2c4d1"))
        assertEquals(DeepLink.Route("k3x9a0b2c4d1"), DeepLinks.parse(DeepLinks.route("k3x9a0b2c4d1")))
        assertEquals(DeepLink.Route("work"), DeepLinks.parse("reisje://route/work/"))
        assertEquals(DeepLink.Home, DeepLinks.parse(DeepLinks.HOME))
    }

    @Test
    fun anythingElseIsIgnored() {
        assertNull(DeepLinks.parse(null))
        assertNull(DeepLinks.parse("https://route/work"))
        assertNull(DeepLinks.parse("reisje://route/"))
        assertNull(DeepLinks.parse("reisje://route/a/b"))
        assertNull(DeepLinks.parse("reisje://route/../etc"))
        assertNull(DeepLinks.parse("reisje://settings"))
    }

    @Test
    fun openQueuesTheLinkUntilConsumed() {
        assertFalse(DeepLinks.open("https://example.com"))
        assertNull(DeepLinks.pending.value)
        assertTrue(DeepLinks.open("reisje://route/work"))
        assertEquals(DeepLink.Route("work"), DeepLinks.pending.value)
        DeepLinks.consume()
        assertNull(DeepLinks.pending.value)
    }
}
