package com.dontsaybojio.reisje.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.dontsaybojio.reisje.data.RemovedFavourite
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.action_delete
import com.dontsaybojio.reisje.resources.action_keep_it
import com.dontsaybojio.reisje.resources.action_retry
import com.dontsaybojio.reisje.resources.action_undo
import com.dontsaybojio.reisje.resources.dialog_delete_body
import com.dontsaybojio.reisje.resources.dialog_delete_title
import com.dontsaybojio.reisje.resources.offline_banner
import com.dontsaybojio.reisje.resources.server_banner
import com.dontsaybojio.reisje.resources.undo_deleted
import com.dontsaybojio.reisje.ui.theme.Elevation
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.LocalContentColor
import com.dontsaybojio.reisje.ui.theme.MinSize
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.math.max
import kotlin.math.min

@Immutable
sealed interface MenuEntry {
    data class Item(
        val icon: ReisjeIcon,
        val label: String,
        val destructive: Boolean = false,
        val onClick: () -> Unit,
    ) : MenuEntry

    data object Divider : MenuEntry
}

private val MenuWidth = 230.dp
private val MenuShadowRoom = 56.dp

/**
 * The ··· menu (DESIGN.md §6): 230 wide, anchored under its button and right-aligned to it, kept
 * 16 dp inside the window. Place it in the same `Box` as the button. Back, a tap outside or picking
 * an item closes it.
 *
 * With [touchPoint] (a touch-and-hold, in the parent's coordinates) it opens at that point instead,
 * centred under the finger, or above it when there's no room below.
 */
@Composable
fun MoreMenu(expanded: Boolean, onDismiss: () -> Unit, entries: List<MenuEntry>, touchPoint: IntOffset? = null) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = expanded
    if (!state.currentState && !state.targetState) return

    val density = LocalDensity.current
    val position = remember(density, touchPoint) {
        with(density) {
            if (touchPoint != null) {
                TouchMenuPositionProvider(touchPoint, Spacing.s12.roundToPx(), Spacing.screen.roundToPx(), MenuShadowRoom.roundToPx())
            } else {
                MenuPositionProvider(Spacing.s8.roundToPx(), Spacing.screen.roundToPx(), MenuShadowRoom.roundToPx())
            }
        }
    }
    val reduceMotion = ReisjeTheme.reduceMotion
    Popup(popupPositionProvider = position, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true, clippingEnabled = false)) {
        // The padding leaves room for the shadow; a tap there counts as a tap outside.
        Box(Modifier.clickable(interactionSource = null, indication = null, onClick = onDismiss).padding(MenuShadowRoom)) {
            AnimatedVisibility(
                visibleState = state,
                enter = if (reduceMotion) fadeIn(tween(120)) else fadeIn(tween(120)) + scaleIn(tween(160), 0.92f, if (touchPoint != null) TransformOrigin.Center else TransformOrigin(1f, 0f)),
                exit = fadeOut(tween(100)),
            ) {
                MenuCard(entries, onDismiss)
            }
        }
    }
}

@Composable
private fun MenuCard(entries: List<MenuEntry>, onDismiss: () -> Unit) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    Column(
        Modifier
            .width(MenuWidth)
            .dropShadow(Shapes.menu, Elevation.menu)
            .clip(Shapes.menu)
            .background(colors.surface)
            .clickable(interactionSource = null, indication = null) { }
            .padding(Spacing.s6),
    ) {
        entries.forEach { entry ->
            when (entry) {
                MenuEntry.Divider -> Divider(Modifier.padding(vertical = Spacing.s6), inset = Spacing.s12)
                is MenuEntry.Item -> CompositionLocalProvider(
                    LocalContentColor provides if (entry.destructive) colors.destructiveText else colors.textPrimary,
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Button) { onDismiss(); entry.onClick() }
                            .padding(horizontal = Spacing.s12, vertical = Spacing.s8),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(entry.icon, contentDescription = null)
                        Spacer(Modifier.size(Spacing.s16))
                        Text(entry.label, type.body.copy(fontWeight = type.ride.fontWeight))
                    }
                }
            }
        }
    }
}

private class MenuPositionProvider(val gap: Int, val margin: Int, val shadowRoom: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val cardWidth = popupContentSize.width - 2 * shadowRoom
        val x = max(margin, min(anchorBounds.right - cardWidth, windowSize.width - margin - cardWidth))
        return IntOffset(x - shadowRoom, anchorBounds.bottom + gap - shadowRoom)
    }
}

private class TouchMenuPositionProvider(val touch: IntOffset, val gap: Int, val margin: Int, val shadowRoom: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val cardWidth = popupContentSize.width - 2 * shadowRoom
        val cardHeight = popupContentSize.height - 2 * shadowRoom
        val x = (anchorBounds.left + touch.x - cardWidth / 2).coerceIn(margin, max(margin, windowSize.width - margin - cardWidth))
        val below = anchorBounds.top + touch.y + gap
        val y = if (below + cardHeight <= windowSize.height - margin) below else max(margin, anchorBounds.top + touch.y - gap - cardHeight)
        return IntOffset(x - shadowRoom, y - shadowRoom)
    }
}

/**
 * A dialog that rises from the bottom over a scrim (DESIGN.md §6): inset 12 from the sides and 24 from
 * the bottom, radius 32. Draw it last inside a full-screen `Box`. Back or a tap on the scrim calls [onDismiss].
 */
