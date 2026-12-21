package com.dontsaybojio.reisje.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.a11y_route
import com.dontsaybojio.reisje.resources.on_top_all_day
import com.dontsaybojio.reisje.resources.on_top_range
import com.dontsaybojio.reisje.resources.state_leaving
import com.dontsaybojio.reisje.resources.state_may_have_changed
import com.dontsaybojio.reisje.resources.state_next_up
import com.dontsaybojio.reisje.resources.cd_back
import com.dontsaybojio.reisje.resources.cd_more
import com.dontsaybojio.reisje.resources.cd_reverse
import com.dontsaybojio.reisje.resources.countdown_now
import com.dontsaybojio.reisje.resources.hours_unit
import com.dontsaybojio.reisje.resources.minutes_unit
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.LocalContentColor
import com.dontsaybojio.reisje.ui.theme.MinSize
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.Spacing
import com.dontsaybojio.reisje.ui.theme.capped
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.max
import kotlin.math.roundToInt

enum class CountdownSize { XL, L, Widget }

/**
 * The big countdown: "2 min", "1 h 2 min", or "Now" at 0. Follows the system text size up to 1.25×,
 * then stops. Changes crossfade in about 200 ms, unless the system asks for reduced motion.
 */
@Composable
fun CountdownNumber(
    minutes: Int,
    size: CountdownSize,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
) {
    val type = ReisjeTheme.type
    val number = when (size) {
        CountdownSize.XL -> type.countdownXL
        CountdownSize.L -> type.countdownL
        CountdownSize.Widget -> type.countdownWidget
    }.capped()
    val unit = when (size) {
        CountdownSize.XL -> type.countdownUnitXL
        CountdownSize.L -> type.countdownUnitL
        CountdownSize.Widget -> type.countdownUnitWidget
    }.capped()

    if (ReisjeTheme.reduceMotion) {
        CountdownParts(minutes, number, unit, color, modifier)
    } else {
        AnimatedContent(
            targetState = minutes,
            modifier = modifier,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
            contentAlignment = Alignment.BottomEnd,
            label = "countdown",
        ) { value -> CountdownParts(value, number, unit, color) }
    }
}

@Composable
private fun CountdownParts(minutes: Int, number: TextStyle, unit: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val parts: List<Pair<String, String?>> = when {
        minutes <= 0 -> listOf(stringResource(Res.string.countdown_now) to null)
        minutes < 60 -> listOf("$minutes" to pluralStringResource(Res.plurals.minutes_unit, minutes))
        else -> listOf(
            "${minutes / 60}" to stringResource(Res.string.hours_unit),
            "${minutes % 60}" to pluralStringResource(Res.plurals.minutes_unit, minutes % 60),
        )
    }
    Row(modifier.trimToFigures(number.fontSize)) {
        parts.forEachIndexed { i, (value, label) ->
            if (i > 0) Spacer(Modifier.size(Spacing.s10))
            Text(value, number, color = color, modifier = Modifier.alignByBaseline(), maxLines = 1)
            if (label != null) {
                Spacer(Modifier.size(Spacing.s4))
                Text(label, unit, color = color, modifier = Modifier.alignByBaseline(), maxLines = 1)
            }
        }
    }
}

/** Figtree's figures are 0.713 em tall (cap height 0.70); a little room for overshoot. */
private const val FIGURE_HEIGHT = 0.72f

/**
 * Shrinks the countdown's box to its figures, from cap top to baseline, so spacing around it is
 * the same on both platforms. A 104 sp line box otherwise carries about 26 dp of empty ascender
 * space above the digits. Drawing isn't clipped.
 */
private fun Modifier.trimToFigures(fontSize: TextUnit): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val baseline = placeable[LastBaseline]
    if (baseline == AlignmentLine.Unspecified) {
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    } else {
        val figure = (fontSize.toPx() * FIGURE_HEIGHT).roundToInt()
        layout(placeable.width, figure, mapOf(FirstBaseline to figure, LastBaseline to figure)) {
            placeable.place(0, figure - baseline)
        }
    }
}

