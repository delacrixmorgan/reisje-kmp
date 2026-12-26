package com.dontsaybojio.reisje.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.dialog
import androidx.compose.ui.semantics.heading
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
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dontsaybojio.reisje.data.RemovedFavourite
import com.dontsaybojio.reisje.platform.ModalLayer
import com.dontsaybojio.reisje.platform.Platform
import com.dontsaybojio.reisje.ui.theme.windowLayout
import com.dontsaybojio.reisje.platform.currentPlatform
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.action_delete
import com.dontsaybojio.reisje.resources.action_keep_it
import com.dontsaybojio.reisje.resources.action_retry
import com.dontsaybojio.reisje.resources.action_undo
import com.dontsaybojio.reisje.resources.dialog_delete_body
import com.dontsaybojio.reisje.resources.dialog_delete_body_web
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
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

/** A bottom dialog stays a phone-sized card in a wide window. */
private val DialogMaxWidth = 480.dp

/** How much a back swipe shrinks the menu, and how far it lowers a dialog (of its height), before letting go. */
private const val MENU_BACK_SHRINK = 0.15f
private const val DIALOG_BACK_SINK = 0.35f

/** Android's curve for back previews: most of the movement comes early in the swipe. */
private val BackEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

/**
 * Back for a menu or dialog, with a preview: [onProgress] follows the swipe from 0 to 1 (never called
 * for a back button or key). Then either [onBack], or [onCancel] when the swipe is taken back.
 */
