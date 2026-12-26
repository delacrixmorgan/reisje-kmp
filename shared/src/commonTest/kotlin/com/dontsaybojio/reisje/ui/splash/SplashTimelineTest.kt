package com.dontsaybojio.reisje.ui.splash

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SplashTimelineTest {
    private val screen = Size(402f, 874f)
    private val logo = Rect(Offset(20f, 67f), Size(34f, 34f))
    private val end = SplashTimeline.TRIP_MS.toFloat()

    /** The phone's launch screen is a still arrow on yellow: any difference shows as a jump. */
    @Test
    fun startsAsTheLaunchScreen() {
        assertEquals(Rect(Offset.Zero, screen), SplashTimeline.field(0f, screen, logo))
        assertEquals(0f, SplashTimeline.cornerRadius(0f, Rect(Offset.Zero, screen)))
        assertEquals(192f, SplashTimeline.arrowTile(0f, 192f, logo))
        assertEquals(0f, SplashTimeline.head(0f))
        assertEquals(0f, SplashTimeline.tail(0f))
        assertEquals(0f, SplashTimeline.lean(0f), 0.0001f)
    }

    /** The overlay is removed after the last frame, with Home's own logo tile underneath. */
    @Test
    fun endsAsTheLogoTile() {
        val field = SplashTimeline.field(end, screen, logo)
        assertEquals(logo, field)
        assertEquals(10f, SplashTimeline.cornerRadius(end, field), 0.001f)
        assertEquals(34f, SplashTimeline.arrowTile(end, 192f, logo))
        assertEquals(1f, SplashTimeline.head(end))
        assertEquals(1f, SplashTimeline.tail(end))
        assertEquals(0f, SplashTimeline.lean(end), 0.0001f)
    }

    @Test
    fun theHeadIsNeverBehindTheTail() {
        for (ms in 0..SplashTimeline.TRIP_MS) {
            assertTrue(SplashTimeline.head(ms.toFloat()) >= SplashTimeline.tail(ms.toFloat()), "at $ms ms")
        }
    }

    /** On Welcome the arrow has to be off the screen before the yellow around it has faded. */
    @Test
    fun departsBeforeItFades() {
        assertEquals(1f, SplashTimeline.departAlpha(380f))
        assertEquals(0f, SplashTimeline.departAlpha(SplashTimeline.DEPART_MS.toFloat()), 0.001f)
    }
}
