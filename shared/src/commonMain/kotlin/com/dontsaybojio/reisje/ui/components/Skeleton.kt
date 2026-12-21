package com.dontsaybojio.reisje.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.a11y_loading
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.MinSize
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * The main card while times load (`13-home-states.png`): its shape in the favourite colour with
 * white @ 25% bars, so the layout doesn't jump when times arrive. Static, so nothing moves with
 * reduced motion.
 */
@Composable
fun CountdownHeroSkeleton(color: FavouriteColor, modifier: Modifier = Modifier) {
    val loading = stringResource(Res.string.a11y_loading)
    val bar = color.skeleton
    Column(
        modifier
            .fillMaxWidth()
            .clip(Shapes.mainCard)
            .background(color.fill)
            .clearAndSetSemantics { contentDescription = loading }
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp),
    ) {
        Bar(bar, CircleShape, width = 80.dp, height = 23.dp)
        Spacer(Modifier.size(Spacing.s8))
        Bar(bar, CircleShape, height = 18.dp, fraction = 0.68f)
        Spacer(Modifier.size(Spacing.s12))
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            Bar(bar, Shapes.innerPanel, width = 132.dp, height = 92.dp)
        }
        Spacer(Modifier.size(Spacing.s14))
        Bar(bar, Shapes.innerPanel, height = 128.dp)
    }
}

/** A saved-route row while times load: colour tile, then `separator` bars. */
@Composable
fun SavedRouteRowSkeleton(color: FavouriteColor, modifier: Modifier = Modifier) {
    val colors = ReisjeTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = MinSize.savedRouteRow)
            .clip(Shapes.card)
            .background(colors.surface)
            .clearAndSetSemantics { }
            .padding(start = Spacing.s12, end = Spacing.s16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(Shapes.favouriteTile).background(color.fill))
        Spacer(Modifier.size(Spacing.s12))
        Bar(colors.separator, CircleShape, height = 16.dp, modifier = Modifier.weight(1f))
        Spacer(Modifier.size(Spacing.s16))
        Bar(colors.separator, CircleShape, width = 48.dp, height = 16.dp)
    }
}

/** Route's "Later" list while times load: a few rows of `separator` bars. */
@Composable
fun DepartureListSkeleton(modifier: Modifier = Modifier, rows: Int = 4) {
    val colors = ReisjeTheme.colors
    ListCard(modifier.clearAndSetSemantics { }) {
        repeat(rows) { i ->
            if (i > 0) Divider(inset = Spacing.s16)
            Row(
                Modifier.fillMaxWidth().heightIn(min = MinSize.routeRow).padding(horizontal = Spacing.s16, vertical = Spacing.s10),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Bar(colors.separator, CircleShape, width = 110.dp, height = 16.dp)
                    Spacer(Modifier.size(Spacing.s8))
                    Bar(colors.separator, CircleShape, width = 80.dp, height = 12.dp)
                }
                Bar(colors.separator, CircleShape, width = 48.dp, height = 16.dp)
            }
        }
    }
}

@Composable
private fun Bar(
    color: Color,
    shape: Shape,
    height: Dp,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    fraction: Float = 1f,
) {
    Box(
        modifier
            .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth(fraction))
            .height(height)
            .clip(shape)
            .background(color),
    )
}