/** "11 min ride [IC]": ride time, then the train-type chip. Wraps the chip under the text when narrow. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RideInfo(
    text: String,
    trainType: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    on: FavouriteColor? = null,
) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s6),
        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style, color = color)
        TrainTypeChip(trainType, on = on)
    }
}

/**
 * Lays out the time column ([start]) and the countdown ([end]) side by side, sharing a baseline, with
 * the countdown right-aligned. Stacks them (countdown below, still right-aligned) when [stack] is set
 * or when the time column wouldn't fit next to the countdown without wrapping. With [wrapStart], the
 * start column may wrap instead ("First train / tomorrow · 14 min / ride" beside "05:58"), and only
 * stacks when its longest word doesn't fit.
 */
@Composable
internal fun HeroLayout(
    stack: Boolean,
    modifier: Modifier = Modifier,
    gap: Dp = Spacing.s12,
    wrapStart: Boolean = false,
    start: @Composable () -> Unit,
    end: @Composable () -> Unit,
) {
    Layout(contents = listOf(start, end), modifier = modifier) { (startM, endM), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val width = constraints.maxWidth
        val endP = endM.first().measure(loose)
        val gapPx = gap.roundToPx()
        val room = width - endP.width - gapPx
        val needed = if (wrapStart) startM.first().minIntrinsicWidth(Constraints.Infinity) else startM.first().maxIntrinsicWidth(Constraints.Infinity)
        val fits = !stack && room > 0 && needed <= room

        if (fits) {
            val startP = startM.first().measure(loose.copy(maxWidth = room))
            val sb = startP[LastBaseline]
            val eb = endP[LastBaseline]
            val (startY, endY) = if (sb != AlignmentLine.Unspecified && eb != AlignmentLine.Unspecified) {
                val baseline = max(sb, eb)
                (baseline - sb) to (baseline - eb)
            } else {
                val h = max(startP.height, endP.height)
                (h - startP.height) to (h - endP.height)
            }
            val height = max(startY + startP.height, endY + endP.height)
            layout(width, height) {
                startP.place(0, startY)
                endP.place(width - endP.width, endY)
            }
        } else {
            val startP = startM.first().measure(loose)
            val top = startP.height + Spacing.s20.roundToPx()
            layout(width, top + endP.height) {
                startP.place(0, 0)
                endP.place(width - endP.width, top)
            }
        }
    }
}

/**
 * Home's main card (DESIGN.md §5): the top favourite, its next train with the big countdown on the
 * right, and the next trains in an inner panel. The whole card taps through to Route and reads as one
 * sentence. [badge] sits top right, e.g. "Estimated" while offline or "On top 16:00–20:00".
 *
 * States (`13-home-states.png`): at 0 minutes the countdown reads "Now", the ride line says
 * "Leaving" and the panel shows only the train after it, "next up". When [estimated] (the last
 * refresh failed), the ride line says "may have changed" and the panel is left out.
 */
@Composable
fun CountdownHero(
    name: String?,
    from: String,
    to: String,
    color: FavouriteColor,
    train: TrainUi,
    nextTrains: List<TrainUi>,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    estimated: Boolean = false,
    badge: (@Composable () -> Unit)? = null,
    longPress: LongPress? = null,
) {
    val type = ReisjeTheme.type
    val large = ReisjeTheme.isLargeText
    val leaving = train.minutesLeft <= 0
    val sentence = trainSentence(name, from, to, train)
    val showPanel = !estimated && nextTrains.isNotEmpty()
    HeroCard(color, sentence, modifier, onClick, live = leaving, bottomPadding = if (showPanel) 12.dp else 20.dp, longPress = longPress) {
        HeroTitle(name, from, to, color, badge)
        Spacer(Modifier.size(Spacing.s14))
        HeroLayout(
            stack = large,
            modifier = Modifier.fillMaxWidth(),
            start = {
                Column {
                    Text(train.departure.hhmm(), type.heroTime)
                    RideInfo(rideLine(train, leaving, estimated), train.trainType, type.ride, on = color)
                }
            },
            end = { CountdownNumber(train.minutesLeft, CountdownSize.XL) },
        )
        if (showPanel) {
            Spacer(Modifier.size(Spacing.s20))
            if (leaving) {
                NextUpPanel(nextTrains.first())
            } else {
                NextTrainsPanel(if (large) nextTrains.take(2) else nextTrains.take(3), color)
            }
        }
    }
}

