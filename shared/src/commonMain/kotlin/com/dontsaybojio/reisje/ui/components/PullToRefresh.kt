package com.dontsaybojio.reisje.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.a11y_refresh
import com.dontsaybojio.reisje.ui.theme.Elevation
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.min

private val Threshold = 72.dp
private val IndicatorSize = 40.dp

/**
 * Pull to refresh (DESIGN.md §10) around one vertically scrolling child. Pulling down past the top by
 * 72 dp and letting go calls [onRefresh]; a round surface with a spinning arc follows the finger and
 * stays while [refreshing]. Screen readers get a "Refresh" action instead of the gesture.
 * On the web there's a refresh button too, on the screens themselves.
 * [indicatorTop] places the indicator, e.g. below the status bar.
 */
@Composable
fun PullToRefreshBox(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    indicatorTop: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val thresholdPx = with(LocalDensity.current) { Threshold.toPx() }
    val pulled = remember { Animatable(0f) }
    val currentRefreshing by rememberUpdatedState(refreshing)
    val currentOnRefresh by rememberUpdatedState(onRefresh)

    LaunchedEffect(refreshing) {
        if (refreshing) pulled.animateTo(thresholdPx, tween(180)) else pulled.animateTo(0f, tween(220))
    }

    // A mouse wheel or touchpad can't let go, and turning it further at the top isn't meant as a pull.
    var wheel by remember { mutableStateOf(false) }
    val connection = remember(thresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Pushing back up while pulled shrinks the pull before the list scrolls.
                if (available.y < 0 && pulled.value > 0f && !currentRefreshing) {
                    val consumed = maxOf(available.y, -pulled.value)
                    scope.launch { pulled.snapTo(pulled.value + consumed) }
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // What the list couldn't scroll at its top becomes the pull, with resistance.
                if (!wheel && source == NestedScrollSource.UserInput && available.y > 0 && !currentRefreshing) {
                    scope.launch { pulled.snapTo(min(pulled.value + available.y * 0.5f, thresholdPx * 1.6f)) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (currentRefreshing || pulled.value <= 0f) return Velocity.Zero
                if (pulled.value >= thresholdPx) {
                    currentOnRefresh()
                    pulled.animateTo(thresholdPx, tween(160))
                } else {
                    pulled.animateTo(0f, tween(200))
                }
                return available
            }
        }
    }

    val refreshLabel = stringResource(Res.string.a11y_refresh)
    Box(
        modifier
            .pointerInput(Unit) {
                awaitPointerEventScope { while (true) wheel = awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Scroll }
            }
            .nestedScroll(connection)
            .semantics { customActions = listOf(CustomAccessibilityAction(refreshLabel) { currentOnRefresh(); true }) },
    ) {
        content()
        val progress = (pulled.value / thresholdPx).coerceIn(0f, 1f)
        if (pulled.value > 0f || refreshing) {
            RefreshIndicator(
                progress = progress,
                spinning = refreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = indicatorTop)
                    .graphicsLayer {
                        translationY = pulled.value - IndicatorSize.toPx()
                        alpha = progress
                        val scale = 0.6f + 0.4f * progress
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }
    }
}

@Composable
private fun RefreshIndicator(progress: Float, spinning: Boolean, modifier: Modifier) {
    val colors = ReisjeTheme.colors
    val rotation = if (spinning) {
        val transition = rememberInfiniteTransition(label = "refresh")
        transition.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "spin").value
    } else {
        progress * 270f
    }
    Box(
        modifier
            .size(IndicatorSize)
            .dropShadow(CircleShape, Elevation.floating)
            .clip(CircleShape)
            .background(colors.surface),
        contentAlignment = Alignment.Center,
    ) {
        val ink = colors.textPrimary
        Canvas(Modifier.size(20.dp).graphicsLayer { rotationZ = rotation }) {
            drawArc(
                color = ink,
                startAngle = -90f,
                sweepAngle = if (spinning) 270f else 30f + 240f * progress,
                useCenter = false,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}
