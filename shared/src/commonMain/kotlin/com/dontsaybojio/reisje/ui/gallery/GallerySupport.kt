package com.dontsaybojio.reisje.ui.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.dontsaybojio.reisje.ui.components.SectionHeader
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.components.TextPill
import com.dontsaybojio.reisje.ui.components.TextPillStyle
import com.dontsaybojio.reisje.ui.components.TrainUi
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Spacing
import kotlinx.datetime.LocalTime

/*
 * Debug-only gallery support. Labels in the gallery are developer-facing and stay in English in code;
 * every string the components themselves show comes from composeResources.
 */

/** Gallery overrides. Null means "follow the phone". */
@Immutable
data class GallerySettings(val dark: Boolean? = null, val fontScale: Float? = null)

/**
 * Applies [settings] on top of the system. A forced font scale is linear (the plain `Density`), so on
 * Android 14+ it is a little harsher than the system's own nonlinear scaling: a worst case.
 */
@Composable
fun GalleryFrame(settings: GallerySettings, content: @Composable () -> Unit) {
    val system = ReisjeTheme.colors.isDark
    val density = LocalDensity.current
    ReisjeTheme(darkTheme = settings.dark ?: system) {
        val scale = settings.fontScale
        if (scale == null) {
            content()
        } else {
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale), content = content)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GalleryControls(settings: GallerySettings, onChange: (GallerySettings) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8), verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
            Choice("System", settings.dark == null) { onChange(settings.copy(dark = null)) }
            Choice("Light", settings.dark == false) { onChange(settings.copy(dark = false)) }
            Choice("Dark", settings.dark == true) { onChange(settings.copy(dark = true)) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8), verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
            Choice("Text: system", settings.fontScale == null) { onChange(settings.copy(fontScale = null)) }
            listOf(1f, 1.3f, 1.5f, 2f).forEach { s ->
                Choice(if (s == 2f) "2× largest" else "$s×", settings.fontScale == s) { onChange(settings.copy(fontScale = s)) }
            }
        }
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    TextPill(label, onClick, style = if (selected) TextPillStyle.Primary else TextPillStyle.Surface)
}

@Composable
internal fun GallerySection(title: String, note: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.screen, vertical = Spacing.s12),
        verticalArrangement = Arrangement.spacedBy(Spacing.s12),
    ) {
        SectionHeader(title)
        if (note != null) Caption(note, Modifier.padding(horizontal = Spacing.s4))
        content()
    }
}

/** Lets a child ignore its parent's horizontal padding of [by], for full-bleed pieces like the route header. */
internal fun Modifier.bleed(by: Dp): Modifier = layout { measurable, constraints ->
    val extra = (by * 2).roundToPx()
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra))
    layout(placeable.width - extra, placeable.height) { placeable.place(-by.roundToPx(), 0) }
}

@Composable
internal fun Caption(text: String, modifier: Modifier = Modifier) {
    Text(text, ReisjeTheme.type.meta, color = ReisjeTheme.colors.textSecondary, modifier = modifier)
}

/** The times and routes from `06-home.png` and `07a-route.png`. */
internal object Sample {
    private fun t(h: Int, m: Int) = LocalTime(h, m)

    val hero = TrainUi(t(8, 14), t(8, 25), 11, "IC", 2)
    val heroNext = listOf(
        TrainUi(t(8, 19), t(8, 33), 14, "SPR", 7),
        TrainUi(t(8, 23), t(8, 34), 11, "IC", 11),
        TrainUi(t(8, 29), t(8, 43), 14, "SPR", 17),
    )
    val later = heroNext + listOf(
        TrainUi(t(8, 33), t(8, 44), 11, "IC", 21),
        TrainUi(t(8, 38), t(8, 49), 11, "IC", 26),
        TrainUi(t(8, 44), t(8, 58), 14, "SPR", 32),
    )
    val home = TrainUi(t(8, 18), t(8, 29), 11, "IC", 6)
    val airport = TrainUi(t(8, 25), t(8, 42), 17, "SPR", 13)
}
