package com.dontsaybojio.reisje.ui.theme

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WindowLayoutTest {
    private fun layout(width: Int, height: Int, fontScale: Float = 1f) = windowLayoutFor(width.dp, height.dp, fontScale)

    @Test
    fun phoneInPortraitIsOneColumn() {
        assertEquals(WindowLayout(twoPane = false, short = false, smallCountdown = false), layout(402, 874))
        // A folded foldable's outer screen.
        assertEquals(WindowLayout(twoPane = false, short = false, smallCountdown = false), layout(411, 923))
    }

    @Test
    fun phoneInLandscapeIsTwoShortPanes() {
        val expected = WindowLayout(twoPane = true, short = true, smallCountdown = true)
        assertEquals(expected, layout(874, 402))
        assertEquals(expected, layout(640, 360))
    }

    @Test
    fun unfoldedIsTwoTallPanesBothWaysUp() {
        val expected = WindowLayout(twoPane = true, short = false, smallCountdown = false)
        assertEquals(expected, layout(852, 883))
        assertEquals(expected, layout(883, 852))
    }

    @Test
    fun narrowUnfoldedScreenUsesTheSmallerCountdown() {
        assertEquals(WindowLayout(twoPane = true, short = false, smallCountdown = true), layout(674, 841))
    }

    @Test
    fun splitScreenFollowsTheWindowNotTheDevice() {
        assertFalse(layout(426, 883).twoPane)
        assertFalse(layout(639, 883).twoPane)
        // One column keeps the full countdown, however low the window is.
        assertEquals(WindowLayout(twoPane = false, short = true, smallCountdown = false), layout(402, 430))
    }

    @Test
    fun largeTextNeedsWiderPanes() {
        assertFalse(layout(780, 360, fontScale = 1.3f).twoPane)
        assertTrue(layout(852, 883, fontScale = 2f).twoPane)
    }

    @Test
    fun veryWideWindowKeepsTheHalvesInTheMiddle() {
        // The halves share one side padding, so together they need two maximum widths minus that.
        val widest = PageMaxWidth * 2 - Spacing.screen
        assertEquals(0.dp, windowLayoutFor(1024.dp, 800.dp, 1f).paneMargin)
        assertEquals(0.dp, windowLayoutFor(widest, 800.dp, 1f).paneMargin)
        for (width in listOf(1440, 1920)) {
            val margin = layout(width, 900).paneMargin
            assertEquals(width.dp, widest + margin * 2)
        }
        // One column is centred by its own maximum.
        assertEquals(0.dp, layout(600, 900).paneMargin)
    }
}
