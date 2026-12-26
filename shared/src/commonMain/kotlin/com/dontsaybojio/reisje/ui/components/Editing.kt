package com.dontsaybojio.reisje.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.domain.OnTopRule
import com.dontsaybojio.reisje.platform.Platform
import com.dontsaybojio.reisje.platform.currentPlatform
import com.dontsaybojio.reisje.resources.a11y_move_down
import com.dontsaybojio.reisje.resources.a11y_move_up
import com.dontsaybojio.reisje.resources.action_delete
import com.dontsaybojio.reisje.ui.theme.windowLayout
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.a11y_decrease
import com.dontsaybojio.reisje.resources.a11y_increase
import com.dontsaybojio.reisje.resources.action_make_big_countdown
import com.dontsaybojio.reisje.resources.badge_big_countdown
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
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/** The longest name a favourite can have: it has to fit in a name chip on a small widget. */
const val MaxNameLength = 24

/**
 * A favourite in Edit mode: reorder handle (≡, 36×44) · colour tile 40 · name and route.
 * [handle] goes on the handle and [body] on the tappable middle (both for drag
 * gestures); [dragging] lifts the row with its shadow.
 *
 * Under the route: the yellow "Big countdown" badge when [onMakeBigCountdown] is null (the pinned
 * row, with a pin instead of the handle), otherwise a "Make big countdown" button. [onTop] adds the
 * hours of a favourite that has the main card right now because of its "on top" rule.
 *
 * With [buttons] (on the web) the gestures and the screen reader's extra actions have buttons too.
 */
@Composable
fun EditFavouriteRow(
    name: String?,
    from: String,
    to: String,
    color: FavouriteColor,
    onMakeBigCountdown: (() -> Unit)?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    handle: Modifier = Modifier,
    body: Modifier = Modifier,
    dragging: Boolean = false,
    onTop: OnTopRule? = null,
    actions: List<CustomAccessibilityAction> = emptyList(),
    buttons: EditRowButtons? = null,
) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    val route = routeText(from, to)
    val pinned = onMakeBigCountdown == null
    val badgeText = stringResource(Res.string.badge_big_countdown)
    val onTopText = onTop?.let { onTopText(it.start, it.end) }
    val sentence = listOfNotNull(name, route, badgeText.takeIf { pinned }, onTopText).joinToString(", ")
    val title = name ?: route
    // The button's touch area already leaves room under it.
    val bottom = if (pinned) Spacing.s12 else 0.dp
    Row(
        modifier
            .fillMaxWidth()
            .then(if (dragging) Modifier.dropShadow(Shapes.card, Elevation.dragged) else Modifier)
            .clip(Shapes.card)
            .background(colors.surface)
            .padding(start = Spacing.s4, end = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Hidden from screen readers: the row's Move up and Move down actions do the same.
        if (buttons != null && !pinned) ReorderButton(buttons, onMakeBigCountdown, handle) else Box(
            handle
                .size(width = 36.dp, height = MinSize.touch)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (pinned) ReisjeIcon.Pin else ReisjeIcon.Reorder, contentDescription = null, tint = colors.iconMuted)
        }
        // Tile, names and badge are one button: tap to edit; screen readers move and delete it with actions.
        // "Make big countdown" inside it stays a button of its own.
        Row(
            body
                .weight(1f)
                .heightIn(min = MinSize.formRow)
                .tapTarget(RoundedCornerShape(14.dp), inside = true)
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .semantics {
                    contentDescription = sentence
                    if (actions.isNotEmpty()) customActions = actions
                }
                .padding(start = Spacing.s8, end = Spacing.s8, top = Spacing.s12, bottom = bottom),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The padding evens out top and bottom, so the tile lines up with the handle.
            FavouriteTile(color, size = 40.dp, modifier = Modifier.padding(bottom = Spacing.s12 - bottom))
            Spacer(Modifier.size(Spacing.s12))
            Column(Modifier.weight(1f)) {
                Column(Modifier.clearAndSetSemantics { }) {
                    if (name != null) Text(name, type.caption.copy(fontWeight = type.meta.fontWeight), color = colors.textSecondary)
                    Text(route, type.routeNameSmall)
                    if (onTopText != null) {
                        Spacer(Modifier.size(Spacing.s6))
                        Tag(onTopText)
                    }
                    if (pinned) {
                        Spacer(Modifier.size(Spacing.s6))
                        Badge(badgeText)
                    }
                }
                if (onMakeBigCountdown != null) MakeBigCountdownButton(title, onMakeBigCountdown)
            }
        }
        if (buttons != null) {
            RoundIconButton(
                ReisjeIcon.Trash,
                "${stringResource(Res.string.action_delete)}, $title",
                buttons.onDelete,
                Modifier.padding(end = Spacing.s4),
                style = RoundButtonStyle.Tonal,
            )
        }
    }
}

