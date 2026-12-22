package com.dontsaybojio.reisje.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import com.dontsaybojio.reisje.platform.Platform
import com.dontsaybojio.reisje.platform.currentPlatform
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.cd_close
import com.dontsaybojio.reisje.ui.theme.LocalContentColor
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.Spacing
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * A touch-and-hold on a favourite (DESIGN.md §10): [onLongPress] opens its menu. Screen readers get
 * the long press as an action named [label], plus [actions] (Edit favourite, Delete) directly.
 */
@Immutable
data class LongPress(
    val label: String,
    val onLongPress: () -> Unit,
    val actions: List<CustomAccessibilityAction> = emptyList(),
)

/** A tap, and with [longPress] a touch-and-hold too. */
fun Modifier.pressable(onClick: () -> Unit, longPress: LongPress?): Modifier =
    if (longPress == null) {
        clickable(role = Role.Button, onClick = onClick)
    } else {
        combinedClickable(role = Role.Button, onLongClickLabel = longPress.label, onLongClick = longPress.onLongPress, onClick = onClick)
            .then(if (longPress.actions.isNotEmpty()) Modifier.semantics { customActions = longPress.actions } else Modifier)
    }

/**
 * Reports where each touch goes down, without taking the touch from anything else: a
 * touch-and-hold menu then opens where the finger is.
 */
fun Modifier.onPressDown(onDown: (Offset) -> Unit): Modifier = pointerInput(onDown) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        onDown(down.position)
    }
}

/** The same menu with a mouse: a right-click, or Ctrl and a click, which is how a Mac with one button does it. */
fun Modifier.onSecondaryClick(onClick: (Offset) -> Unit): Modifier = pointerInput(onClick) {
    awaitPointerEventScope {
        while (true) {
            // First, so that the row itself doesn't take a Ctrl-click as a tap.
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull() ?: continue
            if (event.type != PointerEventType.Press || change.type != PointerType.Mouse) continue
            if (event.buttons.isSecondaryPressed || event.keyboardModifiers.isCtrlPressed) {
                change.consume()
                onClick(change.position)
            }
        }
    }
}

/** And with the keyboard: Shift+F10, as in other apps. Holding Enter works too, that's a touch-and-hold. */
fun Modifier.onMenuKey(onOpen: () -> Unit): Modifier = onKeyEvent { event ->
    val menuKey = event.key == Key.Menu || (event.key == Key.F10 && event.isShiftPressed)
    if (menuKey && event.type == KeyEventType.KeyDown) onOpen()
    menuKey
}

/**
 * One of several choices, next to `selectable`. On the web that only becomes `aria-selected`, which screen
 * readers ignore on a radio button: without this they call every one of them "not checked".
 */
fun Modifier.radioState(selected: Boolean): Modifier =
    if (currentPlatform == Platform.Web) semantics { toggleableState = ToggleableState(selected) } else this

/**
 * Behind a menu or dialog: a tap closes it. Tab leaves it out, the keyboard has Escape. On the web screen readers
 * see it as a button, so there it gets a name.
 */
@Composable
internal fun Modifier.tapToClose(onClose: () -> Unit): Modifier {
    val label = stringResource(Res.string.cd_close)
    return focusProperties { canFocus = false }
        .clickable(interactionSource = null, indication = null, onClick = onClose)
        .then(if (currentPlatform == Platform.Web) Modifier.semantics { contentDescription = label } else Modifier)
}

/**
 * Swipe a row to the left to delete it (DESIGN.md §10 "Swipe a row to delete"). The red Delete shows
 * behind it as it moves; letting go past 40% of the width (or with a quick flick) deletes, anything
 * less springs back. The row's own screen-reader actions should offer Delete too: a swipe can't be
 * done with a screen reader.
 */
@Composable
fun SwipeToDelete(
    label: String,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = Shapes.card,
    content: @Composable () -> Unit,
) {
    val colors = ReisjeTheme.colors
    val reduceMotion = ReisjeTheme.reduceMotion
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val flick = with(LocalDensity.current) { 1000.dp.toPx() }
    var width by remember { mutableIntStateOf(0) }
    var offset by remember { mutableFloatStateOf(0f) }
    var past by remember { mutableStateOf(false) }

    fun threshold() = width * 0.4f

    Box(modifier.onSizeChanged { width = it.width }) {
        if (offset < 0f) {
            Row(
                Modifier.matchParentSize().clip(shape).background(colors.destructive).padding(horizontal = Spacing.s24),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s8, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompositionLocalProvider(LocalContentColor provides colors.onDestructive) {
                    Icon(ReisjeIcon.Trash, contentDescription = null)
                    Text(label, ReisjeTheme.type.buttonSmall.copy(fontWeight = ReisjeTheme.type.button.fontWeight))
                }
            }
        }
        Box(
            Modifier
                .graphicsLayer { translationX = offset }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        offset = (offset + delta).coerceIn(-width.toFloat(), 0f)
                        val nowPast = offset < -threshold()
                        if (nowPast != past) {
                            past = nowPast
                            haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                        }
                    },
                    onDragStopped = { velocity ->
                        val delete = offset < -threshold() || (velocity < -flick && offset < -width * 0.15f)
                        past = false
                        if (delete) {
                            if (!reduceMotion) animate(offset, -width.toFloat(), animationSpec = tween(160)) { v, _ -> offset = v }
                            onDelete()
                            // Undo brings the row back as a new item; reset in case this one stays.
                            offset = 0f
                        } else {
                            scope.launch {
                                if (reduceMotion) offset = 0f else animate(offset, 0f, animationSpec = spring()) { v, _ -> offset = v }
                            }
                        }
                    },
                ),
        ) { content() }
    }
}

/**
 * Animates an item to its new place when the items around it move (a reorder in Edit mode),
 * instead of jumping. Off for the item being dragged, which follows the finger.
 */
fun Modifier.animatePlacement(enabled: Boolean): Modifier = composed {
    val scope = rememberCoroutineScope()
    var target by remember { mutableStateOf<IntOffset?>(null) }
    val animatable = remember { mutableStateOf<Animatable<IntOffset, AnimationVector2D>?>(null) }
    onPlaced { target = it.positionInParent().round() }
        .graphicsLayer {
            val t = target ?: return@graphicsLayer
            val a = animatable.value ?: Animatable(t, IntOffset.VectorConverter).also { animatable.value = it }
            if (!enabled) {
                if (a.targetValue != t || a.value != t) scope.launch { a.snapTo(t) }
                translationY = 0f
                return@graphicsLayer
            }
            if (a.targetValue != t) {
                scope.launch { a.animateTo(t, spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold)) }
            }
            translationY = (a.value - t).y.toFloat()
        }
}
