package com.dontsaybojio.reisje.ui.widget

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dontsaybojio.reisje.domain.Amsterdam
import com.dontsaybojio.reisje.domain.WidgetContent
import com.dontsaybojio.reisje.domain.WidgetCountdown
import com.dontsaybojio.reisje.domain.WidgetTrain
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.state_no_more_trains
import com.dontsaybojio.reisje.resources.widget_first_train
import com.dontsaybojio.reisje.resources.widget_in
import com.dontsaybojio.reisje.resources.widget_no_times
import com.dontsaybojio.reisje.resources.widget_open_to_update
import com.dontsaybojio.reisje.resources.widget_then
import com.dontsaybojio.reisje.resources.widget_then_min
import com.dontsaybojio.reisje.ui.components.CountdownNumber
import com.dontsaybojio.reisje.ui.components.CountdownSize
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.components.TrainTypeChip
import com.dontsaybojio.reisje.ui.components.hhmm
import com.dontsaybojio.reisje.ui.components.minutesText
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.LocalContentColor
import com.dontsaybojio.reisje.ui.theme.ReisjePalette
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.WidgetColors
import com.dontsaybojio.reisje.ui.theme.widgetColors
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * The widgets as the app draws them, for Add a widget's live preview (DESIGN.md §8). The home-screen
 * widgets themselves are Glance (androidApp) and SwiftUI (iosApp) copies of these layouts, fed by the
 * same [WidgetContent].
 */
data class WidgetRouteUi(val from: String, val to: String, val color: FavouriteColor)

/** Small, 170 × 170: route top left, countdown right, "08:14 [IC] … then 7, 11" along the bottom. */
@Composable
fun SmallWidget(route: WidgetRouteUi, content: WidgetContent, modifier: Modifier = Modifier, dark: Boolean = ReisjeTheme.colors.isDark) {
    val c = route.color.widgetColors(dark)
    WidgetFrame(c, modifier.size(170.dp)) {
        RouteLines(route, c)
        Spacer(Modifier.weight(1f))
        when (content) {
            is WidgetContent.Trains -> {
                CountdownNumber(content.next.minutesLeft, CountdownSize.Widget, Modifier.align(Alignment.End), color = c.number)
                // The first that fits, as the iOS widget does: "08:14 [IC] then 7, 11", one number,
                // without the chip, then the time and chip only (DESIGN.md §8).
                val then = WidgetCountdown.thenMinutes(content.later)
                val first = then.take(1)
                FirstThatFits(
                    listOf(then to true, first to true, then to false, first to false, emptyList<Int>() to true).distinct(),
                ) { (minutes, chip), fill -> BottomRow(content.next, minutes, chip, route.color, c, dark, fill) }
            }
            else -> Message(content, c)
        }
    }
}

/** Medium, 364 × 170: the small layout on the left, the next three trains in a panel on the right. */
@Composable
fun MediumWidget(route: WidgetRouteUi, content: WidgetContent, modifier: Modifier = Modifier, dark: Boolean = ReisjeTheme.colors.isDark) {
    val c = route.color.widgetColors(dark)
    WidgetFrame(c, modifier.width(364.dp).height(170.dp)) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.width(134.dp).fillMaxHeight()) {
                RouteLines(route, c)
                when (content) {
                    is WidgetContent.Trains -> {
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) { TimeAndChip(content.next, route.color, c, dark) }
                        Spacer(Modifier.weight(1f))
                        CountdownNumber(content.next.minutesLeft, CountdownSize.Widget, Modifier.align(Alignment.End), color = c.number)
                    }
                    else -> {
                        Spacer(Modifier.weight(1f))
                        Message(content, c)
                    }
                }
            }
            if (content is WidgetContent.Trains && content.later.isNotEmpty()) {
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(Shapes.innerPanel).background(c.panel).padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    content.later.forEach { train ->
                        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Text(train.time(), ReisjeTheme.type.listTime.copy(fontSize = 17.sp), color = c.text, maxLines = 1)
                            Spacer(Modifier.width(8.dp))
                            TrainTypeChip(train.trainType, on = if (dark) null else route.color)
                            Spacer(Modifier.weight(1f).width(8.dp))
                            Text(minutesText(train.minutesLeft), ReisjeTheme.type.rowMinutes, color = c.text, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/**
 * The iOS Lock Screen with the circular and rectangular widgets under the clock. iOS tints these
 * itself, so they're white on the wallpaper; the favourite colour lives on the Home Screen.
 */
@Composable
fun LockScreenWidgets(route: WidgetRouteUi, content: WidgetContent, now: Instant, modifier: Modifier = Modifier) {
    val local = now.toLocalDateTime(Amsterdam).time
    val clock = "${local.hour}:${local.minute.toString().padStart(2, '0')}"
    val white = Color.White
    FixedTextScale {
        Column(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(ReisjePalette.Blue, ReisjePalette.Ink)))
                .padding(vertical = 18.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(clock, ReisjeTheme.type.countdownWidget.copy(fontSize = 72.sp, lineHeight = 76.sp), color = white, maxLines = 1)
            Spacer(Modifier.size(8.dp))
            CompositionLocalProvider(LocalContentColor provides white) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularLockWidget(content)
                    RectangularLockWidget(route, content)
                }
            }
        }
    }
}

