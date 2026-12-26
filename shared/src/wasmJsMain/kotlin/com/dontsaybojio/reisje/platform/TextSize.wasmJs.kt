package com.dontsaybojio.reisje.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import kotlinx.browser.document
import org.w3c.dom.HTMLElement

/** What browsers use when nothing is changed, in CSS pixels. */
private const val USUAL_TEXT_PX = 16f

/** As far as the layouts have been checked; phones go up to about 3 too. */
private val TextScales = 0.85f..3f

@Composable
actual fun ProvideTextSize(content: @Composable () -> Unit) {
    val ruler = remember { textRuler() }
    var scale by remember { mutableFloatStateOf(textScale(ruler)) }
    DisposableEffect(ruler) {
        val stop = onResize(ruler) { scale = textScale(ruler) }
        onDispose {
            stop()
            ruler.remove()
        }
    }
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * scale), content = content)
}

/** An element nobody sees, one line of the browser's standard text wide. */
internal fun textRuler(): HTMLElement = (document.createElement("div") as HTMLElement).also {
    it.setAttribute("aria-hidden", "true")
    it.style.cssText = "position:absolute;visibility:hidden;width:1rem;height:0"
    document.body?.appendChild(it)
}

internal fun textScale(ruler: HTMLElement): Float = textScaleFor(ruler.getBoundingClientRect().width.toFloat())

internal fun textScaleFor(px: Float): Float = if (px > 0f) (px / USUAL_TEXT_PX).coerceIn(TextScales) else 1f

/** Returns what stops it. */
private fun onResize(element: HTMLElement, onChange: () -> Unit): () -> Unit = js(
    """{
    const observer = new ResizeObserver(() => onChange());
    observer.observe(element);
    return () => observer.disconnect();
    }""",
)
