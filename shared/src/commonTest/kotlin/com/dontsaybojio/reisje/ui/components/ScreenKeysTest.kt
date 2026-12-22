package com.dontsaybojio.reisje.ui.components

import androidx.compose.ui.input.key.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ScreenKeysTest {
    private fun distance(key: Key, shift: Boolean = false) =
        scrollDistance(key, shift, arrow = 80f, viewport = 1000f, position = 300f, max = 1500f)

    @Test
    fun arrowsScrollALittleAndPagesAlmostAScreen() {
        assertEquals(80f, distance(Key.DirectionDown))
        assertEquals(-80f, distance(Key.DirectionUp))
        assertEquals(900f, distance(Key.PageDown))
        assertEquals(-900f, distance(Key.PageUp))
        assertEquals(900f, distance(Key.Spacebar))
        assertEquals(-900f, distance(Key.Spacebar, shift = true))
    }

    @Test
    fun homeAndEndGoToTheEdges() {
        assertEquals(-300f, distance(Key.MoveHome))
        assertEquals(1200f, distance(Key.MoveEnd))
    }

    @Test
    fun otherKeysAreLeftAlone() {
        for (key in listOf(Key.Tab, Key.Enter, Key.Escape, Key.A, Key.DirectionLeft)) assertNull(distance(key))
    }
}
