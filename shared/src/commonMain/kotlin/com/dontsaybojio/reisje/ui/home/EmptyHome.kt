package com.dontsaybojio.reisje.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.platform.DataSafety
import com.dontsaybojio.reisje.platform.currentPlatform
import com.dontsaybojio.reisje.platform.dataSafety
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.empty_home_tip_expires
import com.dontsaybojio.reisje.resources.empty_home_tip_in_browser
import com.dontsaybojio.reisje.ui.theme.windowLayout
import com.dontsaybojio.reisje.resources.action_add_first_route
import com.dontsaybojio.reisje.resources.empty_home_body
import com.dontsaybojio.reisje.resources.empty_home_tip_colours
import com.dontsaybojio.reisje.resources.empty_home_tip_way_back
import com.dontsaybojio.reisje.resources.empty_home_tip_widget
import com.dontsaybojio.reisje.resources.empty_home_tips_title
import com.dontsaybojio.reisje.resources.empty_home_title
import com.dontsaybojio.reisje.ui.components.FavouriteTile
import com.dontsaybojio.reisje.ui.components.PillButton
import com.dontsaybojio.reisje.ui.components.ReisjeIcon
import com.dontsaybojio.reisje.ui.components.SectionHeader
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Home with no favourites (`03-empty-home.png`): a route-line picture, "No routes yet", "Add your
 * first route", and three tips. The app bar sits above it; Edit and the floating button are hidden.
 */
@Composable
internal fun EmptyHome(onNewFavourite: () -> Unit) {
    Column(Modifier.padding(horizontal = Spacing.screen)) {
        EmptyHomeCard(onNewFavourite)
        Spacer(Modifier.size(Spacing.s24))
        EmptyHomeTips()
    }
}

/** The picture, "No routes yet" and the button. Tighter in a low window, so the button stays in view. */
@Composable
internal fun EmptyHomeCard(onNewFavourite: () -> Unit) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    val short = ReisjeTheme.windowLayout.short
    Column(
        Modifier
            .fillMaxWidth()
            .clip(Shapes.mainCard)
            .background(colors.surface)
            .padding(horizontal = Spacing.s24, vertical = if (short) Spacing.s20 else Spacing.s28),
    ) {
        RouteLinePicture(Modifier.fillMaxWidth().padding(horizontal = Spacing.s8, vertical = if (short) 0.dp else Spacing.s16))
        Spacer(Modifier.size(if (short) Spacing.s16 else Spacing.s28))
        Text(stringResource(Res.string.empty_home_title), type.titleL, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.size(Spacing.s8))
        Text(stringResource(Res.string.empty_home_body), type.body, color = colors.textBody)
        Spacer(Modifier.size(if (short) Spacing.s16 else Spacing.s24))
        PillButton(stringResource(Res.string.action_add_first_route), onNewFavourite, Modifier.fillMaxWidth(), icon = ReisjeIcon.Plus)
    }
}

/** The tips (three; the web has no widgets, and says how long routes stay there instead): under the card, or beside it in a wide window. */
@Composable
internal fun EmptyHomeTips(modifier: Modifier = Modifier) {
    Column(modifier) {
        SectionHeader(stringResource(Res.string.empty_home_tips_title))
        Spacer(Modifier.size(Spacing.s12))
        Column(Modifier.padding(horizontal = Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s12)) {
            Tip(FavouriteColor.Blue, stringResource(Res.string.empty_home_tip_colours))
            Tip(FavouriteColor.Orange, stringResource(Res.string.empty_home_tip_way_back))
            if (currentPlatform.hasWidgets) Tip(FavouriteColor.Green, stringResource(Res.string.empty_home_tip_widget))
            when (remember { dataSafety() }) {
                DataSafety.Safe -> {}
                DataSafety.InBrowser -> Tip(FavouriteColor.Green, stringResource(Res.string.empty_home_tip_in_browser))
                DataSafety.Expires -> Tip(FavouriteColor.Green, stringResource(Res.string.empty_home_tip_expires))
            }
        }
    }
}

/** A coloured dot, centred on the first line of [text]. The dot is decoration: colour carries no meaning here. */
@Composable
private fun Tip(color: FavouriteColor, text: String) {
    val style = ReisjeTheme.type.bodySmall
    val firstLine = with(LocalDensity.current) { style.lineHeight.toDp() }
    Row {
        Box(Modifier.height(firstLine), contentAlignment = Alignment.Center) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(color.outline(ReisjeTheme.colors.isDark)))
        }
        Spacer(Modifier.size(Spacing.s14))
        Text(text, style, color = ReisjeTheme.colors.textBody, modifier = Modifier.weight(1f))
    }
}

/** An empty ring, a dashed line through a train tile, and a dot: a route waiting to be added. */
@Composable
private fun RouteLinePicture(modifier: Modifier = Modifier) {
    val colors = ReisjeTheme.colors
    val line = FavouriteColor.Blue.outline(colors.isDark)
    Row(modifier.clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(22.dp).border(4.dp, colors.textPrimary, CircleShape))
        DashedLine(line, Modifier.weight(1f).height(6.dp))
        FavouriteTile(FavouriteColor.Blue, size = 56.dp)
        DashedLine(line, Modifier.weight(1f).height(6.dp))
        Box(Modifier.size(22.dp).clip(CircleShape).background(line))
    }
}

@Composable
private fun DashedLine(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val dash = 12.dp.toPx()
        val gap = 8.dp.toPx()
        // Centre the dash pattern so both ends look the same.
        val period = dash + gap
        val count = ((size.width + gap) / period).toInt().coerceAtLeast(1)
        val used = count * period - gap
        val start = (size.width - used) / 2
        drawLine(
            color = color,
            start = Offset(start, size.height / 2),
            end = Offset(start + used, size.height / 2),
            strokeWidth = size.height,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, gap)),
        )
    }
}