@Composable
private fun OverlayBackHandler(enabled: Boolean, onBack: () -> Unit, onCancel: () -> Unit, onProgress: (Float) -> Unit) {
    val state = rememberNavigationEventState(NavigationEventInfo.None)
    val currentOnProgress by rememberUpdatedState(onProgress)
    LaunchedEffect(state) {
        snapshotFlow { (state.transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent?.progress }
            .filterNotNull()
            .collect { currentOnProgress(BackEasing.transform(it.coerceIn(0f, 1f))) }
    }
    NavigationBackHandler(state = state, isBackEnabled = enabled, onBackCancelled = onCancel, onBackCompleted = onBack)
}

/**
 * The ··· menu (DESIGN.md §6): 230 wide, anchored under its button and right-aligned to it, kept
 * 16 dp inside the window. Place it in the same `Box` as the button. Back, a tap outside or picking
 * an item closes it; a back swipe shrinks it first.
 *
 * With [touchPoint] (a touch-and-hold, in the parent's coordinates) it opens at that point instead,
 * centred under the finger, or above it when there's no room below.
 */
@Composable
fun MoreMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    entries: List<MenuEntry>,
    touchPoint: IntOffset? = null,
) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = expanded
    if (!state.currentState && !state.targetState) return

    val density = LocalDensity.current
    val position = remember(density, touchPoint) {
        with(density) {
            if (touchPoint != null) {
                TouchMenuPositionProvider(touchPoint, Spacing.s12.roundToPx(), Spacing.screen.roundToPx())
            } else {
                MenuPositionProvider(Spacing.s8.roundToPx(), Spacing.screen.roundToPx())
            }
        }
    }
    val reduceMotion = ReisjeTheme.reduceMotion
    val origin = if (touchPoint != null) TransformOrigin.Center else TransformOrigin(1f, 0f)
    // The popup covers the window and places the card itself. In a popup the size of the card, the touch
    // that starts a back swipe counts as a tap outside: the popup goes away mid-swipe, and Android
    // crashes the app by sending the rest of the swipe to it.
    val window = remember { FullWindowPositionProvider() }
    Popup(popupPositionProvider = window, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true, clippingEnabled = false)) {
        var back by remember { mutableFloatStateOf(0f) }
        LaunchedEffect(expanded) { if (expanded) back = 0f }
        OverlayBackHandler(enabled = expanded, onBack = onDismiss, onCancel = { back = 0f }, onProgress = { if (!reduceMotion) back = it })
        // On the web screen readers then stay in the menu, instead of finding it after everything else on the page.
        Box(Modifier.fillMaxSize().then(if (currentPlatform == Platform.Web) Modifier.semantics { dialog() } else Modifier)) {
            // Beside the card, not round it: screen readers can't get to buttons inside a button.
            Box(Modifier.matchParentSize().tapToClose(onDismiss))
            AnimatedVisibility(
                visibleState = state,
                modifier = Modifier
                    .layout { measurable, constraints ->
                        val card = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            window.anchor?.let { card.place(position.calculatePosition(it.bounds, it.windowSize, it.layoutDirection, IntSize(card.width, card.height))) }
                        }
                    }
                    .graphicsLayer {
                        scaleX = 1f - MENU_BACK_SHRINK * back
                        scaleY = scaleX
                        transformOrigin = origin
                    },
                enter = if (reduceMotion) fadeIn(tween(120)) else fadeIn(tween(120)) + scaleIn(tween(160), 0.92f, origin),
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
    val focus = LocalFocusManager.current
    val inputMode = LocalInputModeManager.current
    val firstItem = remember { FocusRequester() }
    // Opened with the keyboard: it goes on from the first item.
    LaunchedEffect(Unit) { if (inputMode.inputMode == InputMode.Keyboard) firstItem.requestFocus() }
    val firstIndex = entries.indexOfFirst { it is MenuEntry.Item }
    Column(
        Modifier
            .width(MenuWidth)
            .dropShadow(Shapes.menu, Elevation.menu)
            .clip(Shapes.menu)
            .background(colors.surface)
            // Keeps taps off what's behind it. Not `clickable`: screen readers would see a button without a name.
            .pointerInput(Unit) { detectTapGestures { } }
            .onKeyEvent { event ->
                val direction = when (event.key) {
                    Key.DirectionDown -> FocusDirection.Next
                    Key.DirectionUp -> FocusDirection.Previous
                    else -> return@onKeyEvent false
                }
                if (event.type == KeyEventType.KeyDown) {
                    inputMode.requestInputMode(InputMode.Keyboard)
                    focus.moveFocus(direction)
                }
                true
            }
            .padding(Spacing.s6),
    ) {
        entries.forEachIndexed { index, entry ->
            when (entry) {
                MenuEntry.Divider -> Divider(Modifier.padding(vertical = Spacing.s6), inset = Spacing.s12)
                is MenuEntry.Item -> CompositionLocalProvider(
                    LocalContentColor provides if (entry.destructive) colors.destructiveText else colors.textPrimary,
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .then(if (index == firstIndex) Modifier.focusRequester(firstItem) else Modifier)
                            .tapTarget(RoundedCornerShape(14.dp), inside = true)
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

/** Puts a window-sized popup over the whole window, and passes on where its anchor is. */
private class FullWindowPositionProvider : PopupPositionProvider {
    data class Anchor(val bounds: IntRect, val windowSize: IntSize, val layoutDirection: LayoutDirection)

    var anchor by mutableStateOf<Anchor?>(null)
        private set

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        anchor = Anchor(anchorBounds, windowSize, layoutDirection)
        return IntOffset.Zero
    }
}

private class MenuPositionProvider(val gap: Int, val margin: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val width = popupContentSize.width
        val x = max(margin, min(anchorBounds.right - width, windowSize.width - margin - width))
        return IntOffset(x, anchorBounds.bottom + gap)
    }
}

private class TouchMenuPositionProvider(val touch: IntOffset, val gap: Int, val margin: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val (width, height) = popupContentSize
        val x = (anchorBounds.left + touch.x - width / 2).coerceIn(margin, max(margin, windowSize.width - margin - width))
        val below = anchorBounds.top + touch.y + gap
        val y = if (below + height <= windowSize.height - margin) below else max(margin, anchorBounds.top + touch.y - gap - height)
        return IntOffset(x, y)
    }
}

/**
 * A dialog that rises from the bottom over a scrim (DESIGN.md §6): inset 12 from the sides and 24 from
 * the bottom, radius 32. Draw it last inside a full-screen `Box`. Back, a tap on the scrim or dragging
 * the dialog down calls [onDismiss]. A drag closes it past 40% of its height or with a quick flick;
 * anything less springs back. A back swipe lowers it part of the way first. At most 480 wide, centred; content too tall for a low window scrolls. Content that scrolls by itself (the time wheels) keeps its own drags.
 */
@Composable
fun BoxScope.BottomDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalLayer(visible) { shown -> DialogCard(shown, onDismiss, modifier, content) }
}

@Composable
private fun BoxScope.DialogCard(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reduceMotion = ReisjeTheme.reduceMotion
    val short = ReisjeTheme.windowLayout.short
    val scope = rememberCoroutineScope()
    val flick = with(LocalDensity.current) { 500.dp.toPx() }
    var height by remember { mutableIntStateOf(0) }
    var offset by remember { mutableFloatStateOf(0f) }
    var settling by remember { mutableStateOf<Job?>(null) }

    suspend fun settle(target: Float, velocity: Float = 0f) =
        animate(offset, target, velocity, spring(stiffness = Spring.StiffnessMedium, visibilityThreshold = 1f)) { v, _ ->
            offset = v.coerceAtLeast(0f)
        }

    // Opened again while it was still closing after a drag: come back from there.
    LaunchedEffect(visible) { if (visible && offset > 0f) settle(0f) }

    OverlayBackHandler(
        enabled = visible,
        // Closes from where the swipe left it.
        onBack = onDismiss,
        onCancel = { settling = scope.launch { settle(0f) } },
        onProgress = {
            if (!reduceMotion) {
                settling?.cancel()
                offset = it * DIALOG_BACK_SINK * height
            }
        },
    )
    AnimatedVisibility(visible, Modifier.matchParentSize(), enter = fadeIn(tween(200)), exit = fadeOut(tween(160))) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { if (height > 0) alpha = 1f - (offset / height).coerceIn(0f, 1f) }
                .background(ReisjeTheme.colors.scrim)
                .tapToClose(onDismiss),
        )
    }
    AnimatedVisibility(
        visible,
        Modifier.align(Alignment.BottomCenter),
        enter = if (reduceMotion) fadeIn(tween(160)) else slideInVertically(tween(260)) { it } + fadeIn(tween(160)),
        exit = if (reduceMotion) fadeOut(tween(120)) else slideOutVertically(tween(200)) { it } + fadeOut(tween(160)),
    ) {
        // Only once it is off the screen, so the closing dialog doesn't jump back up.
        DisposableEffect(Unit) { onDispose { offset = 0f } }
        Column(
            modifier
                .onSizeChanged { height = it.height }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = Spacing.s12, end = Spacing.s12, top = Spacing.s12, bottom = if (short) Spacing.s12 else Spacing.s24)
                .pageWidth(DialogMaxWidth)
                // Outside the layer it moves: inside, the finger hardly moves relative to the dialog,
                // and a flick has no speed.
                .draggable(
                    orientation = Orientation.Vertical,
                    enabled = visible,
                    state = rememberDraggableState { delta -> offset = (offset + delta).coerceAtLeast(0f) },
                    onDragStarted = { settling?.cancel() },
                    onDragStopped = { velocity ->
                        val dismiss = velocity > flick || (offset > height * 0.4f && velocity > -flick)
                        settling = scope.launch {
                            when {
                                dismiss -> {
                                    // With reduce motion it fades out where it was let go.
                                    if (!reduceMotion) settle(height.toFloat(), velocity)
                                    onDismiss()
                                }
                                reduceMotion -> offset = 0f
                                else -> settle(0f, velocity)
                            }
                        }
                    },
                )
                .graphicsLayer { translationY = offset }
                .clip(Shapes.bottomDialog)
                .background(ReisjeTheme.colors.surface)
                // Keeps taps off the scrim. Not `clickable`: iOS would read the whole dialog as one
                // button, and VoiceOver couldn't reach what's inside.
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(start = Spacing.s20, end = Spacing.s20, top = Spacing.s8),
        ) {
            DragHandle(Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.size(Spacing.s16))
            // Scrolls only when the window is too low for it; otherwise a drag anywhere moves the dialog.
            val scroll = rememberScrollState()
            Column(
                // The space below is part of what scrolls: at its edge the last button's focus ring would be cut off.
                Modifier.weight(1f, fill = false).verticalScroll(scroll, enabled = scroll.maxValue > 0).padding(bottom = Spacing.s24),
                content = content,
            )
        }
    }
}