/** "11 min ride", "Leaving" at 0 minutes, or "may have changed" while the times are estimated. */
@Composable
private fun rideLine(train: TrainUi, leaving: Boolean, estimated: Boolean): String = when {
    leaving -> stringResource(Res.string.state_leaving)
    estimated -> stringResource(Res.string.state_may_have_changed)
    else -> rideText(train.rideMinutes)
}

/** A message in place of the next train, on Home's main card or in Route's header. */
@Immutable
data class HeroMessage(
    /** "No more trains tonight", "No connection". */
    val title: String,
    /** "First train tomorrow · 14 min ride"; left of [time] when there is one. */
    val body: String? = null,
    /** "05:58": the first train tomorrow, drawn large on the right where the countdown would be. */
    val time: LocalTime? = null,
)

/** A button on a coloured card: "Retry". */
@Immutable
data class HeroAction(val label: String, val onClick: () -> Unit)

/**
 * The main card when there's no train to count down to (`13-home-states.png`): "No more trains
 * tonight" with the first train tomorrow, or why there are no times, with an optional [action].
 */
@Composable
fun MessageHero(
    name: String?,
    from: String,
    to: String,
    color: FavouriteColor,
    message: HeroMessage,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    action: HeroAction? = null,
    badge: (@Composable () -> Unit)? = null,
    longPress: LongPress? = null,
) {
    val sentence = listOfNotNull(
        name?.takeIf { it.isNotBlank() },
        stringResource(Res.string.a11y_route, from, to),
        message.title,
        message.body?.let { body -> message.time?.let { "$body, ${it.hhmm()}" } ?: body },
    ).joinToString(". ", postfix = ".")
    HeroCard(color, sentence, modifier, onClick, live = false, bottomPadding = 20.dp, action = action, longPress = longPress) {
        HeroTitle(name, from, to, color, badge)
        Spacer(Modifier.size(Spacing.s14))
        MessageBody(message)
    }
}

@Composable
private fun MessageBody(message: HeroMessage) {
    val type = ReisjeTheme.type
    Text(message.title, type.titleL)
    if (message.body == null && message.time == null) return
    Spacer(Modifier.size(Spacing.s6))
    if (message.time != null) {
        HeroLayout(
            stack = ReisjeTheme.isLargeText,
            modifier = Modifier.fillMaxWidth(),
            wrapStart = true,
            start = { Text(message.body ?: "", type.ride) },
            end = { Text(message.time.hhmm(), type.countdownWidget.capped(), maxLines = 1) },
        )
    } else {
        Text(message.body!!, type.ride)
    }
}

/**
 * The coloured card itself: favourite fill, radius 28, one sentence for screen readers. The [action]
 * button stays outside that sentence so it can still be reached.
 */
@Composable
private fun HeroCard(
    color: FavouriteColor,
    sentence: String,
    modifier: Modifier,
    onClick: (() -> Unit)?,
    live: Boolean,
    bottomPadding: Dp,
    action: HeroAction? = null,
    longPress: LongPress? = null,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides color.onColor) {
        Column(
            modifier
                .fillMaxWidth()
                .clip(Shapes.mainCard)
                .background(color.fill)
                .then(if (onClick != null) Modifier.pressable(onClick, longPress) else Modifier)
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = bottomPadding),
        ) {
            // The card's clickable merges this sentence; the action pill stays its own button.
            Column(
                Modifier.fillMaxWidth().clearAndSetSemantics {
                    contentDescription = sentence
                    if (live) liveRegion = LiveRegionMode.Polite
                },
            ) { content() }
            if (action != null) {
                Spacer(Modifier.size(Spacing.s16))
                OnColorPill(action, color)
            }
        }
    }
}

/** Name chip (or nothing) with the badge top right, then the route. */
@Composable
private fun HeroTitle(name: String?, from: String, to: String, color: FavouriteColor, badge: (@Composable () -> Unit)?) {
    if (name != null || badge != null) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (name != null) NameChip(name, color)
            Spacer(Modifier.weight(1f).size(Spacing.s8))
            badge?.invoke()
        }
        Spacer(Modifier.size(Spacing.s8))
    }
    Text(routeText(from, to), ReisjeTheme.type.routeName)
}

