package com.dontsaybojio.reisje.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

/**
 * How screens arrange themselves in the current window (DESIGN.md §5 "Wide windows"). It depends only on
 * the window's size, never on the device or its orientation, so rotating, unfolding and split screen
 * all follow the same rules.
 */
@Immutable
data class WindowLayout(
    /** Two halves side by side: an unfolded foldable, or a phone in landscape. */
    val twoPane: Boolean,
    /** Too low for a pinned button and tall pictures: a phone in landscape. */
    val short: Boolean,
    /** Home's card uses the Route header's countdown size, because its pane is low or narrow. */
    val smallCountdown: Boolean,
    /** Free space at the outer side of each half, in a window wider than both need. */
    val paneMargin: Dp = 0.dp,
)

private val TwoPaneMinWidth = 640.dp

/** Large text needs wider panes before two of them are readable. */
private val TwoPaneMinWidthLargeText = 840.dp
private val ShortMaxHeight = 480.dp

/** Below this, "11 min ride [IC]" doesn't fit beside a two-digit 104 sp countdown in half the window. */
private val FullCountdownMinWidth = 760.dp

/** The widest a single column of cards, rows or fields gets, and each half of a wide window. */
val PageMaxWidth = 600.dp

fun windowLayoutFor(width: Dp, height: Dp, fontScale: Float): WindowLayout {
    val twoPane = width >= if (fontScale >= LARGE_TEXT_FONT_SCALE) TwoPaneMinWidthLargeText else TwoPaneMinWidth
    val short = height < ShortMaxHeight
    return WindowLayout(
        twoPane = twoPane,
        short = short,
        smallCountdown = twoPane && (short || width < FullCountdownMinWidth),
        // The halves overlap by one side padding (`TwoPane`).
        paneMargin = if (twoPane) ((width + Spacing.screen) / 2 - PageMaxWidth).coerceAtLeast(0.dp) else 0.dp,
    )
}

/** The [WindowLayout] for the window as it is now; recomposes when the window is resized. */
val ReisjeTheme.windowLayout: WindowLayout
    @Composable @ReadOnlyComposable get() {
        val size = LocalWindowInfo.current.containerSize
        val density = LocalDensity.current
        return with(density) { windowLayoutFor(size.width.toDp(), size.height.toDp(), density.fontScale) }
    }
