package com.dontsaybojio.reisje.ui.splash

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.util.lerp

/** Strong ease-in-out: the arrow pulls away and brakes like a train, and the yellow follows it. */
private val PullAway = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)
private val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/**
 * The splash as a function of time (DESIGN.md §10 "Splash"), apart from the drawing so it can be tested.
 *
 * The arrow leans back, leaves over the right edge and comes back in from the left, while the yellow
 * screen shrinks into Home's logo tile. The last frame is exactly that tile, so nothing jumps when
 * the splash is taken away.
 */
internal object SplashTimeline {
    /** The whole trip, into Home's logo tile. */
    const val TRIP_MS = 900

    /** One way: the arrow leaves and the yellow fades (Welcome, which is yellow itself). */
    const val DEPART_MS = 560

    /** No trip: a widget's route, or reduced motion. */
    const val FADE_MS = 200

    private const val LEAN_MS = 160f
    private const val TRAVEL_MS = 640f

    /** The arrow's tail leaves this much later than its head, which stretches it at speed. */
    private const val TAIL_LAG_MS = 45f
    private const val SHRINK_START_MS = 400f
    private const val SHRINK_MS = 500f
    private const val DEPART_FADE_START_MS = 380f

    /** How far the arrow leans back before it leaves, as a part of its own tile. */
    private const val LEAN = 0.08f

    /** How far the yellow has shrunk into the logo tile, 0 to 1. */
    fun shrink(ms: Float): Float = PullAway.transform(((ms - SHRINK_START_MS) / SHRINK_MS).coerceIn(0f, 1f))

    /** Where the arrow's head is on its round trip: 0 in the middle, 0.5 out of sight, 1 back in the middle. */
    fun head(ms: Float): Float = PullAway.transform(((ms - LEAN_MS) / TRAVEL_MS).coerceIn(0f, 1f))

    fun tail(ms: Float): Float = head(ms - TAIL_LAG_MS)

    /** The lean back, as a part of the arrow's tile; gone again once it's on its way. */
    fun lean(ms: Float): Float = -LEAN * EaseOut.transform((ms / LEAN_MS).coerceIn(0f, 1f)) * (1f - head(ms))

    /** Opacity on Welcome: solid until the arrow has left. */
    fun departAlpha(ms: Float): Float =
        1f - EaseOut.transform(((ms - DEPART_FADE_START_MS) / (DEPART_MS - DEPART_FADE_START_MS)).coerceIn(0f, 1f))

    /** The yellow at [ms]: the whole [screen] at first, the [logo] tile at the end. */
    fun field(ms: Float, screen: Size, logo: Rect): Rect = lerp(Rect(Offset.Zero, screen), logo, shrink(ms))

    /** Its corners: square on the full screen, soon as round as the logo tile's (10 on 34). */
    fun cornerRadius(ms: Float, field: Rect): Float =
        field.minDimension * LOGO_CORNER * (shrink(ms) * 4f).coerceAtMost(1f)

    /** The size of the tile the arrow is drawn on: [start] on the full screen, the logo tile's own at the end. */
    fun arrowTile(ms: Float, start: Float, logo: Rect): Float = lerp(start, logo.width, shrink(ms))

    private const val LOGO_CORNER = 10f / 34f
}
