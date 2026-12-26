package com.dontsaybojio.reisje.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dontsaybojio.reisje.ui.components.ReisjeIndication

private val LocalReisjeColors = staticCompositionLocalOf { LightColors }
private val LocalReisjeTypography = staticCompositionLocalOf<ReisjeTypography> { error("Wrap the UI in ReisjeTheme") }
private val LocalReduceMotion = staticCompositionLocalOf { false }

/** Colour for text and icons that don't set one. Coloured surfaces provide their favourite's on-colour. */
val LocalContentColor = compositionLocalOf { LightColors.textPrimary }

/**
 * Colours, type and motion. [darkTheme] comes from Settings (see [AppAppearance]), which follows the
 * phone unless Light or Dark was picked; the text size and reduced motion always follow the phone.
 */
@Composable
fun ReisjeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reduceMotion: Boolean = rememberReduceMotion(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    CompositionLocalProvider(
        LocalReisjeColors provides colors,
        LocalReisjeTypography provides reisjeTypography(),
        LocalReduceMotion provides reduceMotion,
        LocalContentColor provides colors.textPrimary,
        LocalIndication provides ReisjeIndication,
        LocalTextSelectionColors provides TextSelectionColors(
            handleColor = colors.textPrimary,
            backgroundColor = colors.action.copy(alpha = 0.4f),
        ),
        content = content,
    )
}

object ReisjeTheme {
    val colors: ReisjeColorScheme
        @Composable @ReadOnlyComposable get() = LocalReisjeColors.current

    val type: ReisjeTypography
        @Composable @ReadOnlyComposable get() = LocalReisjeTypography.current

    /** True when the system asks for reduced motion: countdown changes and slide-ups don't animate. */
    val reduceMotion: Boolean
        @Composable @ReadOnlyComposable get() = LocalReduceMotion.current

    /**
     * True at large accessibility text sizes. Cards then stack (countdown below time and ride) and
     * rows become two lines (DESIGN.md §7 "Extra large text", `14-extra-large-text.png`).
     */
    val isLargeText: Boolean
        @Composable @ReadOnlyComposable get() = LocalDensity.current.fontScale >= LARGE_TEXT_FONT_SCALE
}

/** The font scale from which layouts switch to their large-text form. */
const val LARGE_TEXT_FONT_SCALE = 1.3f

/** The countdown follows the system text size until this many times its default size, then stops. */
const val COUNTDOWN_MAX_SCALE = 1.25f

/**
 * A font size that follows the system scale until it is [maxScale]× its default size, then stops.
 *
 * Computed in dp, not through `fontScale`: Android 14+ scales large text nonlinearly (a 96sp number
 * barely grows at fontScale 2.0), so `base * maxScale / fontScale` would shrink it instead
 * (phase 0 large-text spike).
 */
@Composable
@ReadOnlyComposable
fun cappedSp(base: TextUnit, maxScale: Float = COUNTDOWN_MAX_SCALE): TextUnit = with(LocalDensity.current) {
    val scaled = base.toDp()
    val cap = (base.value * maxScale).dp
    if (scaled <= cap) base else cap.toSp()
}

/** [style] with its font size and line height capped by [cappedSp]. */
@Composable
@ReadOnlyComposable
fun TextStyle.capped(maxScale: Float = COUNTDOWN_MAX_SCALE): TextStyle {
    val size = cappedSp(fontSize, maxScale)
    if (size == fontSize) return this
    val ratio = size.value / fontSize.value
    return copy(fontSize = size, lineHeight = if (lineHeight.isSp) (lineHeight.value * ratio).sp else lineHeight)
}