/** A 44-tall pill on a favourite colour: white @ 20% fill, on-colour text. */
@Composable
private fun OnColorPill(action: HeroAction, color: FavouriteColor) {
    Box(
        Modifier
            .heightIn(min = MinSize.touch)
            .clip(CircleShape)
            .background(color.tint)
            .clickable(role = Role.Button, onClick = action.onClick)
            .padding(horizontal = Spacing.s18, vertical = Spacing.s10),
        contentAlignment = Alignment.Center,
    ) {
        Text(action.label, ReisjeTheme.type.buttonSmall.copy(fontWeight = ReisjeTheme.type.button.fontWeight))
    }
}

/**
 * "On top 16:00–20:00" with a clock (`08-evening-home.png`): shown on the main card when an
 * "on top" rule moved it above the first favourite. [start] equal to [end] means all day.
 */
@Composable
fun OnTopLabel(start: LocalTime, end: LocalTime, modifier: Modifier = Modifier) {
    val text = if (start == end) {
        stringResource(Res.string.on_top_all_day)
    } else {
        stringResource(Res.string.on_top_range, start.hhmm(), end.hhmm())
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(ReisjeIcon.Clock, contentDescription = null, size = 16.dp)
        Spacer(Modifier.size(Spacing.s6))
        Text(text, ReisjeTheme.type.caption, maxLines = 1)
    }
}

/**
 * The panel while the first train is leaving: just the train after it, "08:19 next up [SPR] … 5 min",
 * on a solid surface so it reads as what comes next (`13-home-states.png`).
 */
