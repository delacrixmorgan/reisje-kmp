package com.dontsaybojio.reisje.ui.favourite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.platform.LocalDensity
import com.dontsaybojio.reisje.domain.StationEnd
import com.dontsaybojio.reisje.ui.components.TwoPane
import com.dontsaybojio.reisje.ui.components.pageWidth
import com.dontsaybojio.reisje.ui.components.paneInsets
import com.dontsaybojio.reisje.ui.components.paneMargin
import com.dontsaybojio.reisje.ui.components.screenKeys
import com.dontsaybojio.reisje.ui.theme.MinSize
import com.dontsaybojio.reisje.ui.theme.windowLayout
import com.dontsaybojio.reisje.presentation.FavouriteFormUiState
import com.dontsaybojio.reisje.presentation.FavouriteFormViewModel
import com.dontsaybojio.reisje.presentation.RouteIssue
import com.dontsaybojio.reisje.presentation.RouteStatus
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.action_delete_favourite
import com.dontsaybojio.reisje.resources.action_done
import com.dontsaybojio.reisje.resources.action_save_changes
import com.dontsaybojio.reisje.resources.action_save_favourite
import com.dontsaybojio.reisje.resources.cd_back
import com.dontsaybojio.reisje.resources.cd_close
import com.dontsaybojio.reisje.resources.check_already_saved
import com.dontsaybojio.reisje.resources.check_checking
import com.dontsaybojio.reisje.resources.check_failed
import com.dontsaybojio.reisje.resources.check_no_direct
import com.dontsaybojio.reisje.resources.check_same_station
import com.dontsaybojio.reisje.resources.label_colour
import com.dontsaybojio.reisje.resources.on_top_pick_days
import com.dontsaybojio.reisje.resources.search_failed
import com.dontsaybojio.reisje.resources.search_no_results
import com.dontsaybojio.reisje.resources.section_big_countdown
import com.dontsaybojio.reisje.resources.section_stations
import com.dontsaybojio.reisje.resources.time_end
import com.dontsaybojio.reisje.resources.time_start
import com.dontsaybojio.reisje.resources.title_edit_favourite
import com.dontsaybojio.reisje.resources.title_new_favourite
import com.dontsaybojio.reisje.resources.toggle_also_save_way_back
import com.dontsaybojio.reisje.resources.toggle_on_top
import com.dontsaybojio.reisje.resources.way_back_caption
import com.dontsaybojio.reisje.resources.way_back_caption_generic
import com.dontsaybojio.reisje.ui.components.BottomDialog
import com.dontsaybojio.reisje.ui.components.ColourPicker
import com.dontsaybojio.reisje.ui.components.DayButtons
import com.dontsaybojio.reisje.ui.components.DeleteFavouriteDialog
import com.dontsaybojio.reisje.ui.components.DestructiveTextButton
import com.dontsaybojio.reisje.ui.components.Divider
import com.dontsaybojio.reisje.ui.components.ListCard
import com.dontsaybojio.reisje.ui.components.NameField
import com.dontsaybojio.reisje.ui.components.PageTitleBar
import com.dontsaybojio.reisje.ui.components.PillButton
import com.dontsaybojio.reisje.ui.components.ReisjeIcon
import com.dontsaybojio.reisje.ui.components.StationResultsList
import com.dontsaybojio.reisje.ui.components.StationRouteField
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.components.TimeRangeRow
import com.dontsaybojio.reisje.ui.components.TimeWheels
import com.dontsaybojio.reisje.ui.components.ToggleRow
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Spacing
import com.dontsaybojio.reisje.ui.ui
import com.dontsaybojio.reisje.domain.FavouriteColorId
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import org.jetbrains.compose.resources.stringResource

private enum class TimeEnd { Start, End }

/**
 * New favourite (`04-new-favourite.png`) and Edit favourite (`11-edit-favourite.png`).
 * [onDone] after saving, with the saved favourite's id; [onDeleted] after Edit favourite's delete (the caller shows Undo).
 */
