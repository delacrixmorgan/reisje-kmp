package com.dontsaybojio.reisje.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.domain.StationEnd
import com.dontsaybojio.reisje.platform.Platform
import com.dontsaybojio.reisje.platform.currentPlatform
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.cd_swap_stations
import com.dontsaybojio.reisje.resources.day_fri
import com.dontsaybojio.reisje.resources.day_mon
import com.dontsaybojio.reisje.resources.day_sat
import com.dontsaybojio.reisje.resources.day_short_fri
import com.dontsaybojio.reisje.resources.day_short_mon
import com.dontsaybojio.reisje.resources.day_short_sat
import com.dontsaybojio.reisje.resources.day_short_sun
import com.dontsaybojio.reisje.resources.day_short_thu
import com.dontsaybojio.reisje.resources.day_short_tue
import com.dontsaybojio.reisje.resources.day_short_wed
import com.dontsaybojio.reisje.resources.day_sun
import com.dontsaybojio.reisje.resources.day_thu
import com.dontsaybojio.reisje.resources.day_tue
import com.dontsaybojio.reisje.resources.day_wed
import com.dontsaybojio.reisje.resources.label_from
import com.dontsaybojio.reisje.resources.label_to
import com.dontsaybojio.reisje.resources.station_search_placeholder
import com.dontsaybojio.reisje.resources.tag_nearest
import com.dontsaybojio.reisje.ui.theme.Elevation
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.MinSize
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.Spacing
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The From / To card (DESIGN.md §6): a route line on the left (ink ring at the top, line and dot in
 * the favourite colour), two station rows and a round swap button. While [searching] names a row,
 * that row is a text field editing [searchState] (observe it with `snapshotFlow { searchState.text }`);
 * otherwise rows show the station and call [onStationClick].
 * The search field takes focus (and opens the keyboard) when it appears, unless [autoFocus] is false.
 */
@Composable
fun StationRouteField(
    from: String?,
    to: String?,
    color: FavouriteColor,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier,
    onStationClick: ((StationEnd) -> Unit)? = null,
    fromIsNearest: Boolean = false,
    searching: StationEnd? = null,
    searchState: TextFieldState = rememberTextFieldState(),
    autoFocus: Boolean = true,
    onSearchDone: (() -> Unit)? = null,
    /** The arrow key down in the search field: on to the results. */
    onSearchDown: (() -> Unit)? = null,
    searchFocus: FocusRequester = remember { FocusRequester() },
) {
    ListCard(modifier) {
        Row(Modifier.fillMaxWidth().padding(vertical = Spacing.s8), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                StationRow(
                    end = StationEnd.From,
                    label = stringResource(Res.string.label_from),
                    station = from,
                    color = color,
                    nearest = fromIsNearest,
                    searching = searching == StationEnd.From,
                    searchState = searchState,
                    autoFocus = autoFocus,
                    onSearchDone = onSearchDone,
                    onSearchDown = onSearchDown,
                    searchFocus = searchFocus,
                    focusAfterSearch = searching == null,
                    onClick = onStationClick?.let { { it(StationEnd.From) } },
                    divider = true,
                )
                StationRow(
                    end = StationEnd.To,
                    label = stringResource(Res.string.label_to),
                    station = to,
                    color = color,
                    nearest = false,
                    searching = searching == StationEnd.To,
                    searchState = searchState,
                    autoFocus = autoFocus,
                    onSearchDone = onSearchDone,
                    onSearchDown = onSearchDown,
                    searchFocus = searchFocus,
                    focusAfterSearch = searching == null,
                    onClick = onStationClick?.let { { it(StationEnd.To) } },
                    divider = false,
                )
            }
            Spacer(Modifier.size(Spacing.s12))
            RoundIconButton(
                ReisjeIcon.Swap,
                stringResource(Res.string.cd_swap_stations),
                onSwap,
                style = RoundButtonStyle.Tonal,
                modifier = Modifier.padding(end = Spacing.s12),
            )
        }
    }
}

