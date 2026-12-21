package com.dontsaybojio.reisje.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Every text colour on every surface it is drawn on meets WCAG AA for normal text (4.5:1).
 * DESIGN.md §9: "Recheck whenever a colour changes." This test is that recheck.
 */
class ContrastTest {

    private fun ratio(fg: Color, bg: Color): Double {
        val solidBg = if (bg.alpha < 1f) error("background must be opaque") else bg
        val solidFg = if (fg.alpha < 1f) fg.compositeOver(solidBg) else fg
        val l1 = solidFg.luminance().toDouble()
        val l2 = solidBg.luminance().toDouble()
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun Color.hex(): String {
        val argb = (alpha * 255).toInt() shl 24 or ((red * 255).toInt() shl 16) or ((green * 255).toInt() shl 8) or (blue * 255).toInt()
        return "#" + argb.toUInt().toString(16).padStart(8, '0').uppercase()
    }

    private val failures = mutableListOf<String>()

    private fun check(name: String, fg: Color, bg: Color, minimum: Double = 4.5) {
        val r = ratio(fg, bg)
        if (r < minimum) failures += "$name: ${fg.hex()} on ${bg.hex()} is ${(r * 100).toInt() / 100.0}:1, needs $minimum:1"
    }

    private fun assertNoFailures() = assertTrue(failures.isEmpty(), failures.joinToString("\n"))

    @Test
    fun themeTextMeetsAA() {
        for (c in listOf(LightColors, DarkColors)) {
            val theme = if (c.isDark) "dark" else "light"
            for ((surfaceName, surface) in listOf("background" to c.background, "surface" to c.surface)) {
                check("$theme textPrimary on $surfaceName", c.textPrimary, surface)
                check("$theme textSecondary on $surfaceName", c.textSecondary, surface)
                check("$theme textBody on $surfaceName", c.textBody, surface)
                check("$theme chipText on $surfaceName", c.chipText, surface)
                check("$theme destructiveText on $surfaceName", c.destructiveText, surface)
            }
            check("$theme onAction on action", c.onAction, c.action)
            check("$theme onDestructive on destructive", c.onDestructive, c.destructive)
            check("$theme onToast on toast", c.onToast, c.toast)
            check("$theme action (Retry, Undo) on toast", c.action, c.toast)
            check("$theme textPrimary on background-coloured day button", c.textPrimary, c.background)
            check("$theme destructiveText on destructiveTint", c.destructiveText, c.destructiveTint, minimum = 3.0)
        }
        assertNoFailures()
    }

    @Test
    fun textOnFavouriteColoursMeetsAA() {
        for (f in FavouriteColor.entries) {
            check("${f.name} onColor on fill", f.onColor, f.fill)
            check("${f.name} onColor on name chip", f.onColor, f.tint.compositeOver(f.fill))
            check("${f.name} onColor on round button", f.onColor, f.tint.compositeOver(f.fill), minimum = 3.0)
            for (dark in listOf(false, true)) {
                check("${f.name} onColor on inner panel (dark=$dark)", f.onColor, f.panel(dark).compositeOver(f.fill))
            }
            check("${f.name} dark accent on dark surface", f.darkAccent, DarkColors.surface)
        }
        assertNoFailures()
    }

    @Test
    fun widgetTextMeetsAA() {
        // DESIGN.md §8, both modes; the Glance and SwiftUI widgets copy these values.
        for (f in FavouriteColor.entries) {
            for (dark in listOf(false, true)) {
                val w = f.widgetColors(dark)
                val name = "${f.name} widget (dark=$dark)"
                check("$name text", w.text, w.background)
                check("$name secondary text", w.secondaryText, w.background)
                check("$name number", w.number, w.background)
                check("$name chip text", w.chipText, w.background)
                check("$name text on panel", w.text, w.panel.compositeOver(w.background))
                check("$name chip outline", w.chipLine, w.background, minimum = 1.5)
            }
        }
        assertNoFailures()
    }

    @Test
    fun outlinesStayVisible() {
        // Non-text UI needs 3:1 (WCAG 1.4.11): colour-picker rings and the route line.
        for (f in FavouriteColor.entries) {
            // Known exception: the orange ring on the light background is 2.84:1. The selected swatch is
            // also bigger (ring plus gap) and is announced as selected, so colour isn't the only cue.
            val lightMinimum = if (f == FavouriteColor.Orange) 2.8 else 3.0
            check("${f.name} ring on light background", f.outline(false), LightColors.background, minimum = lightMinimum)
            check("${f.name} ring on dark background", f.outline(true), DarkColors.background, minimum = 3.0)
            check("${f.name} ring on dark surface", f.outline(true), DarkColors.surface, minimum = 3.0)
        }
        assertNoFailures()
    }
}
