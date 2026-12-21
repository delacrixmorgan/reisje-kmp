package com.dontsaybojio.reisje.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.colour_blue
import com.dontsaybojio.reisje.resources.colour_green
import com.dontsaybojio.reisje.resources.colour_ink
import com.dontsaybojio.reisje.resources.colour_orange
import org.jetbrains.compose.resources.StringResource

/** The brand palette (DESIGN.md §2.1). Screens use [ReisjeColorScheme] or [FavouriteColor], not these directly. */
object ReisjePalette {
    val Orange = Color(0xFFF26522)
    val Yellow = Color(0xFFFFC80B)
    val Green = Color(0xFF00712A)
    val Blue = Color(0xFF005599)
    val Ink = Color(0xFF202221)
    val White = Color(0xFFFFFFFF)
}

/** Theme colours (DESIGN.md §2.2 and §2.3). One instance for light, one for dark. */
@Immutable
data class ReisjeColorScheme(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val separator: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textBody: Color,
    val iconMuted: Color,
    val controlOff: Color,
    val dashedBorder: Color,
    /** Train-type chip outline and text on [surface] or [background]. */
    val chipLine: Color,
    val chipText: Color,
    /** Fill of the Delete button; text on it is [onDestructive]. */
    val destructive: Color,
    val onDestructive: Color,
    /** Destructive text and icons on [surface] (menu item, text-only Delete). */
    val destructiveText: Color,
    val destructiveTint: Color,
    /** Primary actions, logo tile, toggle "on". Text on it is [onAction]. */
    val action: Color,
    val onAction: Color,
    val scrim: Color,
    /** Undo toast and offline banner. Text on it is [onToast]; accents use [action]. */
    val toast: Color,
    val onToast: Color,
    val knob: Color,
)

val LightColors = ReisjeColorScheme(
    isDark = false,
    background = Color(0xFFF5F3EE),
    surface = Color(0xFFFFFFFF),
    separator = Color(0xFFEEECE6),
    textPrimary = Color(0xFF202221),
    textSecondary = Color(0xFF5F6361),
    textBody = Color(0xFF404442),
    iconMuted = Color(0xFFA8ABA9),
    controlOff = Color(0xFFDAD7CF),
    dashedBorder = Color(0xFFB9B5AB),
    chipLine = Color(0xFFC9CBCA),
    chipText = Color(0xFF5F6361),
    destructive = Color(0xFFB42318),
    onDestructive = Color.White,
    destructiveText = Color(0xFFB42318),
    destructiveTint = Color(0xFFFDECEA),
    action = ReisjePalette.Yellow,
    onAction = ReisjePalette.Ink,
    scrim = ReisjePalette.Ink.copy(alpha = 0.55f),
    toast = Color(0xFF202221),
    onToast = Color.White,
    knob = Color.White,
)

/**
 * Dark values from DESIGN.md §2.3. Tokens the design doesn't list for dark were chosen here and
 * checked for contrast in `ContrastTest`: textBody, iconMuted, controlOff, dashedBorder,
 * destructiveText (#FF8F84, 6.2:1 on surface), destructiveTint and toast (lifted so it shows on the dark background).
 */
val DarkColors = ReisjeColorScheme(
    isDark = true,
    background = Color(0xFF18191A),
    surface = Color(0xFF2C2E2D),
    separator = Color(0xFF3A3C3B),
    textPrimary = Color(0xFFF2F1EC),
    textSecondary = Color(0xFFA8ABA9),
    textBody = Color(0xFFC9CBCA),
    iconMuted = Color(0xFF7A7E7C),
    controlOff = Color(0xFF4A4D4B),
    dashedBorder = Color(0xFF5A5D5B),
    chipLine = Color(0xFF5A5D5B),
    chipText = Color(0xFFC9CBCA),
    destructive = Color(0xFFB42318),
    onDestructive = Color.White,
    destructiveText = Color(0xFFFF8F84),
    destructiveTint = Color(0xFF4A2522),
    action = ReisjePalette.Yellow,
    onAction = ReisjePalette.Ink,
    scrim = Color.Black.copy(alpha = 0.6f),
    toast = Color(0xFF3A3C3B),
    onToast = Color(0xFFF2F1EC),
    knob = Color.White,
)