@Composable
private fun StationRow(
    end: StationEnd,
    label: String,
    station: String?,
    color: FavouriteColor,
    nearest: Boolean,
    searching: Boolean,
    searchState: TextFieldState,
    autoFocus: Boolean,
    onSearchDone: (() -> Unit)?,
    onSearchDown: (() -> Unit)?,
    searchFocus: FocusRequester,
    focusAfterSearch: Boolean,
    onClick: (() -> Unit)?,
    divider: Boolean,
) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    val line = color.outline(colors.isDark)
    val ring = colors.textPrimary
    // The search field goes away with the focus in it. The row takes it back, unless the search goes on in the other row.
    val row = remember { FocusRequester() }
    var searched by remember { mutableStateOf(false) }
    LaunchedEffect(searching) {
        if (searched && !searching && focusAfterSearch && currentPlatform == Platform.Web) row.requestFocus()
        searched = searching
    }
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .then(if (onClick != null && !searching) Modifier.focusRequester(row).tapTarget(Shapes.card, inside = true).clickable(role = Role.Button, onClick = onClick) else Modifier),
    ) {
        // The route line: drawn per row so it runs on unbroken past the divider.
        Canvas(Modifier.padding(start = Spacing.s16).width(14.dp).fillMaxHeight()) {
            val cx = size.width / 2
            val cy = size.height / 2
            val lineWidth = 3.dp.toPx()
            if (end == StationEnd.From) {
                val r = 4.dp.toPx()
                drawLine(line, Offset(cx, cy + r), Offset(cx, size.height), lineWidth)
                drawCircle(ring, radius = r, center = Offset(cx, cy), style = Stroke(2.2.dp.toPx()))
            } else {
                drawLine(line, Offset(cx, 0f), Offset(cx, cy), lineWidth)
                drawCircle(line, radius = 6.dp.toPx(), center = Offset(cx, cy))
            }
        }
        Spacer(Modifier.size(Spacing.s12))
        Column(Modifier.weight(1f)) {
            Column(Modifier.heightIn(min = MinSize.formRow).padding(vertical = Spacing.s6)) {
                Text(label, type.caption.copy(fontWeight = type.meta.fontWeight), color = colors.textSecondary)
                if (searching) {
                    StationSearchField(searchState, label, autoFocus, searchFocus, onSearchDone, onSearchDown)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            station ?: stringResource(Res.string.station_search_placeholder),
                            type.station,
                            color = if (station == null) colors.textSecondary else colors.textPrimary,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (nearest) {
                            Spacer(Modifier.size(Spacing.s10))
                            Tag(stringResource(Res.string.tag_nearest))
                        }
                    }
                }
            }
            if (divider) Divider()
        }
    }
}

@Composable
private fun StationSearchField(
    state: TextFieldState,
    label: String,
    autoFocus: Boolean,
    focus: FocusRequester,
    onDone: (() -> Unit)?,
    onDown: (() -> Unit)?,
) {
    val colors = ReisjeTheme.colors
    val style = ReisjeTheme.type.station.copy(color = colors.textPrimary)
    LaunchedEffect(Unit) { if (autoFocus) focus.requestFocus() }
    BasicTextField(
        state = state,
        textStyle = style,
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, autoCorrectEnabled = false, imeAction = ImeAction.Search),
        onKeyboardAction = { onDone?.invoke() },
        cursorBrush = SolidColor(colors.textPrimary),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focus)
            .semantics { contentDescription = label }
            .onPreviewKeyEvent { event ->
                if (event.key != Key.DirectionDown || onDown == null) return@onPreviewKeyEvent false
                if (event.type == KeyEventType.KeyDown) onDown()
                true
            },
        decorator = { inner ->
            Box {
                if (state.text.isEmpty()) {
                    Text(stringResource(Res.string.station_search_placeholder), style, color = colors.textSecondary)
                }
                inner()
            }
        },
    )
}

/**
 * The four favourite colours as 36 swatches in 48 tap targets. The selected one gets a 3 dp gap and a
 * 3 dp ring in its own colour. Each swatch is named for screen readers.
 */