@Composable
private fun CircularLockWidget(content: WidgetContent) {
    val train = (content as? WidgetContent.Trains)?.next
    val progress = train?.let { WidgetCountdown.ringProgress(it.minutesLeft) } ?: 0f
    Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(3.dp)) {
            val stroke = 6.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawCircle(Color.White.copy(alpha = 0.28f), radius = size.minDimension / 2, style = Stroke(stroke))
            drawArc(Color.White, -90f, 360f * progress, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            when {
                train == null -> Text("–", ReisjeTheme.type.rowMinutes)
                train.minutesLeft <= 0 || train.minutesLeft >= 60 -> Text(minutesText(train.minutesLeft), ReisjeTheme.type.caption, maxLines = 1)
                else -> {
                    Text("${train.minutesLeft}", ReisjeTheme.type.savedMinutes.copy(fontSize = 24.sp, lineHeight = 24.sp))
                    Text("min", ReisjeTheme.type.caption.copy(lineHeight = 14.sp))
                }
            }
        }
    }
}

@Composable
private fun RectangularLockWidget(route: WidgetRouteUi, content: WidgetContent) {
    Column(
        Modifier.width(170.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.16f)).padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text("→ ${route.to}", ReisjeTheme.type.caption.copy(fontSize = 14.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        when (content) {
            is WidgetContent.Trains -> {
                val next = content.next
                Text(
                    "${next.time()} · ${if (next.minutesLeft <= 0) minutesText(0) else stringResource(Res.string.widget_in, minutesText(next.minutesLeft))}",
                    ReisjeTheme.type.rowTime,
                    maxLines = 1,
                )
                val then = content.later.map { it.minutesLeft }.filter { it in 1..59 }.take(2)
                if (then.isNotEmpty()) {
                    Text(stringResource(Res.string.widget_then_min, then.joinToString(", ")), ReisjeTheme.type.meta, maxLines = 1)
                }
            }
            is WidgetContent.FirstTomorrow -> {
                Text(stringResource(Res.string.state_no_more_trains), ReisjeTheme.type.meta, maxLines = 1)
                Text(stringResource(Res.string.widget_first_train, content.train.time()), ReisjeTheme.type.meta, maxLines = 1)
            }
            WidgetContent.NoTimes -> Text(stringResource(Res.string.widget_no_times), ReisjeTheme.type.meta, maxLines = 1)
        }
    }
}

@Composable
private fun WidgetFrame(c: WidgetColors, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    FixedTextScale {
        CompositionLocalProvider(LocalContentColor provides c.text) {
            Column(modifier.clip(Shapes.widget).background(c.background).padding(16.dp), content = content)
        }
    }
}

/**
 * The preview is a picture of a widget at its real size, so its text doesn't grow with the app's
 * text size (that would clip it). The home-screen widgets follow the system's own widget rules.
 */
@Composable
private fun FixedTextScale(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f), content = content)
}

/** "Zaandam" / "→ Amsterdam C.": two lines; on-colour in light, quieter grey in dark (`15-dark-mode.png`). */
@Composable
private fun RouteLines(route: WidgetRouteUi, c: WidgetColors) {
    val style = ReisjeTheme.type.routeNameSmall.copy(fontSize = 15.sp, lineHeight = 19.sp)
    Text(route.from, style, color = c.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text("→ ${route.to}", style, color = c.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** "08:14 [IC] … then 7, 11" on one line; [FirstThatFits] picks how much of it. */
@Composable
private fun BottomRow(train: WidgetTrain, then: List<Int>, chip: Boolean, color: FavouriteColor, c: WidgetColors, dark: Boolean, fill: Boolean) {
    Row(if (fill) Modifier.fillMaxWidth() else Modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(train.time(), ReisjeTheme.type.rowTime, color = c.text, maxLines = 1)
        if (chip) {
            Spacer(Modifier.width(6.dp))
            TrainTypeChip(train.trainType, on = if (dark) null else color)
        }
        if (then.isNotEmpty()) {
            Spacer(if (fill) Modifier.weight(1f).width(6.dp) else Modifier.width(6.dp))
            Text(stringResource(Res.string.widget_then, then.joinToString(", ")), ReisjeTheme.type.meta, color = c.secondaryText, maxLines = 1)
        }
    }
}

/**
 * Lays out the first of [options] whose natural width fits, stretched to the full width with its
 * last part pushed right (like SwiftUI's ViewThatFits). Falls back to the last option.
 */
@Composable
private fun <T> FirstThatFits(options: List<T>, content: @Composable (option: T, fill: Boolean) -> Unit) {
    SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
        val loose = constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
        var chosen = options.last()
        for ((i, option) in options.withIndex()) {
            val width = subcompose("measure-$i") { content(option, false) }.single().measure(loose).width
            if (width <= constraints.maxWidth) {
                chosen = option
                break
            }
        }
        val placeable = subcompose("place") { content(chosen, true) }.single().measure(constraints.copy(minWidth = 0))
        layout(constraints.maxWidth, placeable.height) { placeable.place(0, 0) }
    }
}

@Composable
private fun TimeAndChip(train: WidgetTrain, color: FavouriteColor, c: WidgetColors, dark: Boolean) {
    Text(train.time(), ReisjeTheme.type.rowTime, color = c.text, maxLines = 1)
    Spacer(Modifier.width(6.dp))
    TrainTypeChip(train.trainType, on = if (dark) null else color)
}

@Composable
private fun Message(content: WidgetContent, c: WidgetColors) {
    val (title, body) = when (content) {
        is WidgetContent.FirstTomorrow ->
            stringResource(Res.string.state_no_more_trains) to stringResource(Res.string.widget_first_train, content.train.time())
        else -> stringResource(Res.string.widget_no_times) to stringResource(Res.string.widget_open_to_update)
    }
    Text(title, ReisjeTheme.type.rowTime, color = c.text)
    Text(body, ReisjeTheme.type.meta, color = c.secondaryText)
}

internal fun WidgetTrain.time(): String = departure.toLocalDateTime(Amsterdam).time.hhmm()
