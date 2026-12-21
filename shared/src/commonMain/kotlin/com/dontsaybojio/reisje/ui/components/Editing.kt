package com.dontsaybojio.reisje.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.a11y_decrease
import com.dontsaybojio.reisje.resources.a11y_increase
import com.dontsaybojio.reisje.resources.badge_big_countdown
import com.dontsaybojio.reisje.resources.cd_delete_named
import com.dontsaybojio.reisje.resources.label_hours
import com.dontsaybojio.reisje.resources.label_minutes
import com.dontsaybojio.reisje.resources.label_name
import com.dontsaybojio.reisje.resources.name_placeholder
import com.dontsaybojio.reisje.resources.on_top_to
import com.dontsaybojio.reisje.ui.theme.Elevation
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.MinSize
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.Spacing
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/** The longest name a favourite can have: it has to fit in a name chip on a small widget. */
const val MaxNameLength = 24

/**
 * A favourite in Edit mode (`10-edit-mode.png`): reorder handle (≡, 36×44) · colour tile 40 ·
 * name and route · round delete button. [bigCountdown] adds the yellow badge. [handle] goes on the
 * handle and [body] on the tappable middle (both for drag gestures); [dragging] lifts the row with its shadow.
 */
@Composable
fun EditFavouriteRow(
    name: String?,
    from: String,
    to: String,
    color: FavouriteColor,
    bigCountdown: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    handle: Modifier = Modifier,
    body: Modifier = Modifier,
    dragging: Boolean = false,
    actions: List<CustomAccessibilityAction> = emptyList(),
) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    val route = routeText(from, to)
    val badgeText = stringResource(Res.string.badge_big_countdown)
    val sentence = listOfNotNull(name, route, badgeText.takeIf { bigCountdown }).joinToString(", ")
    val title = name ?: route
    Row(
        modifier
            .fillMaxWidth()
            .then(if (dragging) Modifier.dropShadow(Shapes.card, Elevation.dragged) else Modifier)
            .clip(Shapes.card)
            .background(colors.surface)
            .padding(start = Spacing.s4, end = Spacing.s8, top = Spacing.s8, bottom = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Hidden from screen readers: the row's Move up and Move down actions do the same.
        Box(
            handle
                .size(width = 36.dp, height = MinSize.touch)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            Icon(ReisjeIcon.Reorder, contentDescription = null, tint = colors.iconMuted)
        }
        // Tile, names and badge are one button: tap to edit; screen readers move it with actions.
        Row(
            body
                .weight(1f)
                .heightIn(min = MinSize.formRow)
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .clearAndSetSemantics {
                    contentDescription = sentence
                    role = Role.Button
                    onClick { onClick(); true }
                    if (actions.isNotEmpty()) customActions = actions
                }
                .padding(horizontal = Spacing.s8, vertical = Spacing.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FavouriteTile(color, size = 40.dp)
            Spacer(Modifier.size(Spacing.s12))
            Column(Modifier.weight(1f)) {
                if (name != null || bigCountdown) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (name != null) Text(name, type.caption.copy(fontWeight = type.meta.fontWeight), color = colors.textSecondary)
                        if (bigCountdown) Badge(badgeText)
                    }
                }
                Text(route, type.routeNameSmall)
            }
        }
        Spacer(Modifier.size(Spacing.s4))
        Box(
            Modifier
                .size(MinSize.touch)
                .clip(CircleShape)
                .background(colors.destructiveTint)
                .clickable(role = Role.Button, onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ReisjeIcon.Trash, contentDescription = stringResource(Res.string.cd_delete_named, title), tint = colors.destructiveText)
        }
    }
}

/** The dashed "+ New favourite" tile at the end of Edit mode's list. */
@Composable
fun DashedButton(text: String, icon: ReisjeIcon, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = ReisjeTheme.colors
    val dash = with(LocalDensity.current) { floatArrayOf(6.dp.toPx(), 5.dp.toPx()) }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .clip(Shapes.card)
            .drawBehind {
                val w = 2.dp.toPx()
                drawRoundRect(
                    color = colors.dashedBorder,
                    topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
                    size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                    cornerRadius = CornerRadius(20.dp.toPx() - w / 2),
                    style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(dash)),
                )
            }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.s20, vertical = Spacing.s12),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.textPrimary)
        Text(text, ReisjeTheme.type.button, color = colors.textPrimary)
    }
}

/**
 * "Name   To work   [To work]": the name field, with a preview of the name chip in the chosen colour.
 * Names are optional and at most [MaxNameLength] characters.
 */