@Composable
fun FavouriteFormScreen(
    vm: FavouriteFormViewModel,
    onClose: () -> Unit,
    onDone: (String) -> Unit,
    onDeleted: () -> Unit,
) {
    val ui by vm.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(ui.savedFavouriteId) { ui.savedFavouriteId?.let(onDone) }
    LaunchedEffect(Unit) { if (vm.missing) onClose() }

    val form = ui.form
    val color = form.color.ui
    val keyboard = LocalSoftwareKeyboardController.current

    // A fresh field for each search, so nothing typed into the next one is cleared. Saved, so a rotation keeps it.
    val searchState = rememberSaveable(ui.search.end, saver = TextFieldState.Saver) { TextFieldState() }
    LaunchedEffect(ui.search.end) { if (ui.search.end == null) keyboard?.hide() }
    LaunchedEffect(searchState) { snapshotFlow { searchState.text.toString() }.collect(vm::setQuery) }

    val nameState = rememberTextFieldState(form.name)
    LaunchedEffect(nameState) { snapshotFlow { nameState.text.toString() }.collect(vm::setName) }

    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var editingTime by rememberSaveable { mutableStateOf<TimeEnd?>(null) }

    // The parts of the page; the window's size decides how they are arranged.
    val searchFocus = remember { FocusRequester() }
    val resultsFocus = remember { FocusRequester() }
    val inputMode = LocalInputModeManager.current
    val titleBar: @Composable () -> Unit = {
        PageTitleBar(
            title = stringResource(if (vm.isNew) Res.string.title_new_favourite else Res.string.title_edit_favourite),
            navigationIcon = if (vm.isNew) ReisjeIcon.Close else ReisjeIcon.ArrowLeft,
            navigationLabel = stringResource(if (vm.isNew) Res.string.cd_close else Res.string.cd_back),
            onNavigate = onClose,
        )
    }
    val route: @Composable () -> Unit = {
        StationRouteField(
            from = form.from?.name,
            to = form.to?.name,
            color = color,
            onSwap = vm::swap,
            onStationClick = vm::startSearch,
            fromIsNearest = form.fromIsNearest,
            searching = ui.search.end,
            searchState = searchState,
            onSearchDone = { vm.chooseFirst(searchState.text.toString()) },
            onSearchDown = {
                if (ui.search.results.isNotEmpty()) {
                    inputMode.requestInputMode(InputMode.Keyboard)
                    resultsFocus.requestFocus()
                }
            },
            searchFocus = searchFocus,
        )
        StatusLine(ui.status)
    }
    val fields: @Composable ColumnScope.() -> Unit = {
        val stopSearchOnFocus = Modifier.onFocusChanged { if (it.hasFocus) vm.stopSearch() }
        if (vm.isNew) {
            NewFavouriteFields(ui, color, nameState, stopSearchOnFocus, vm)
        } else {
            EditFavouriteFields(ui, color, nameState, stopSearchOnFocus, vm, onEditTime = { editingTime = it })
            Spacer(Modifier.size(Spacing.s24))
            DestructiveTextButton(
                stringResource(Res.string.action_delete_favourite),
                onClick = { confirmDelete = true },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
    val results: @Composable (Boolean) -> Unit = { spaceAbove ->
        if (ui.search.end != null) {
            StationResults(ui, onChoose = { vm.choose(ui.search.results[it].station) }, resultsFocus, onUp = { searchFocus.requestFocus() }, spaceAbove)
        }
    }
    val saveButton: @Composable () -> Unit = {
        PillButton(
            stringResource(if (vm.isNew) Res.string.action_save_favourite else Res.string.action_save_changes),
            onClick = vm::save,
            enabled = ui.canSave,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.screen).padding(top = Spacing.s8, bottom = Spacing.s16),
        )
    }
    val layout = ReisjeTheme.windowLayout
    // Save stays pinned, except above a landscape keyboard: there it scrolls, or it would cover the fields.
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val keyboardOpen by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    val saveInline = layout.short && keyboardOpen
    val pageScroll = rememberScrollState()
    val fieldsScroll = rememberScrollState()

    // Escape ends a search first, and leaves the screen after that.
    val escape = Modifier.onKeyEvent { event ->
        if (event.key != Key.Escape || ui.search.end == null) return@onKeyEvent false
        if (event.type == KeyEventType.KeyDown) vm.stopSearch()
        true
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(ReisjeTheme.colors.background)
            .then(escape)
            .screenKeys(if (layout.twoPane) fieldsScroll else pageScroll),
    ) {
        if (layout.twoPane) {
            // The route stays in view on the left; its search results and the rest of the form are on the right,
            // clear of a landscape keyboard for as long as possible.
            TwoPane(
                Modifier.fillMaxSize(),
                start = {
                    Column(Modifier.fillMaxSize().windowInsetsPadding(paneInsets).verticalScroll(pageScroll).paneMargin()) {
                        titleBar()
                        Spacer(Modifier.size(Spacing.s16))
                        Column(Modifier.padding(horizontal = Spacing.screen).padding(bottom = Spacing.s16)) { route() }
                    }
                },
                end = {
                    Column(Modifier.fillMaxSize().windowInsetsPadding(paneInsets)) {
                        Column(Modifier.weight(1f).verticalScroll(fieldsScroll).paneMargin()) {
                            Column(Modifier.padding(horizontal = Spacing.screen)) {
                                results(false)
                                // Level with the route field, unless the results took the top.
                                if (ui.search.end == null || ui.search.results.isEmpty()) {
                                    if (!layout.short) Spacer(Modifier.size(MinSize.touch + Spacing.s16))
                                } else {
                                    Spacer(Modifier.size(Spacing.s20))
                                }
                                fields()
                                Spacer(Modifier.size(Spacing.s16))
                            }
                            if (saveInline) saveButton()
                        }
                        if (!saveInline) Box(Modifier.paneMargin()) { saveButton() }
                    }
                },
            )
        } else {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).pageWidth()) {
                Column(Modifier.weight(1f).verticalScroll(pageScroll)) {
                    titleBar()
                    Spacer(Modifier.size(Spacing.s16))
                    Column(Modifier.padding(horizontal = Spacing.screen)) {
                        route()
                        results(true)
                        Spacer(Modifier.size(Spacing.s20))
                        fields()
                        Spacer(Modifier.size(Spacing.s16))
                    }
                    if (saveInline) saveButton()
                }
                if (!saveInline) saveButton()
            }
        }

        if (!vm.isNew) {
            DeleteFavouriteDialog(
                visible = confirmDelete,
                name = form.name.trim().takeIf { it.isNotEmpty() },
                from = form.from?.name.orEmpty(),
                to = form.to?.name.orEmpty(),
                color = color,
                onDelete = {
                    confirmDelete = false
                    vm.delete()
                    onDeleted()
                },
                onKeep = { confirmDelete = false },
            )
        }
        TimeDialog(
            end = editingTime,
            ui = ui,
            onChange = { end, time -> if (end == TimeEnd.Start) vm.setOnTopStart(time) else vm.setOnTopEnd(time) },
            onDismiss = { editingTime = null },
        )
    }
}

