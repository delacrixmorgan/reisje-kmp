package com.dontsaybojio.reisje.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.ui.motion.RoutePart
import com.dontsaybojio.reisje.ui.motion.routeShared
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.MinSize
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.Spacing

/** A white card (dark: surface) with radius 20 that holds rows. */
@Composable
fun ListCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(Shapes.card).background(ReisjeTheme.colors.surface),
        content = content,
    )
}

/**
 * Route's "Later" list: one card of [DepartureRow]s with dividers between them, none after the last.
 */
@Composable
fun DepartureList(trains: List<TrainUi>, modifier: Modifier = Modifier) {
    ListCard(modifier) {
        trains.forEachIndexed { i, train ->
            if (i > 0) Divider(inset = Spacing.s16)
            DepartureRow(train)
        }
    }
}

/**
 * "08:19 → 08:33 … 7 min / 14 min ride [SPR]" (DESIGN.md §5). At large text it becomes
 * "08:19 … 7 min / → 08:33 · 14 min [SPR]" so the minutes keep their place on the right.
 */
@Composable
fun DepartureRow(train: TrainUi, modifier: Modifier = Modifier) {
    val type = ReisjeTheme.type
    val colors = ReisjeTheme.colors
    val minutes = minutesText(train.minutesLeft)
    if (ReisjeTheme.isLargeText) {
        Column(
            modifier.fillMaxWidth().heightIn(min = MinSize.routeRow).padding(horizontal = Spacing.s16, vertical = Spacing.s10),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(train.departure.hhmm(), type.listTime, modifier = Modifier.weight(1f))
                Text(minutes, type.rowMinutes)
            }
            val arrival = train.arrival?.let { "→ ${it.hhmm()} · " } ?: ""
            RideInfo("$arrival${minutesText(train.rideMinutes)}", train.trainType, type.listDetail, color = colors.textSecondary)
        }
    } else {
        Row(
            modifier.fillMaxWidth().heightIn(min = MinSize.routeRow).padding(horizontal = Spacing.s16, vertical = Spacing.s6),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(timeRange(train, colors.textSecondary, type.ride), type.listTime)
                RideInfo(rideText(train.rideMinutes), train.trainType, type.listDetail, color = colors.textSecondary)
            }
            Spacer(Modifier.size(Spacing.s12))
            Text(minutes, type.rowMinutes)
        }
    }
}

/**
 * A saved favourite on Home's "Also saved" list (DESIGN.md §5): colour tile, name, route, next train,
 * and the minutes on the right. Reads as one sentence and taps through to Route. Without a [train],
 * [status] takes the train line ("No more trains tonight", "No connection").
 */
@Composable
fun SavedRouteRow(
    name: String?,
    from: String,
    to: String,
    color: FavouriteColor,
    train: TrainUi?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    status: String? = null,
    longPress: LongPress? = null,
) {
    val type = ReisjeTheme.type
    val colors = ReisjeTheme.colors
    val sentence = trainSentence(name, from, to, train).let { if (train == null && status != null) "$it $status." else it }
    Row(
        modifier
            .routeShared(RoutePart.Container)
            .fillMaxWidth()
            .heightIn(min = MinSize.savedRouteRow)
            .tapTarget(Shapes.card)
            .clip(Shapes.card)
            .background(colors.surface)
            .pressable(onClick, longPress)
            .clearAndSetSemantics {
                contentDescription = sentence
                role = Role.Button
                onClick { onClick(); true }
                longPress?.let { lp ->
                    onLongClick(lp.label) { lp.onLongPress(); true }
                    if (lp.actions.isNotEmpty()) customActions = lp.actions
                }
            }
            .padding(start = Spacing.s12, end = Spacing.s16, top = Spacing.s10, bottom = Spacing.s10),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FavouriteTile(color)
        Spacer(Modifier.size(Spacing.s12))
        val names: @Composable () -> Unit = {
            if (name != null) Text(name, type.caption.copy(fontWeight = type.meta.fontWeight), color = colors.textSecondary)
            Text(routeText(from, to), type.routeNameSmall, modifier = Modifier.routeShared(RoutePart.RouteText))
        }
        val trainLine: @Composable () -> Unit = {
            if (train != null) {
                RideInfo(
                    "${train.departure.hhmm()} · ${rideText(train.rideMinutes)}",
                    train.trainType,
                    type.meta,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 1.dp),
                )
            } else if (status != null) {
                Text(status, type.meta, color = colors.textSecondary, modifier = Modifier.padding(top = 1.dp))
            }
        }
        val minutes: @Composable () -> Unit = {
            if (train != null) {
                Spacer(Modifier.size(Spacing.s12))
                Text(minutesText(train.minutesLeft), type.savedMinutes)
            }
        }
        if (ReisjeTheme.isLargeText) {
            // Minutes share the top line with the name, so the train line below gets the full width.
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { names() }
                    minutes()
                }
                trainLine()
            }
        } else {
            Column(Modifier.weight(1f)) {
                names()
                trainLine()
            }
            minutes()
        }
    }
}
