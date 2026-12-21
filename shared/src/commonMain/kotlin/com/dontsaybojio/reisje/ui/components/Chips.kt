package com.dontsaybojio.reisje.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes

/**
 * Train type ("IC", "SPR"): an outline chip, identical for every type, never filled and never
 * colour-coded. Pass [on] when it sits on a favourite colour; otherwise it uses the theme's chip colours.
 */
@Composable
fun TrainTypeChip(type: String, modifier: Modifier = Modifier, on: FavouriteColor? = null) {
    val colors = ReisjeTheme.colors
    val line = on?.chipLine ?: colors.chipLine
    val text = on?.onColor ?: colors.chipText
    // Padding in sp so the outline keeps clear of the letters at large text sizes.
    val (padH, padV) = with(LocalDensity.current) { 5.sp.toDp() to 1.sp.toDp() }
    Box(
        modifier
            .border(1.dp, line, Shapes.chip)
            .padding(horizontal = padH, vertical = padV),
        contentAlignment = Alignment.Center,
    ) {
        Text(type, ReisjeTheme.type.chip, color = text, maxLines = 1)
    }
}

/** The favourite's name on its own colour ("To work"): white @ 20% background, on-colour text. */
@Composable
fun NameChip(name: String, on: FavouriteColor, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(CircleShape)
            .background(on.tint)
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(name, ReisjeTheme.type.caption, color = on.onColor)
    }
}

/** A small yellow label: "Estimated", "Big countdown". */
@Composable
fun Badge(text: String, modifier: Modifier = Modifier) {
    val colors = ReisjeTheme.colors
    Box(
        modifier
            .clip(CircleShape)
            .background(colors.action)
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(text, ReisjeTheme.type.caption, color = colors.onAction)
    }
}

/** A quiet tag on a white card, e.g. "Nearest" next to a location-filled station. */
@Composable
fun Tag(text: String, modifier: Modifier = Modifier) {
    val colors = ReisjeTheme.colors
    Box(
        modifier
            .clip(CircleShape)
            .background(colors.background)
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(text, ReisjeTheme.type.caption, color = colors.textSecondary)
    }
}