@Composable
fun BoxScope.BottomDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reduceMotion = ReisjeTheme.reduceMotion
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = visible,
        onBackCompleted = onDismiss,
    )
    AnimatedVisibility(visible, Modifier.matchParentSize(), enter = fadeIn(tween(200)), exit = fadeOut(tween(160))) {
        Box(
            Modifier
                .fillMaxSize()
                .background(ReisjeTheme.colors.scrim)
                .clickable(interactionSource = null, indication = null, onClick = onDismiss),
        )
    }
    AnimatedVisibility(
        visible,
        Modifier.align(Alignment.BottomCenter),
        enter = if (reduceMotion) fadeIn(tween(160)) else slideInVertically(tween(260)) { it } + fadeIn(tween(160)),
        exit = if (reduceMotion) fadeOut(tween(120)) else slideOutVertically(tween(200)) { it } + fadeOut(tween(160)),
    ) {
        Column(
            modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = Spacing.s12, end = Spacing.s12, bottom = Spacing.s24)
                .fillMaxWidth()
                .clip(Shapes.bottomDialog)
                .background(ReisjeTheme.colors.surface)
                .clickable(interactionSource = null, indication = null) { }
                .padding(horizontal = Spacing.s20, vertical = Spacing.s24),
            content = content,
        )
    }
}

/** "Delete To work?" with Delete and "Keep it" (`12-delete-confirm.png`). Undo follows in a toast. */
@Composable
fun BoxScope.DeleteFavouriteDialog(
    visible: Boolean,
    name: String?,
    from: String,
    to: String,
    color: FavouriteColor,
    onDelete: () -> Unit,
    onKeep: () -> Unit,
) {
    val type = ReisjeTheme.type
    val route = routeText(from, to)
    BottomDialog(visible, onDismiss = onKeep) {
        FavouriteTile(color, size = 56.dp)
        Spacer(Modifier.size(Spacing.s16))
        Text(stringResource(Res.string.dialog_delete_title, name ?: route), type.titleL)
        Spacer(Modifier.size(Spacing.s8))
        Text(stringResource(Res.string.dialog_delete_body, route), type.body, color = ReisjeTheme.colors.textBody)
        Spacer(Modifier.size(Spacing.s24))
        PillButton(stringResource(Res.string.action_delete), onDelete, Modifier.fillMaxWidth(), style = PillStyle.Destructive)
        Spacer(Modifier.size(Spacing.s12))
        PillButton(stringResource(Res.string.action_keep_it), onKeep, Modifier.fillMaxWidth(), style = PillStyle.Tonal)
    }
}

/**
 * The Undo toast for the favourite deleted last, fading in and out; it keeps its text while it fades.
 * The 5 seconds run in `UndoDelete`, so the toast carries on across screens.
 */
@Composable
fun UndoToastHost(pending: RemovedFavourite?, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    val last = remember { arrayOfNulls<RemovedFavourite>(1) }
    pending?.let { last[0] = it }
    AnimatedVisibility(pending != null, modifier, enter = fadeIn(), exit = fadeOut()) {
        val f = (pending ?: last[0])?.favourite
        val name = f?.let { it.name.ifBlank { routeText(it.from.name, it.to.name) } }.orEmpty()
        UndoToast(stringResource(Res.string.undo_deleted, name), onUndo = onUndo)
    }
}

/** "To work deleted · Undo": 60 tall, at the bottom of the screen. The screen removes it after 5 s. */
@Composable
fun UndoToast(message: String, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(CircleShape)
            .background(colors.toast)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(start = Spacing.s20, end = Spacing.s8, top = Spacing.s8, bottom = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(message, type.buttonSmall, color = colors.onToast, modifier = Modifier.weight(1f))
        Spacer(Modifier.size(Spacing.s12))
        Box(
            Modifier
                .heightIn(min = MinSize.touch)
                .clip(CircleShape)
                .background(colors.action)
                .clickable(role = Role.Button, onClick = onUndo)
                .padding(horizontal = Spacing.s18, vertical = Spacing.s10),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(Res.string.action_undo), type.buttonSmall.copy(fontWeight = type.button.fontWeight), color = colors.onAction)
        }
    }
}

/**
 * "No connection · times from 08:10 · Retry" above the main card while offline. With [serverError]
 * the connection is fine but the proxy or NS failed: "Can't update · times from 08:10".
 */
@Composable
fun OfflineBanner(timesFrom: String, onRetry: () -> Unit, modifier: Modifier = Modifier, serverError: Boolean = false) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    Row(
        modifier
            .fillMaxWidth()
            .clip(Shapes.banner)
            .background(colors.toast)
            .padding(start = Spacing.s14, end = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(ReisjeIcon.WifiOff, contentDescription = null, size = 18.dp, tint = colors.action)
        Spacer(Modifier.size(Spacing.s10))
        Text(
            stringResource(if (serverError) Res.string.server_banner else Res.string.offline_banner, timesFrom),
            type.meta.copy(fontWeight = type.caption.fontWeight),
            color = colors.onToast,
            modifier = Modifier.weight(1f).padding(vertical = Spacing.s12),
        )
        Box(
            Modifier
                .heightIn(min = MinSize.touch)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onRetry)
                .padding(horizontal = Spacing.s12),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(Res.string.action_retry), type.meta.copy(fontWeight = type.button.fontWeight), color = colors.action)
        }
    }
}