@Composable
fun NextUpPanel(train: TrainUi, modifier: Modifier = Modifier) {
    val type = ReisjeTheme.type
    val colors = ReisjeTheme.colors
    CompositionLocalProvider(LocalContentColor provides colors.textPrimary) {
        Row(
            modifier
                .fillMaxWidth()
                .clip(Shapes.innerPanel)
                .background(colors.surface)
                .heightIn(min = MinSize.innerPanelRow + Spacing.s8)
                .padding(horizontal = Spacing.s12, vertical = Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(train.departure.hhmm(), type.rowTime)
            Spacer(Modifier.size(Spacing.s10))
            RideInfo(stringResource(Res.string.state_next_up), train.trainType, type.meta, modifier = Modifier.weight(1f))
            Spacer(Modifier.size(Spacing.s8))
            Text(minutesText(train.minutesLeft), type.rowMinutes)
        }
    }
}

/** The inner panel on the main card: the next trains, minutes on the right. */
@Composable
fun NextTrainsPanel(trains: List<TrainUi>, on: FavouriteColor, modifier: Modifier = Modifier) {
    val large = ReisjeTheme.isLargeText
    Column(
        modifier
            .fillMaxWidth()
            .clip(Shapes.innerPanel)
            .background(on.panel(ReisjeTheme.colors.isDark))
            .padding(horizontal = Spacing.s12, vertical = Spacing.s4),
    ) {
        trains.forEachIndexed { i, train ->
            if (i > 0 && large) Divider(color = on.onColor.copy(alpha = 0.2f))
            PanelRow(train, on, large)
        }
    }
}

@Composable
private fun PanelRow(train: TrainUi, on: FavouriteColor, large: Boolean) {
    val type = ReisjeTheme.type
    val minutes = minutesText(train.minutesLeft)
    if (large) {
        Column(Modifier.fillMaxWidth().heightIn(min = MinSize.innerPanelRow).padding(vertical = Spacing.s8)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(train.departure.hhmm(), type.rowTime, modifier = Modifier.weight(1f))
                Text(minutes, type.rowMinutes)
            }
            RideInfo(rideText(train.rideMinutes), train.trainType, type.ride, on = on)
        }
    } else {
        Row(
            Modifier.fillMaxWidth().heightIn(min = MinSize.innerPanelRow).padding(vertical = Spacing.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(train.departure.hhmm(), type.rowTime)
            Spacer(Modifier.size(Spacing.s12))
            RideInfo(rideText(train.rideMinutes), train.trainType, type.ride, on = on, modifier = Modifier.weight(1f))
            Spacer(Modifier.size(Spacing.s8))
            Text(minutes, type.rowMinutes)
        }
    }
}

/**
 * Route's coloured header (DESIGN.md §6): Back · Reverse · More, the name label, the route, then
 * "08:14 → 08:25" and ride on the left with the countdown on the right. Full bleed: it draws behind
 * the status bar. Put the ··· menu in [menu]; it is anchored to the More button. Without [onMore]
 * there is no ··· button (the temporary reversed view).
 *
 * With no [train], [message] takes its place ("No more trains tonight"); with neither, only the
 * route shows (loading).
 */
@Composable
fun RouteHeader(
    name: String?,
    from: String,
    to: String,
    color: FavouriteColor,
    train: TrainUi?,
    onBack: () -> Unit,
    onMore: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onReverse: (() -> Unit)? = null,
    menuOpen: Boolean = false,
    estimated: Boolean = false,
    message: HeroMessage? = null,
    menu: @Composable () -> Unit = {},
) {
    val type = ReisjeTheme.type
    val onColor = RoundButtonStyle.OnColor(color)
    val sentence = trainSentence(name, from, to, train).let { base ->
        if (train == null && message != null) listOfNotNull(base, message.title, message.body).joinToString(" ") else base
    }
    CompositionLocalProvider(LocalContentColor provides color.onColor) {
        Column(
            modifier
                .fillMaxWidth()
                .clip(Shapes.routeHeader)
                .background(color.fill)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 20.dp, end = 20.dp, top = Spacing.s8, bottom = 30.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(ReisjeIcon.ArrowLeft, stringResource(Res.string.cd_back), onBack, style = onColor)
                Spacer(Modifier.weight(1f))
                if (onReverse != null) {
                    RoundIconButton(ReisjeIcon.Swap, stringResource(Res.string.cd_reverse), onReverse, style = onColor)
                }
                if (onReverse != null && onMore != null) Spacer(Modifier.size(Spacing.s8))
                if (onMore != null) {
                    Box {
                        RoundIconButton(
                            ReisjeIcon.More,
                            stringResource(Res.string.cd_more),
                            onMore,
                            style = if (menuOpen) RoundButtonStyle.Active else onColor,
                        )
                        menu()
                    }
                }
            }
            Spacer(Modifier.size(Spacing.s14))
            Column(
                Modifier.clearAndSetSemantics {
                    contentDescription = sentence
                    if (train != null && train.minutesLeft <= 0) liveRegion = LiveRegionMode.Polite
                },
            ) {
                if (name != null) {
                    Text(name, type.caption)
                    Spacer(Modifier.size(2.dp))
                }
                Text(routeText(from, to), type.titleL)
                if (train != null) {
                    Spacer(Modifier.size(Spacing.s20))
                    HeroLayout(
                        stack = ReisjeTheme.isLargeText,
                        modifier = Modifier.fillMaxWidth(),
                        start = {
                            Column {
                                val times = buildAnnotatedString {
                                    append(train.departure.hhmm())
                                    train.arrival?.let { append(" → "); append(it.hhmm()) }
                                }
                                Text(times, type.heroTimeRange)
                                RideInfo(rideLine(train, train.minutesLeft <= 0, estimated), train.trainType, type.ride, on = color)
                            }
                        },
                        end = { CountdownNumber(train.minutesLeft, CountdownSize.L) },
                    )
                } else if (message != null) {
                    Spacer(Modifier.size(Spacing.s20))
                    MessageBody(message)
                }
            }
        }
    }
}

/** "08:19 → 08:33" with the arrival quieter, for departure rows. */
@Composable
internal fun timeRange(train: TrainUi, arrivalColor: Color, arrivalStyle: TextStyle) = buildAnnotatedString {
    append(train.departure.hhmm())
    train.arrival?.let {
        withStyle(SpanStyle(color = arrivalColor, fontWeight = arrivalStyle.fontWeight)) {
            append(" → ")
            append(it.hhmm())
        }
    }
}