@Composable
fun ColourPicker(selected: FavouriteColor, onSelect: (FavouriteColor) -> Unit, modifier: Modifier = Modifier) {
    val dark = ReisjeTheme.colors.isDark
    Row(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Spacing.s12)) {
        FavouriteColor.entries.forEach { colour ->
            val label = stringResource(colour.label)
            val isSelected = colour == selected
            Canvas(
                Modifier
                    .size(48.dp)
                    .tapTarget(CircleShape)
                    .clip(CircleShape)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(colour) })
                    .radioState(isSelected)
                    .semantics { contentDescription = label },
            ) {
                val outline = colour.outline(dark)
                drawCircle(colour.fill, radius = 18.dp.toPx())
                if (dark && colour == FavouriteColor.Ink) {
                    drawCircle(outline.copy(alpha = 0.35f), radius = 18.dp.toPx(), style = Stroke(1.dp.toPx()))
                }
                if (isSelected) {
                    val w = 3.dp.toPx()
                    drawCircle(outline, radius = 24.dp.toPx() - w / 2, style = Stroke(w))
                }
            }
        }
    }
}

/**
 * The switch (DESIGN.md §6): a 56×32 track, yellow when on, with a white 26 knob. Leave
 * [onCheckedChange] null when the whole row toggles (see [ToggleRow]).
 */
@Composable
fun Toggle(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val colors = ReisjeTheme.colors
    val knobX by animateDpAsState(
        targetValue = if (checked) 27.dp else 3.dp,
        animationSpec = if (ReisjeTheme.reduceMotion) snap() else tween(160),
        label = "knob",
    )
    Box(
        modifier
            .heightIn(min = MinSize.touch)
            .then(
                if (onCheckedChange != null) {
                    Modifier.tapTarget(CircleShape).toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = 56.dp, height = 32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (checked) colors.action else colors.controlOff),
        ) {
            Box(
                Modifier
                    .offset(x = knobX, y = 3.dp)
                    .size(26.dp)
                    .dropShadow(CircleShape, Elevation.knob)
                    .clip(CircleShape)
                    .background(colors.knob),
            )
        }
    }
}

/** A form row with a label and a [Toggle]; the whole row toggles. */
@Composable
fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = MinSize.formRow)
            .tapTarget(Shapes.card, inside = true)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = Spacing.s16, vertical = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, ReisjeTheme.type.body.copy(fontWeight = ReisjeTheme.type.routeName.fontWeight), modifier = Modifier.weight(1f))
        Spacer(Modifier.size(Spacing.s12))
        Toggle(checked, onCheckedChange = null)
    }
}

private val dayLabels: Map<DayOfWeek, Pair<StringResource, StringResource>> = mapOf(
    DayOfWeek.MONDAY to (Res.string.day_short_mon to Res.string.day_mon),
    DayOfWeek.TUESDAY to (Res.string.day_short_tue to Res.string.day_tue),
    DayOfWeek.WEDNESDAY to (Res.string.day_short_wed to Res.string.day_wed),
    DayOfWeek.THURSDAY to (Res.string.day_short_thu to Res.string.day_thu),
    DayOfWeek.FRIDAY to (Res.string.day_short_fri to Res.string.day_fri),
    DayOfWeek.SATURDAY to (Res.string.day_short_sat to Res.string.day_sat),
    DayOfWeek.SUNDAY to (Res.string.day_short_sun to Res.string.day_sun),
)

/**
 * Seven equal day buttons, Monday first (DESIGN.md §6). On: the favourite colour with its on-colour
 * text; off: the background colour. The visible button is 40 tall inside a 44 tap target.
 */
@Composable
fun DayButtons(
    selected: Set<DayOfWeek>,
    onToggle: (DayOfWeek) -> Unit,
    color: FavouriteColor,
    modifier: Modifier = Modifier,
) {
    val colors = ReisjeTheme.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s6)) {
        DayOfWeek.entries.forEach { day ->
            val (short, full) = dayLabels.getValue(day)
            val fullName = stringResource(full)
            val on = day in selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = MinSize.touch)
                    .tapTarget(Shapes.dayButton)
                    .clip(Shapes.dayButton)
                    .toggleable(value = on, role = Role.Checkbox, onValueChange = { onToggle(day) })
                    .semantics { contentDescription = fullName },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .clip(Shapes.dayButton)
                        .background(if (on) color.fill else colors.background),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(short),
                        ReisjeTheme.type.buttonSmall.copy(fontWeight = ReisjeTheme.type.button.fontWeight),
                        color = if (on) color.onColor else colors.textPrimary,
                        modifier = Modifier.clearAndSetSemantics { },
                    )
                }
            }
        }
    }
}