/**
 * A favourite's colour and everything drawn on it (DESIGN.md §2.4). This is the single source of
 * truth for text on a favourite surface: never hard-code "white text" on one.
 */
enum class FavouriteColor(
    val fill: Color,
    /** The colour of the number in dark widgets, and of rings and outlines on dark backgrounds. */
    val darkAccent: Color,
    val label: StringResource,
) {
    Blue(ReisjePalette.Blue, Color(0xFF6FB1EA), Res.string.colour_blue),
    Orange(ReisjePalette.Orange, Color(0xFFFF9B6B), Res.string.colour_orange),
    Green(ReisjePalette.Green, Color(0xFF5CC47F), Res.string.colour_green),
    Ink(ReisjePalette.Ink, Color(0xFFF2F1EC), Res.string.colour_ink),
    ;

    /** Text and icon colour on this fill. Orange takes ink (5.1:1); the others take white. */
    val onColor: Color get() = if (this == Orange) ReisjePalette.Ink else Color.White

    /** Train-type chip outline on this fill. */
    val chipLine: Color get() = if (this == Orange) ReisjePalette.Ink.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.6f)

    /**
     * Name chip ("To work") background and round icon buttons on this fill: white @ 20%.
     * Green takes 12%: at 20% its white text drops to 4.1:1 (`ContrastTest`).
     */
    val tint: Color get() = Color.White.copy(alpha = if (this == Green) 0.12f else 0.2f)

    /** Skeleton bars on this fill. */
    val skeleton: Color get() = Color.White.copy(alpha = 0.25f)

    /**
     * The inner "next trains" panel on the main card: white @ 16% in light, black @ 18% in dark.
     * Two exceptions keep its text at 4.5:1 (`ContrastTest`): green takes white @ 12%, and orange
     * keeps a white panel in dark too, because darkening orange under ink text drops it to 3.5:1.
     */
    fun panel(dark: Boolean): Color = when {
        this == Green && !dark -> Color.White.copy(alpha = 0.12f)
        dark && this != Orange -> Color.Black.copy(alpha = 0.18f)
        else -> Color.White.copy(alpha = 0.16f)
    }

    /**
     * This colour as a ring or line on the theme background (colour-picker ring, route line).
     * Dark theme uses [darkAccent]: the fills drop below 3:1 on the dark background.
     */
    fun outline(dark: Boolean): Color = if (dark) darkAccent else fill

    companion object {
        val Default = Blue
    }
}

/**
 * A widget's colours (DESIGN.md §8), used by the in-app preview and mirrored by the Glance and
 * SwiftUI widgets. Light: the favourite colour fills the widget, with its on-colour text. Dark: the
 * colour field is dropped (surface `#2C2E2D`) and the favourite colour stays on the number only.
 */
@Immutable
data class WidgetColors(
    val background: Color,
    val text: Color,
    /** "then 7, 11", the route in dark. */
    val secondaryText: Color,
    val number: Color,
    val chipLine: Color,
    val chipText: Color,
    /** The medium widget's panel of next trains. */
    val panel: Color,
)

fun FavouriteColor.widgetColors(dark: Boolean): WidgetColors = if (!dark) {
    WidgetColors(
        background = fill,
        text = onColor,
        secondaryText = onColor,
        number = onColor,
        chipLine = chipLine,
        chipText = onColor,
        panel = panel(dark = false),
    )
} else {
    WidgetColors(
        background = DarkColors.surface,
        text = DarkColors.textPrimary,
        secondaryText = DarkColors.textSecondary,
        number = darkAccent,
        chipLine = DarkColors.chipLine,
        chipText = DarkColors.chipText,
        panel = Color.White.copy(alpha = 0.06f),
    )
}