@Composable
fun NameField(state: TextFieldState, color: FavouriteColor, modifier: Modifier = Modifier) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    val style = type.station.copy(color = colors.textPrimary)
    val label = stringResource(Res.string.label_name)
    Row(
        modifier.fillMaxWidth().heightIn(min = MinSize.formRow).padding(horizontal = Spacing.s16, vertical = Spacing.s6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, type.body.copy(fontWeight = type.ride.fontWeight), color = colors.textSecondary)
        Spacer(Modifier.size(Spacing.s16))
        BasicTextField(
            state = state,
            textStyle = style,
            lineLimits = TextFieldLineLimits.SingleLine,
            inputTransformation = InputTransformation.maxLength(MaxNameLength),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            cursorBrush = SolidColor(colors.textPrimary),
            modifier = Modifier.weight(1f).semantics { contentDescription = label },
            decorator = { inner ->
                Box {
                    if (state.text.isEmpty()) Text(stringResource(Res.string.name_placeholder), style, color = colors.textSecondary)
                    inner()
                }
            },
        )
        val name = state.text.toString().trim()
        if (name.isNotEmpty()) {
            Spacer(Modifier.size(Spacing.s12))
            // How the name looks on the card: on-colour text on the favourite colour.
            Box(
                Modifier
                    .widthIn(max = 140.dp)
                    .clip(CircleShape)
                    .background(color.fill)
                    .clearAndSetSemantics { }
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            ) {
                Text(name, type.caption, color = color.onColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * Station search results under "Stations" (`04-new-favourite.png`). The station already chosen
 * for that end is bold with a yellow check.
 */
@Composable
fun StationResultsList(
    stations: List<Pair<String, Boolean>>,
    onChoose: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    ListCard(modifier) {
        stations.forEachIndexed { i, (name, selected) ->
            if (i > 0) Divider(inset = Spacing.s16)
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinSize.formRow)
                    .clickable(role = Role.Button) { onChoose(i) }
                    .semantics { this.selected = selected }
                    .padding(horizontal = Spacing.s16, vertical = Spacing.s10),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    name,
                    type.station.copy(fontWeight = if (selected) type.station.fontWeight else type.ride.fontWeight),
                    modifier = Modifier.weight(1f),
                )
                if (selected) {
                    Spacer(Modifier.size(Spacing.s12))
                    Box(Modifier.size(26.dp).clip(CircleShape).background(colors.action), contentAlignment = Alignment.Center) {
                        Icon(ReisjeIcon.Check, contentDescription = null, size = 16.dp, tint = colors.onAction)
                    }
                }
            }
        }
    }
}

/** "06:00  to  10:00": two time buttons on the background colour, inside a white card. */
@Composable
fun TimeRangeRow(
    start: LocalTime,
    end: LocalTime,
    onStartClick: () -> Unit,
    onEndClick: () -> Unit,
    startLabel: String,
    endLabel: String,
    modifier: Modifier = Modifier,
) {
    val type = ReisjeTheme.type
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TimeButton(start.hhmm(), startLabel, onStartClick, Modifier.weight(1f))
        Text(
            stringResource(Res.string.on_top_to),
            type.body.copy(fontWeight = type.ride.fontWeight),
            color = ReisjeTheme.colors.textSecondary,
            modifier = Modifier.padding(horizontal = Spacing.s16),
        )
        TimeButton(end.hhmm(), endLabel, onEndClick, Modifier.weight(1f))
    }
}

@Composable
private fun TimeButton(time: String, label: String, onClick: () -> Unit, modifier: Modifier) {
    val colors = ReisjeTheme.colors
    Box(
        modifier
            .heightIn(min = MinSize.formRow)
            .clip(Shapes.dayButton)
            .background(colors.background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label; stateDescription = time }
            .padding(Spacing.s10),
        contentAlignment = Alignment.Center,
    ) {
        Text(time, ReisjeTheme.type.rowTime, modifier = Modifier.clearAndSetSemantics { })
    }
}

/**
 * Hours and minutes as two wheels that snap (minutes in steps of 5). Screen readers adjust each
 * wheel with increase and decrease actions.
 */
@Composable
fun TimeWheels(time: LocalTime, onChange: (LocalTime) -> Unit, modifier: Modifier = Modifier) {
    val minuteStep = 5
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Wheel(
            count = 24,
            selected = time.hour,
            label = stringResource(Res.string.label_hours),
            text = { it.toString().padStart(2, '0') },
            onSelect = { onChange(LocalTime(it, time.minute)) },
        )
        Text(":", ReisjeTheme.type.titleL, modifier = Modifier.padding(horizontal = Spacing.s12))
        Wheel(
            count = 60 / minuteStep,
            selected = time.minute / minuteStep,
            label = stringResource(Res.string.label_minutes),
            text = { (it * minuteStep).toString().padStart(2, '0') },
            onSelect = { onChange(LocalTime(time.hour, it * minuteStep)) },
        )
    }
}

@Composable
private fun Wheel(count: Int, selected: Int, label: String, text: (Int) -> String, onSelect: (Int) -> Unit) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    val itemHeight = 44.dp
    val visible = 5
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selected)
    val scope = rememberCoroutineScope()
    val centred by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val centre = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - centre) }?.index ?: selected
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress to centred }
            .distinctUntilChanged()
            .collect { (scrolling, index) -> if (!scrolling && index != selected) onSelect(index) }
    }
    val increase = stringResource(Res.string.a11y_increase)
    val decrease = stringResource(Res.string.a11y_decrease)
    Box(
        Modifier
            .width(88.dp)
            .height(itemHeight * visible)
            .semantics {
                contentDescription = label
                stateDescription = text(selected)
                customActions = listOf(
                    CustomAccessibilityAction(increase) { if (selected < count - 1) scope.launch { state.animateScrollToItem(selected + 1); onSelect(selected + 1) }; true },
                    CustomAccessibilityAction(decrease) { if (selected > 0) scope.launch { state.animateScrollToItem(selected - 1); onSelect(selected - 1) }; true },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        // The band behind the chosen value.
        Box(Modifier.fillMaxWidth().height(itemHeight).clip(Shapes.dayButton).background(colors.background))
        LazyColumn(
            state = state,
            flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Center),
            contentPadding = PaddingValues(vertical = itemHeight * (visible / 2)),
            modifier = Modifier.fillMaxWidth().height(itemHeight * visible).clearAndSetSemantics { },
        ) {
            items(count) { i ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .clickable(interactionSource = null, indication = null) { scope.launch { state.animateScrollToItem(i) } },
                    contentAlignment = Alignment.Center,
                ) {
                    val isCentre = i == centred
                    Text(
                        text(i),
                        type.rowTime,
                        color = if (isCentre) colors.textPrimary else colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