@Composable
private fun StatusLine(status: RouteStatus) {
    val colors = ReisjeTheme.colors
    val (text, problem) = when (status) {
        RouteStatus.None -> return
        RouteStatus.Checking -> stringResource(Res.string.check_checking) to false
        RouteStatus.CheckFailed -> stringResource(Res.string.check_failed) to false
        RouteStatus.NoDirectTrains -> stringResource(Res.string.check_no_direct) to true
        is RouteStatus.Problem -> when (status.issue) {
            RouteIssue.SameStation -> stringResource(Res.string.check_same_station)
            RouteIssue.AlreadySaved -> stringResource(Res.string.check_already_saved)
            RouteIssue.Incomplete -> return
        } to true
    }
    Text(
        text,
        ReisjeTheme.type.meta.copy(fontWeight = if (problem) ReisjeTheme.type.caption.fontWeight else ReisjeTheme.type.meta.fontWeight),
        color = if (problem) colors.destructiveText else colors.textSecondary,
        modifier = Modifier
            .padding(start = Spacing.s4, end = Spacing.s4, top = Spacing.s10)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun StationResults(
    ui: FavouriteFormUiState,
    onChoose: (Int) -> Unit,
    focus: FocusRequester,
    onUp: () -> Unit,
    spaceAbove: Boolean,
) {
    val search = ui.search
    val message = when {
        search.failed -> stringResource(Res.string.search_failed)
        search.noMatches -> stringResource(Res.string.search_no_results)
        else -> null
    }
    if (search.results.isEmpty() && message == null) return
    if (spaceAbove) Spacer(Modifier.size(Spacing.s20))
    FormLabel(stringResource(Res.string.section_stations))
    Spacer(Modifier.size(Spacing.s8))
    if (message != null) {
        Text(message, ReisjeTheme.type.body, color = ReisjeTheme.colors.textSecondary, modifier = Modifier.padding(horizontal = Spacing.s4))
    } else {
        StationResultsList(search.results.map { it.station.name to it.selected }, onChoose, focus = focus, onUp = onUp)
    }
}

@Composable
private fun NewFavouriteFields(
    ui: FavouriteFormUiState,
    color: FavouriteColor,
    nameState: TextFieldState,
    nameModifier: Modifier,
    vm: FavouriteFormViewModel,
) {
    val form = ui.form
    FormLabel(stringResource(Res.string.label_colour))
    Spacer(Modifier.size(Spacing.s8))
    ColourPicker(selected = color, onSelect = { vm.setColor(it.id) }, modifier = Modifier.padding(start = Spacing.s4))
    Spacer(Modifier.size(Spacing.s16))
    ListCard {
        NameField(nameState, color, nameModifier)
        if (ui.wayBackAvailable) {
            Divider(inset = Spacing.s16)
            ToggleRow(stringResource(Res.string.toggle_also_save_way_back), form.wayBack, vm::setWayBack)
        }
    }
    if (ui.wayBackAvailable && form.wayBack) {
        val from = form.from
        val to = form.to
        Text(
            if (from != null && to != null) stringResource(Res.string.way_back_caption, to.name, from.name) else stringResource(Res.string.way_back_caption_generic),
            ReisjeTheme.type.meta,
            color = ReisjeTheme.colors.textSecondary,
            modifier = Modifier.padding(start = Spacing.s4, end = Spacing.s4, top = Spacing.s10),
        )
    }
}

@Composable
private fun EditFavouriteFields(
    ui: FavouriteFormUiState,
    color: FavouriteColor,
    nameState: TextFieldState,
    nameModifier: Modifier,
    vm: FavouriteFormViewModel,
    onEditTime: (TimeEnd) -> Unit,
) {
    val form = ui.form
    ListCard {
        NameField(nameState, color, nameModifier)
        Divider(inset = Spacing.s16)
        ColourPicker(
            selected = color,
            onSelect = { vm.setColor(it.id) },
            modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s12),
        )
    }
    Spacer(Modifier.size(Spacing.s20))
    FormLabel(stringResource(Res.string.section_big_countdown))
    Spacer(Modifier.size(Spacing.s8))
    ListCard {
        ToggleRow(stringResource(Res.string.toggle_on_top), form.onTopEnabled, vm::setOnTopEnabled)
        if (form.onTopEnabled) {
            Divider(inset = Spacing.s16)
            Column(Modifier.padding(horizontal = Spacing.s16, vertical = Spacing.s12)) {
                DayButtons(selected = form.onTopDays, onToggle = vm::toggleDay, color = color)
                if (form.onTopDays.isEmpty()) {
                    Text(
                        stringResource(Res.string.on_top_pick_days),
                        ReisjeTheme.type.meta,
                        color = ReisjeTheme.colors.textSecondary,
                        modifier = Modifier.padding(top = Spacing.s8, start = Spacing.s4),
                    )
                }
                Spacer(Modifier.size(Spacing.s10))
                TimeRangeRow(
                    start = form.onTopStart,
                    end = form.onTopEnd,
                    onStartClick = { onEditTime(TimeEnd.Start) },
                    onEndClick = { onEditTime(TimeEnd.End) },
                    startLabel = stringResource(Res.string.time_start),
                    endLabel = stringResource(Res.string.time_end),
                )
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.TimeDialog(
    end: TimeEnd?,
    ui: FavouriteFormUiState,
    onChange: (TimeEnd, kotlinx.datetime.LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    // Keeps the last end while the dialog slides away.
    var shown by remember { mutableStateOf(TimeEnd.Start) }
    if (end != null) shown = end
    BottomDialog(visible = end != null, onDismiss = onDismiss) {
        Text(stringResource(if (shown == TimeEnd.Start) Res.string.time_start else Res.string.time_end), ReisjeTheme.type.titleM)
        Spacer(Modifier.size(Spacing.s16))
        val time = if (shown == TimeEnd.Start) ui.form.onTopStart else ui.form.onTopEnd
        // Keyed so each opening starts the wheels at the current value.
        androidx.compose.runtime.key(shown, end != null) {
            TimeWheels(time, onChange = { onChange(shown, it) })
        }
        Spacer(Modifier.size(Spacing.s20))
        PillButton(stringResource(Res.string.action_done), onDismiss, Modifier.fillMaxWidth())
    }
}

/** "Colour", "Stations", "Big countdown": a small label above a group. */
@Composable
private fun FormLabel(text: String) {
    val type = ReisjeTheme.type
    Text(
        text,
        type.caption.copy(fontWeight = type.meta.fontWeight),
        color = ReisjeTheme.colors.textSecondary,
        modifier = Modifier.padding(horizontal = Spacing.s4),
    )
}

/** The domain colour for a UI colour. */
private val FavouriteColor.id: FavouriteColorId
    get() = when (this) {
        FavouriteColor.Blue -> FavouriteColorId.Blue
        FavouriteColor.Orange -> FavouriteColorId.Orange
        FavouriteColor.Green -> FavouriteColorId.Green
        FavouriteColor.Ink -> FavouriteColorId.Ink
    }
