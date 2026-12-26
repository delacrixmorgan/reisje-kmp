package com.dontsaybojio.reisje.platform

import kotlinx.browser.document
import org.w3c.dom.HTMLElement
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class TextSizeTest {
    private val ruler = textRuler()
    private val page = document.documentElement as HTMLElement

    @AfterTest
    fun reset() {
        ruler.remove()
        page.style.removeProperty("font-size")
    }

    @Test
    fun followsTheBrowsersTextSize() {
        assertEquals(1f, textScale(ruler))
        // What the browser's own setting changes.
        page.style.fontSize = "24px"
        assertEquals(1.5f, textScale(ruler))
    }

    @Test
    fun staysWithinWhatTheLayoutsCanShow() {
        assertEquals(3f, textScaleFor(100f))
        assertEquals(0.85f, textScaleFor(5f))
        // Not measured.
        assertEquals(1f, textScaleFor(0f))
    }
}
