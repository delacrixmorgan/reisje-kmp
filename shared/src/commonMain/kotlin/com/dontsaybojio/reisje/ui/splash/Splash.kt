package com.dontsaybojio.reisje.ui.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.dontsaybojio.reisje.ui.theme.ReisjePalette

/** How the splash makes way for the screen underneath. */
enum class SplashExit {
    /** Home: the arrow makes its trip and the yellow becomes the logo tile. */
    IntoLogo,

    /** Welcome, on the same yellow: the arrow leaves and the screen fades in. */
    Depart,

    /** Anything else (a widget's route) and reduced motion: a short fade. */
    Fade,
}

/**
 * The animated splash. It starts as the same still picture as the phone's own launch screen (iOS
 * `UILaunchScreen`, Android `Theme.Reisje.Launch`), covers the wait for the stored favourites, and
 * then plays over the first screen, which is already there and loading its trains.
 */
@Stable
class SplashState(finished: Boolean) {
    var finished by mutableStateOf(finished)
        private set

    /** Home's logo tile, in the root. */
    internal var logo by mutableStateOf<Rect?>(null)
    internal var exit by mutableStateOf(SplashExit.Fade)
        private set
    /** Milliseconds into the animation ([SplashTimeline]). */
    internal var time by mutableFloatStateOf(0f)
        private set

    /** True while the yellow is behind the status bar, which then needs dark icons. */
    val coversStatusBar by derivedStateOf {
        !this.finished && (exit != SplashExit.IntoLogo || SplashTimeline.shrink(time) < 0.5f)
    }

    /** Plays the splash out. [exit] is asked for once the first screen has been laid out. */
    suspend fun play(reduceMotion: Boolean, exit: () -> SplashExit) {
        if (finished) return
        awaitSteadyFrames()
        val wanted = exit()
        this.exit = when {
            reduceMotion -> SplashExit.Fade
            wanted == SplashExit.IntoLogo && logo == null -> SplashExit.Fade
            else -> wanted
        }
        val duration = when (this.exit) {
            SplashExit.IntoLogo -> SplashTimeline.TRIP_MS
            SplashExit.Depart -> SplashTimeline.DEPART_MS
            SplashExit.Fade -> SplashTimeline.FADE_MS
        }
        // Not an Animatable: that keeps to the clock, so one slow frame would skip half the trip.
        // Here a slow frame holds the arrow for a moment, and it goes on from where it was.
        var last = withFrameNanos { it }
        while (time < duration) {
            val now = withFrameNanos { it }
            time = (time + ((now - last) / 1_000_000f).coerceAtMost(MAX_STEP_MS)).coerceAtMost(duration.toFloat())
            last = now
        }
        finished = true
    }

    /** The first screen's first frames are its slowest: they pass while the arrow still stands still. */
    private suspend fun awaitSteadyFrames() {
        val start = withFrameNanos { it }
        var last = start
        var steady = 0
        while (steady < STEADY_FRAMES && last - start < MAX_WAIT_MS * 1_000_000L) {
            val now = withFrameNanos { it }
            steady = if ((now - last) / 1_000_000f <= MAX_STEP_MS) steady + 1 else 0
            last = now
        }
    }

    private companion object {
        /** Two frames at 60 Hz. */
        const val MAX_STEP_MS = 34f
        const val STEADY_FRAMES = 3
        const val MAX_WAIT_MS = 400L
    }
}

/** Finished by default, so previews and the gallery don't wait for it. */
val LocalSplash = staticCompositionLocalOf { SplashState(finished = true) }

/** One splash per launch: not again when the activity is re-created (rotation, folding, dark mode). */
@Composable
fun rememberSplashState(): SplashState {
    var shown by rememberSaveable { mutableStateOf(false) }
    return remember { SplashState(finished = shown).also { shown = true } }
}

/**
 * Marks Home's logo tile, where the splash ends. The tile itself stays away until the yellow has
 * become it: otherwise it peeks out past the shrinking corner, and there are two logos.
 */
