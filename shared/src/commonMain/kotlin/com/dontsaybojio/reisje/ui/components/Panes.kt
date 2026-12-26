package com.dontsaybojio.reisje.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.dontsaybojio.reisje.ui.theme.PageMaxWidth
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Spacing
import com.dontsaybojio.reisje.ui.theme.windowLayout

/**
 * Two halves that meet at the exact centre of the window, where a foldable's hinge is: nothing sits
 * on it, even when a status bar or camera cut-out takes up one side. In a low window (a phone in
 * landscape) there is no hinge, so they share the free width equally instead. Each half keeps clear of its own
 * outer edge; the panes handle the top and bottom ([paneInsets]) themselves, so they can scroll behind
 * the system bars.
 *
 * Pane content brings the usual side padding ([Spacing.screen]). The halves overlap by that much, so
 * the gap between them is one padding wide, not two.
 *
 * In a window wider than both need, the halves stay next to each other in the middle. The free space at the
 * outer sides still belongs to them, so the mouse wheel works there too: content keeps clear of it with
 * [panePadding] or [paneMargin], inside its scroll.
 */
@Composable
fun TwoPane(
    modifier: Modifier = Modifier,
    start: @Composable BoxScope.() -> Unit,
    end: @Composable BoxScope.() -> Unit,
) {
    val safe = WindowInsets.safeDrawing
    val horizontal = safe.only(WindowInsetsSides.Horizontal)
    val window = ReisjeTheme.windowLayout
    val short = window.short
    Layout(
        modifier = modifier,
        content = {
            Box(
                Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)).consumeWindowInsets(horizontal),
            ) { CompositionLocalProvider(LocalPaneMargin provides PaddingValues(start = window.paneMargin)) { start() } }
            Box(
                Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End)).consumeWindowInsets(horizontal),
            ) { CompositionLocalProvider(LocalPaneMargin provides PaddingValues(end = window.paneMargin)) { end() } }
        },
    ) { (startM, endM), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val left = safe.getLeft(this, layoutDirection)
        val right = safe.getRight(this, layoutDirection)
        val shift = if (short) (if (layoutDirection == LayoutDirection.Ltr) left - right else right - left) / 2 else 0
        val centre = width / 2 + shift
        val overlap = (Spacing.screen / 2).roundToPx()
        val startP = startM.measure(Constraints.fixed(centre + overlap, height))
        val endP = endM.measure(Constraints.fixed(width - centre + overlap, height))
        layout(width, height) {
            startP.placeRelative(0, 0)
            endP.placeRelative(width - endP.width, 0)
        }
    }
}

/**
 * Top and bottom safe areas for a pane or page, at least [Spacing.s12] at the top: an iPhone in
 * landscape has no status bar, and content shouldn't touch the edge.
 */
val paneInsets: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical).union(WindowInsets(top = Spacing.s12))

private val LocalPaneMargin = compositionLocalOf { PaddingValues() }

/** Keeps a pane's content clear of the free space beside it in a very wide window. None on other screens. */
@Composable
fun Modifier.paneMargin(): Modifier = padding(LocalPaneMargin.current)

/** [paneInsets] and [paneMargin]: goes on a pane's content, after its scroll. */
@Composable
fun Modifier.panePadding(): Modifier = windowInsetsPadding(paneInsets).paneMargin()

/** A single column in a wide window: centred, at most [max] wide. Full width on a phone. */
fun Modifier.pageWidth(max: Dp = PageMaxWidth): Modifier =
    fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = max).fillMaxWidth()

/**
 * For the scrolling content of a screen with something floating over its last [bottom]: whatever the keyboard
 * moves to stays clear of that.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeepFocusAbove(bottom: Dp, content: @Composable () -> Unit) {
    val usual = LocalBringIntoViewSpec.current
    val covered = with(LocalDensity.current) { bottom.toPx() }
    val spec = remember(usual, covered) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float) =
                usual.calculateScrollDistance(offset, size, (containerSize - covered).coerceAtLeast(0f))
        }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides spec, content = content)
}
