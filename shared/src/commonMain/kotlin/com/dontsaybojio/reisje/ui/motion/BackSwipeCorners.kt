package com.dontsaybojio.reisje.ui.motion

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.coroutines.flow.first

/** As round as a bottom dialog. */
private val CornerRadius = 32.dp

/**
 * Rounds the corners of the page that shrinks during Android's back swipe, for as long as it is on its
 * way out. Opening a page or going back with a button leaves the corners alone, and so does a page
 * with its own back swipe transition ([RouteTransitionMetadata]): Route doesn't shrink.
 */
@Composable
fun <T : Any> rememberBackSwipeCornersNavEntryDecorator(): NavEntryDecorator<T> = remember {
    NavEntryDecorator { entry ->
        if (NavDisplay.PredictivePopTransitionKey.toString() in entry.metadata) {
            entry.Content()
        } else {
            Box(Modifier.backSwipeCorners(), propagateMinConstraints = true) { entry.Content() }
        }
    }
}

@Composable
private fun Modifier.backSwipeCorners(): Modifier {
    val transition = LocalNavAnimatedContentScope.current.transition
    val leaving = transition.targetState == EnterExitState.PostExit
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    // Stays true after letting go, until the page is gone or back in place.
    var swiped by remember { mutableStateOf(false) }
    LaunchedEffect(leaving, dispatcher) {
        swiped = false
        if (leaving && dispatcher != null) {
            dispatcher.transitionState.first { it is NavigationEventTransitionState.InProgress }
            swiped = true
        }
    }
    // Part of the page's own transition, so it follows the finger. Short: round early in the swipe.
    val roundness by transition.animateFloat({ tween(80) }, label = "back swipe corners") {
        if (it == EnterExitState.PostExit) 1f else 0f
    }
    if (!swiped) return this
    return graphicsLayer {
        shape = RoundedCornerShape(CornerRadius * roundness)
        clip = true
    }
}