@Composable
fun Modifier.splashLogo(): Modifier {
    val splash = LocalSplash.current
    if (splash.finished) return this
    return onGloballyPositioned { splash.logo = Rect(it.positionInRoot(), it.size.toSize()) }
        .drawWithContent { if (splash.finished || splash.exit != SplashExit.IntoLogo) drawContent() }
}

/**
 * Draws the splash over the whole window, while it lasts. Everything moves in the draw phase only,
 * with plain shapes (no path clip, no alpha layer) to keep launch cheap. Decoration: it has no
 * semantics, so screen readers go straight to the screen underneath.
 */
@Composable
fun SplashOverlay(splash: SplashState, modifier: Modifier = Modifier) {
    if (splash.finished) return
    val path = remember { Path() }
    Canvas(modifier.fillMaxSize()) {
        val time = splash.time
        val startTile = SPLASH_TILE.toPx()
        val logo = splash.logo
        when {
            splash.exit == SplashExit.IntoLogo && logo != null -> {
                val field = SplashTimeline.field(time, size, logo)
                val corner = CornerRadius(SplashTimeline.cornerRadius(time, field))
                drawRoundRect(SplashYellow, field.topLeft, field.size, corner)
                drawTravellingArrow(time, field, SplashTimeline.arrowTile(time, startTile, logo), path)
            }
            else -> {
                val depart = splash.exit == SplashExit.Depart
                val alpha = if (depart) SplashTimeline.departAlpha(time) else 1f - time / SplashTimeline.FADE_MS
                drawRect(SplashYellow, alpha = alpha.coerceIn(0f, 1f))
                drawTravellingArrow(if (depart) time else 0f, Rect(Offset.Zero, size), startTile, path, alpha.coerceIn(0f, 1f))
            }
        }
    }
}

/**
 * The arrow on its way round [field]. It's drawn twice, one lap apart, so the one leaving on the
 * right and the one arriving from the left are the same movement. [tile] is the logo tile it's drawn on.
 * The field's corners needn't cut it: it crosses the edges halfway up, where they're straight.
 */
private fun DrawScope.drawTravellingArrow(ms: Float, field: Rect, tile: Float, path: Path, alpha: Float = 1f) {
    // One lap: far enough that only one of the two shows while the arrow is still.
    val lap = field.width + tile
    val lean = SplashTimeline.lean(ms) * tile
    val head = SplashTimeline.head(ms) * lap + lean
    val tail = SplashTimeline.tail(ms) * lap + lean
    clipRect(field.left, field.top, field.right, field.bottom) {
        drawArrow(field.center, tile, head, tail, path, alpha)
        drawArrow(field.center, tile, head - lap, tail - lap, path, alpha)
    }
}

/** The logo arrow (`ic_logo.xml`, on a 24 grid), with its head and tail moved apart when it's going fast. */
private fun DrawScope.drawArrow(center: Offset, tile: Float, headShift: Float, tailShift: Float, path: Path, alpha: Float) {
    val unit = tile / 24f
    val left = center.x - tile / 2f
    val top = center.y - tile / 2f
    val tipX = left + 18.66f * unit + headShift
    val barbX = left + 12.8f * unit + headShift
    // One path, so nothing shows double where the shaft meets the head while it fades.
    path.rewind()
    path.moveTo(left + 4.78f * unit + tailShift, center.y)
    path.lineTo(tipX, center.y)
    path.moveTo(barbX, top + 6.14f * unit)
    path.lineTo(tipX, center.y)
    path.lineTo(barbX, top + 17.86f * unit)
    drawPath(path, ReisjePalette.Ink, alpha, Stroke(2.91f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * The tile the still arrow is drawn on. Android 12+ shows a splash icon's middle two thirds at 192 dp;
 * the iOS `LaunchArrow` image is the same size, so the phone's launch screen and this one line up.
 */
private val SPLASH_TILE = 192.dp

/**
 * One step short of solid, which nobody can see. Under a solid full-screen colour the renderer may
 * skip the first screen, and its slow first drawing (text, shaders) would then hold up the animation
 * just as the yellow opens. This way it's drawn while the arrow still stands still.
 */
private val SplashYellow = ReisjePalette.Yellow.copy(alpha = 254f / 255f)