/** The small bar at the top of a [BottomDialog] that shows it can be dragged; the whole dialog takes the drag. */
@Composable
private fun DragHandle(modifier: Modifier = Modifier) {
    Box(modifier.size(width = 36.dp, height = 4.dp).clip(CircleShape).background(ReisjeTheme.colors.iconMuted))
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
    val route = routeText(from, to)
    DestructiveDialog(
        visible = visible,
        title = stringResource(Res.string.dialog_delete_title, name ?: route),
        body = stringResource(if (currentPlatform.hasWidgets) Res.string.dialog_delete_body else Res.string.dialog_delete_body_web, route),
        confirm = stringResource(Res.string.action_delete),
        cancel = stringResource(Res.string.action_keep_it),
        onConfirm = onDelete,
        onCancel = onKeep,
        icon = { FavouriteTile(color, size = 56.dp) },
    )
}

/** Asks before something is deleted: a red [confirm] button and a way out. Back, the scrim and a drag down all mean [onCancel]. */
@Composable
fun BoxScope.DestructiveDialog(
    visible: Boolean,
    title: String,
    body: String,
    confirm: String,
    cancel: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    icon: (@Composable () -> Unit)? = null,
) {
    val type = ReisjeTheme.type
    BottomDialog(visible, onDismiss = onCancel) {
        val text: @Composable () -> Unit = {
            Text(title, type.titleL, Modifier.semantics { heading() })
            Spacer(Modifier.size(Spacing.s8))
            Text(body, type.body, color = ReisjeTheme.colors.textBody)
        }
        // A low window (a phone in landscape): icon beside the text, buttons side by side.
        if (ReisjeTheme.windowLayout.short && !ReisjeTheme.isLargeText) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s16)) {
                icon?.invoke()
                Column(Modifier.weight(1f)) { text() }
            }
            Spacer(Modifier.size(Spacing.s20))
            // The red button has a taller minimum height; next to each other they match.
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.s12)) {
                val button = Modifier.weight(1f).fillMaxHeight()
                PillButton(cancel, onCancel, button, style = PillStyle.Tonal)
                PillButton(confirm, onConfirm, button, style = PillStyle.Destructive)
            }
        } else {
            if (icon != null) {
                icon()
                Spacer(Modifier.size(Spacing.s16))
            }
            text()
            Spacer(Modifier.size(Spacing.s24))
            PillButton(confirm, onConfirm, Modifier.fillMaxWidth(), style = PillStyle.Destructive)
            Spacer(Modifier.size(Spacing.s12))
            PillButton(cancel, onCancel, Modifier.fillMaxWidth(), style = PillStyle.Tonal)
        }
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
                .tapTarget(CircleShape)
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
                .tapTarget(CircleShape, inside = true)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onRetry)
                .padding(horizontal = Spacing.s12),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(Res.string.action_retry), type.meta.copy(fontWeight = type.button.fontWeight), color = colors.action)
        }
    }
}