/** What the buttons on an [EditFavouriteRow] do. [reorderLabel] names the handle; a move that isn't possible is null. */
@Immutable
class EditRowButtons(
    val reorderLabel: String,
    val onMoveUp: (() -> Unit)?,
    val onMoveDown: (() -> Unit)?,
    val onDelete: () -> Unit,
)

/** The handle as a button: a press opens a menu with the moves, and with the keyboard on it the arrow keys move the row. */
@Composable
private fun ReorderButton(buttons: EditRowButtons, onMakeBigCountdown: () -> Unit, handle: Modifier) {
    val inputMode = LocalInputModeManager.current
    var open by remember { mutableStateOf(false) }
    Box {
        Box(
            handle
                .size(width = 36.dp, height = MinSize.touch)
                .tapTarget(RoundedCornerShape(12.dp), inside = true)
                .clip(RoundedCornerShape(12.dp))
                .onKeyEvent { event ->
                    val move = when (event.key) {
                        Key.DirectionUp -> buttons.onMoveUp
                        Key.DirectionDown -> buttons.onMoveDown
                        else -> return@onKeyEvent false
                    }
                    if (event.type == KeyEventType.KeyDown) {
                        inputMode.requestInputMode(InputMode.Keyboard)
                        move?.invoke()
                    }
                    true
                }
                .clickable(role = Role.Button) { open = true }
                .semantics { contentDescription = buttons.reorderLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(ReisjeIcon.Reorder, contentDescription = null, tint = ReisjeTheme.colors.iconMuted)
        }
        MoreMenu(
            expanded = open,
            onDismiss = { open = false },
            entries = listOfNotNull(
                buttons.onMoveUp?.let { MenuEntry.Item(ReisjeIcon.ArrowUp, stringResource(Res.string.a11y_move_up), onClick = it) },
                buttons.onMoveDown?.let { MenuEntry.Item(ReisjeIcon.ArrowDown, stringResource(Res.string.a11y_move_down), onClick = it) },
                MenuEntry.Item(ReisjeIcon.Pin, stringResource(Res.string.action_make_big_countdown), onClick = onMakeBigCountdown),
            ),
        )
    }
}

/** An outline the size of the "Big countdown" badge, in the same place, inside a 44-tall touch area. */
@Composable
private fun MakeBigCountdownButton(favourite: String, onClick: () -> Unit) {
    val colors = ReisjeTheme.colors
    val text = stringResource(Res.string.action_make_big_countdown)
    // Pressed anywhere in the touch area, it's the outline that shows it.
    val interactions = remember { MutableInteractionSource() }
    Box(
        Modifier
            .heightIn(min = MinSize.touch)
            .tapTarget(RoundedCornerShape(12.dp), inside = true)
            .clickable(interactionSource = interactions, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "$text, $favourite" }
            .padding(top = Spacing.s6, bottom = Spacing.s12),
    ) {
        Box(
            Modifier
                .clip(CircleShape)
                .indication(interactions, LocalIndication.current)
                .border(1.dp, colors.chipLine, CircleShape)
                .clearAndSetSemantics { }
                .padding(horizontal = 10.dp, vertical = 3.dp),
        ) {
            Text(text, ReisjeTheme.type.caption, color = colors.textPrimary)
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
            .tapTarget(Shapes.card)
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
 * for that end is bold with a yellow check. [focus] goes to the first one; from there the arrow keys go
 * through the list, and up from the first calls [onUp].
 */
@Composable
fun StationResultsList(
    stations: List<Pair<String, Boolean>>,
    onChoose: (Int) -> Unit,
    modifier: Modifier = Modifier,
    focus: FocusRequester = remember { FocusRequester() },
    onUp: (() -> Unit)? = null,
) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    val inputMode = LocalInputModeManager.current
    val rows = remember(focus, stations.size) { List(stations.size) { if (it == 0) focus else FocusRequester() } }
    ListCard(modifier) {
        stations.forEachIndexed { i, (name, selected) ->
            if (i > 0) Divider(inset = Spacing.s16)
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinSize.formRow)
                    .focusRequester(rows[i])
                    .onKeyEvent { event ->
                        if (event.key != Key.DirectionDown && event.key != Key.DirectionUp) return@onKeyEvent false
                        if (event.type == KeyEventType.KeyDown) {
                            inputMode.requestInputMode(InputMode.Keyboard)
                            val next = if (event.key == Key.DirectionDown) i + 1 else i - 1
                            if (next < 0) onUp?.invoke() else rows.getOrNull(next)?.requestFocus()
                        }
                        true
                    }
                    .tapTarget(rowShape(first = i == 0, last = i == stations.lastIndex), inside = true)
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

/** For the focus ring of a row that fills a card: rounder where it meets the card's corners. */
private fun rowShape(first: Boolean, last: Boolean): Shape {
    val top = if (first) 20.dp else 12.dp
    val bottom = if (last) 20.dp else 12.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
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
            .tapTarget(Shapes.dayButton)
            .clip(Shapes.dayButton)
            .background(colors.background)
            .clickable(role = Role.Button, onClick = onClick)
            // Compose doesn't publish the state of a button on the web, so there the time is part of its name.
            .semantics { if (currentPlatform == Platform.Web) contentDescription = "$label, $time" else { contentDescription = label; stateDescription = time } }
            .padding(Spacing.s10),
        contentAlignment = Alignment.Center,
    ) {
        Text(time, ReisjeTheme.type.rowTime, modifier = Modifier.clearAndSetSemantics { })
    }
}

/**
 * Hours and minutes as two wheels that snap (minutes in steps of 5). The keyboard turns one with the arrow
 * keys, up and down as they are on screen. Screen readers adjust each wheel with increase and decrease
 * actions, or on the web as a slider.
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
    // Fewer in a low window, so the dialog's Done button stays in view.
    val visible = if (ReisjeTheme.windowLayout.short) 3 else 5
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
    fun turnTo(index: Int) {
        if (index == selected || index !in 0 until count) return
        // At once: a key that is held doesn't wait for the wheel.
        onSelect(index)
        scope.launch { state.animateScrollToItem(index) }
    }
    val inputMode = LocalInputModeManager.current
    val increase = stringResource(Res.string.a11y_increase)
    val decrease = stringResource(Res.string.a11y_decrease)
    Box(
        Modifier
            .width(88.dp)
            .height(itemHeight * visible)
            .onKeyEvent { event ->
                val by = when (event.key) {
                    Key.DirectionDown -> 1
                    Key.DirectionUp -> -1
                    else -> return@onKeyEvent false
                }
                if (event.type == KeyEventType.KeyDown) {
                    inputMode.requestInputMode(InputMode.Keyboard)
                    turnTo(selected + by)
                }
                true
            }
            .tapTarget(Shapes.dayButton)
            .focusable()
            .semantics {
                contentDescription = label
                stateDescription = text(selected)
                if (currentPlatform == Platform.Web) {
                    progressBarRangeInfo = ProgressBarRangeInfo(selected.toFloat(), 0f..(count - 1).toFloat(), steps = count - 2)
                    setProgress { turnTo(it.roundToInt()); true }
                }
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
                        // One stop for Tab: the wheel.
                        .focusProperties { canFocus = false }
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
