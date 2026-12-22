package com.dontsaybojio.reisje.ui.motion

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.ResizeMode.Companion.RemeasureToBounds
import androidx.compose.animation.SharedTransitionScope.ResizeMode.Companion.scaleToBounds
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme

/**
 * Home → Route: the tapped card or "Also saved" row grows into Route's coloured header, with the
 * route text (and on the main card, the countdown) moving to their place in it.
 *
 * Set by [App][com.dontsaybojio.reisje.App] around the `NavDisplay`; null anywhere else (previews,
 * the gallery), where [routeShared] does nothing.
 */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/**
 * Which favourite the cards and header below belong to. Home provides it around each card, Route
 * around its header; components that see none (the gallery's mocks) don't take part.
 */
val LocalRouteShared = compositionLocalOf<RouteShared?> { null }

/**
 * A favourite as Route shows it. [reversed] is part of the key so Reverse, which swaps the Route
 * screen for the other direction, fades instead of morphing the header into itself.
 */
@Immutable
data class RouteShared(val favouriteId: String, val reversed: Boolean = false)

/** The parts that move between Home and Route. */
enum class RoutePart { Container, RouteText, Countdown }

private data class RouteSharedKey(val route: RouteShared, val part: RoutePart)

/** The whole Home → Route transition, so the morph and the screen fade finish together. */
private const val DURATION = 380

private val boundsSpec: BoundsTransform = BoundsTransform { _, _ -> tween(DURATION, easing = FastOutSlowInEasing) }

/**
 * Route's own screen transition: a crossfade, so the header's morph isn't fighting a slide. The
 * outgoing screen fades quickly; the incoming one comes in behind the moving card.
 */
private val crossfade: AnimatedContentTransitionScope<Scene<*>>.() -> ContentTransform = {
    fadeIn(tween(DURATION - 140, delayMillis = 140)) togetherWith fadeOut(tween(140))
}

/** [NavEntry][androidx.navigation3.runtime.NavEntry] metadata for Route: the crossfade, both ways and on predictive back. */
val RouteTransitionMetadata: Map<String, Any> =
    NavDisplay.transitionSpec(crossfade) +
        NavDisplay.popTransitionSpec(crossfade) +
        NavDisplay.predictivePopTransitionSpec { crossfade(this) }

/**
 * Marks this node as [part] of the favourite in [LocalRouteShared], matched to the same part on the
 * other screen. Put it before `clip` and `background` so the bounds hold the whole shape. Does
 * nothing outside the app's navigation, without a [LocalRouteShared], or when motion is reduced.
 */
@Composable
fun Modifier.routeShared(part: RoutePart): Modifier {
    val route = LocalRouteShared.current ?: return this
    val scope = LocalSharedTransitionScope.current ?: return this
    if (ReisjeTheme.reduceMotion) return this
    val visibility = LocalNavAnimatedContentScope.current
    return with(scope) {
        this@routeShared.sharedBounds(
            sharedContentState = rememberSharedContentState(RouteSharedKey(route, part)),
            animatedVisibilityScope = visibility,
            boundsTransform = boundsSpec,
            resizeMode = when (part) {
                // The card's content relays out at each step, so its corners and padding stay put.
                RoutePart.Container -> RemeasureToBounds
                // Text changes style (routeName → titleL, XL → L countdown): scale it instead of rewrapping.
                RoutePart.RouteText -> scaleToBounds(ContentScale.FillWidth, Alignment.CenterStart)
                RoutePart.Countdown -> scaleToBounds(ContentScale.Fit, Alignment.BottomEnd)
            },
        )
    }
}
