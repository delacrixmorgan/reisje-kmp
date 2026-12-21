package com.dontsaybojio.reisje.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** Spacing scale (DESIGN.md §4): 4 · 6 · 8 · 10 · 12 · 14 · 16 · 18 · 20 · 24 · 28. */
object Spacing {
    val s4 = 4.dp
    val s6 = 6.dp
    val s8 = 8.dp
    val s10 = 10.dp
    val s12 = 12.dp
    val s14 = 14.dp
    val s16 = 16.dp
    val s18 = 18.dp
    val s20 = 20.dp
    val s24 = 24.dp
    val s28 = 28.dp

    /** Side padding of every screen. */
    val screen = s16

    /** Gap between sections on Home. */
    val section = s16
}

/** Corner shapes (DESIGN.md §4). Pill buttons and the name chip use `CircleShape`. */
object Shapes {
    val mainCard = RoundedCornerShape(28.dp)
    val routeHeader = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
    val card = RoundedCornerShape(20.dp)
    val innerPanel = RoundedCornerShape(16.dp)
    val favouriteTile = RoundedCornerShape(13.dp)
    val widget = RoundedCornerShape(24.dp)
    val bottomDialog = RoundedCornerShape(32.dp)
    val menu = RoundedCornerShape(20.dp)
    val banner = RoundedCornerShape(18.dp)
    val dayButton = RoundedCornerShape(12.dp)
    val logoTile = RoundedCornerShape(10.dp)
    val chip = RoundedCornerShape(5.dp)
}

/**
 * Minimum sizes (DESIGN.md §5 and §9). Rows use minimum heights, never fixed ones, so they
 * grow with the text size.
 */
object MinSize {
    val touch = 44.dp
    val innerPanelRow = 40.dp
    val routeRow = 52.dp
    val savedRouteRow = 76.dp
    val formRow = 52.dp
    val pillButton = 52.dp
    val destructiveButton = 54.dp
}

/** Shadows (DESIGN.md §4). Everything else is flat: no shadows on cards. */
object Elevation {
    /** Floating "New favourite" button: `0 6 16` ink @ 16%. */
    val floating = Shadow(radius = 16.dp, color = ReisjePalette.Ink, offset = DpOffset(0.dp, 6.dp), alpha = 0.16f)

    /** Menu: `0 16 40` ink @ 28%. */
    val menu = Shadow(radius = 40.dp, color = ReisjePalette.Ink, offset = DpOffset(0.dp, 16.dp), alpha = 0.28f)

    /** Dragged row in Edit mode: `0 8 20` ink @ 12%. */
    val dragged = Shadow(radius = 20.dp, color = ReisjePalette.Ink, offset = DpOffset(0.dp, 8.dp), alpha = 0.12f)

    /** Toggle knob: a soft shadow. */
    val knob = Shadow(radius = 3.dp, color = ReisjePalette.Ink, offset = DpOffset(0.dp, 1.dp), alpha = 0.25f)
}
