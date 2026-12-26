package com.dontsaybojio.reisje.ui.components

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.platform.Platform
import com.dontsaybojio.reisje.platform.currentPlatform
import com.dontsaybojio.reisje.ui.theme.LocalContentColor
import com.dontsaybojio.reisje.ui.theme.ReisjePalette
import kotlinx.coroutines.launch

/**
 * For everything that can be pressed (DESIGN.md §9 "Mouse and keyboard"): the hand cursor, and a ring
 * while the keyboard is on it. Put it just before the `clip` of the element, with the same [shape].
 * [inside] draws the ring within the element's edge, for a row that fills a card.
 */
fun Modifier.tapTarget(shape: Shape, inside: Boolean = false, enabled: Boolean = true): Modifier =
    then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier).then(FocusRingElement(shape, inside))

/** One white and one ink line, so that one of them stands out on any colour. */
private val RingLine = 2.dp

private data class FocusRingElement(val shape: Shape, val inside: Boolean) : ModifierNodeElement<FocusRingNode>() {
    override fun create() = FocusRingNode(shape, inside)
    override fun update(node: FocusRingNode) {
        node.shape = shape
        node.inside = inside
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "focusRing"
    }
}

private class FocusRingNode(var shape: Shape, var inside: Boolean) :
    Modifier.Node(), FocusEventModifierNode, DrawModifierNode, CompositionLocalConsumerModifierNode {
    private var focused = false

    /** Not for a button inside this one: then only `hasFocus` is true. */
    override fun onFocusEvent(focusState: FocusState) {
        if (focused == focusState.isFocused) return
        focused = focusState.isFocused
        invalidateDraw()
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        // A click with the mouse moves the focus too, but there the cursor already shows where you are.
        if (!focused || currentValueOf(LocalInputModeManager).inputMode != InputMode.Keyboard) return
        val outline = shape.createOutline(size, layoutDirection, this)
        val line = RingLine.toPx()
        val (white, ink) = if (inside) -line * 1.5f to -line * 0.5f else line * 0.5f to line * 1.5f
        drawPath(outline.grownBy(white), Color.White, style = Stroke(line))
        drawPath(outline.grownBy(ink), ReisjePalette.Ink, style = Stroke(line))
    }
}

/** The outline moved outwards by [by] px (inwards when negative), with its corners still parallel. */
internal fun Outline.grownBy(by: Float): Path {
    val rounded = when (this) {
        is Outline.Rounded -> roundRect
        else -> RoundRect(bounds)
    }
    fun CornerRadius.grown() = if (x == 0f && y == 0f) this else CornerRadius((x + by).coerceAtLeast(0f), (y + by).coerceAtLeast(0f))
    return Path().apply {
        addRoundRect(
            RoundRect(
                left = rounded.left - by,
                top = rounded.top - by,
                right = rounded.right + by,
                bottom = rounded.bottom + by,
                topLeftCornerRadius = rounded.topLeftCornerRadius.grown(),
                topRightCornerRadius = rounded.topRightCornerRadius.grown(),
                bottomRightCornerRadius = rounded.bottomRightCornerRadius.grown(),
                bottomLeftCornerRadius = rounded.bottomLeftCornerRadius.grown(),
            ),
        )
    }
}

/**
 * How anything that can be pressed reacts: darker while pressed, and a tint of its own text colour
 * under the mouse, so it shows on every favourite colour and in dark mode. Focus has its own ring ([tapTarget]).
 */
internal object ReisjeIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = PressAndHoverNode(interactionSource)
    override fun equals(other: Any?) = other === this
    override fun hashCode() = -1
}

private class PressAndHoverNode(private val interactions: InteractionSource) :
    Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
    private var presses = 0
    private var hovers = 0

    override fun onAttach() {
        coroutineScope.launch {
            interactions.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> presses++
                    is PressInteraction.Release, is PressInteraction.Cancel -> presses--
                    is HoverInteraction.Enter -> hovers++
                    is HoverInteraction.Exit -> hovers--
                    else -> return@collect
                }
                invalidateDraw()
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (presses > 0) {
            drawRect(Color.Black.copy(alpha = 0.3f))
        } else if (hovers > 0) {
            drawRect(currentValueOf(LocalContentColor).copy(alpha = 0.08f))
        }
    }
}

/** How far one press of an arrow key scrolls. */
private val ArrowScroll = 80.dp

/**
 * Goes on a screen's outermost box, so that the keyboard works there from the start: on the web the screen
 * itself takes the focus when it opens. The arrow keys, Page Up, Page Down, Home, End and Space then scroll
 * [scroll], also with the focus on a button that doesn't use them, and Tab goes to the first button.
 * The screen itself is never a stop for Tab.
 */
@Composable
fun Modifier.screenKeys(scroll: ScrollState): Modifier {
    val scope = rememberCoroutineScope()
    val arrow = with(LocalDensity.current) { ArrowScroll.toPx() }
    val keys = Modifier.onKeyEvent { event ->
        val by = event.scrollDistance(arrow, scroll.viewportSize.toFloat(), scroll.value.toFloat(), scroll.maxValue.toFloat())
        if (by == null || scroll.maxValue == 0) return@onKeyEvent false
        scope.launch { scroll.animateScrollBy(by) }
        true
    }
    if (currentPlatform != Platform.Web) return then(keys)

    val focus = remember { ScreenFocus() }
    LaunchedEffect(focus) { focus.request() }
    return then(keys).then(focus.modifier)
}

/** A focus target that only takes the focus when asked to: Tab passes it by. */
private class ScreenFocus {
    private val requester = FocusRequester()

    // Not Compose state on purpose: turning it off again would take the focus away.
    private var requesting = false
    val modifier = Modifier.focusRequester(requester).focusProperties { canFocus = requesting }.focusTarget()

    fun request() {
        requesting = true
        requester.requestFocus()
        requesting = false
    }
}

private fun KeyEvent.scrollDistance(arrow: Float, viewport: Float, position: Float, max: Float): Float? =
    if (type != KeyEventType.KeyDown || isCtrlPressed || isMetaPressed || isAltPressed) null else scrollDistance(key, isShiftPressed, arrow, viewport, position, max)

/** How far [key] scrolls a page that shows [viewport] px and is at [position] of [max]; null for a key that doesn't scroll. */
internal fun scrollDistance(key: Key, shift: Boolean, arrow: Float, viewport: Float, position: Float, max: Float): Float? {
    // A little of the old page stays in view.
    val page = viewport * 0.9f
    return when (key) {
        Key.DirectionDown -> arrow
        Key.DirectionUp -> -arrow
        Key.PageDown -> page
        Key.PageUp -> -page
        Key.Spacebar -> if (shift) -page else page
        Key.MoveHome -> -position
        Key.MoveEnd -> max - position
        else -> null
    }
}
