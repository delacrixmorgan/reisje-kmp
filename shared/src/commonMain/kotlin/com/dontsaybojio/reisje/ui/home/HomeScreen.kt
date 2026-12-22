package com.dontsaybojio.reisje.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.round
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.saveable.rememberSaveable
import com.dontsaybojio.reisje.domain.FavouriteColorId
import com.dontsaybojio.reisje.platform.currentPlatform
import com.dontsaybojio.reisje.resources.a11y_refresh
import com.dontsaybojio.reisje.ui.components.CountdownSize
import com.dontsaybojio.reisje.ui.components.DashedButton
import com.dontsaybojio.reisje.ui.components.KeepFocusAbove
import com.dontsaybojio.reisje.ui.components.TwoPane
import com.dontsaybojio.reisje.ui.components.onMenuKey
import com.dontsaybojio.reisje.ui.components.onSecondaryClick
import com.dontsaybojio.reisje.ui.components.pageWidth
import com.dontsaybojio.reisje.ui.components.paneMargin
import com.dontsaybojio.reisje.ui.components.panePadding
import com.dontsaybojio.reisje.ui.components.screenKeys
import com.dontsaybojio.reisje.ui.theme.MinSize
import com.dontsaybojio.reisje.ui.theme.windowLayout
import com.dontsaybojio.reisje.resources.a11y_more_actions
import com.dontsaybojio.reisje.resources.action_add_as_widget
import com.dontsaybojio.reisje.resources.action_delete
import com.dontsaybojio.reisje.resources.action_edit_favourite
import com.dontsaybojio.reisje.ui.components.DeleteFavouriteDialog
import com.dontsaybojio.reisje.ui.components.LongPress
import com.dontsaybojio.reisje.ui.components.MenuEntry
import com.dontsaybojio.reisje.ui.components.MoreMenu
import com.dontsaybojio.reisje.ui.components.SwipeToDelete
import com.dontsaybojio.reisje.ui.components.UndoToastHost
import com.dontsaybojio.reisje.ui.components.onPressDown
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dontsaybojio.reisje.data.FetchError
import com.dontsaybojio.reisje.domain.Amsterdam
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.presentation.CardState
import com.dontsaybojio.reisje.presentation.FavouriteCard
import com.dontsaybojio.reisje.presentation.HomeContent
import com.dontsaybojio.reisje.presentation.HomeViewModel
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.action_edit
import com.dontsaybojio.reisje.resources.action_new_favourite
import com.dontsaybojio.reisje.resources.section_also_saved
import com.dontsaybojio.reisje.resources.title_settings
import com.dontsaybojio.reisje.resources.updated_at
import com.dontsaybojio.reisje.ui.components.AppBar
import com.dontsaybojio.reisje.ui.components.CountdownHero
import com.dontsaybojio.reisje.ui.components.CountdownHeroSkeleton
import com.dontsaybojio.reisje.ui.components.MessageHero
import com.dontsaybojio.reisje.ui.components.OfflineBanner
import com.dontsaybojio.reisje.ui.components.OnTopLabel
import com.dontsaybojio.reisje.ui.components.PillButton
import com.dontsaybojio.reisje.ui.components.PullToRefreshBox
import com.dontsaybojio.reisje.ui.components.ReisjeIcon
import com.dontsaybojio.reisje.ui.components.SavedRouteRow
import com.dontsaybojio.reisje.ui.components.SavedRouteRowSkeleton
import com.dontsaybojio.reisje.ui.components.SectionHeader
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.components.PillStyle
import com.dontsaybojio.reisje.ui.components.RoundIconButton
import com.dontsaybojio.reisje.ui.components.hhmm
import com.dontsaybojio.reisje.ui.components.toTrainUi
import com.dontsaybojio.reisje.ui.heroMessage
import com.dontsaybojio.reisje.ui.motion.LocalRouteShared
import com.dontsaybojio.reisje.ui.motion.RoutePart
import com.dontsaybojio.reisje.ui.motion.RouteShared
import com.dontsaybojio.reisje.ui.motion.routeShared
import com.dontsaybojio.reisje.ui.retryAction
import com.dontsaybojio.reisje.ui.statusLine
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.ui
import com.dontsaybojio.reisje.ui.theme.Spacing
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Instant

/**
 * Home (`06-home.png`): the main card for the favourite on top, "Also saved", the floating
 * "New favourite", and the states in `13-home-states.png` and `08-evening-home.png`.
 * Touch and hold a favourite for its menu; swipe an "Also saved" row to delete it. Settings is at the
 * top right; Edit comes after the last "Also saved" row.
 * In a wide window the main card and "Also saved" sit side by side (DESIGN.md §5).
 */
@Composable
fun HomeScreen(
    onOpenRoute: (Favourite) -> Unit,
    onNewFavourite: () -> Unit,
    onEdit: () -> Unit,
    onEditFavourite: (String) -> Unit,
    /** Null where there are no widgets: the menu leaves it out. */
    onAddWidget: ((String) -> Unit)?,
    onOpenSettings: () -> Unit,
    onOpenDebug: (() -> Unit)?,
    vm: HomeViewModel = koinViewModel(),
) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val content = uiState.content
    val pendingUndo = uiState.pendingUndo
    val empty = content.top == null
    val twoPane = ReisjeTheme.windowLayout.twoPane

    // The id is saved, so the dialog stays open when the phone rotates or folds.
    var confirmDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val confirmDelete = confirmDeleteId?.let { id -> (listOfNotNull(content.top) + content.others).firstOrNull { it.favourite.id == id }?.favourite }
    var lastConfirm by remember { mutableStateOf<Favourite?>(null) }
    confirmDelete?.let { lastConfirm = it }

    val actions = FavouriteActions(
        open = onOpenRoute,
        edit = { onEditFavourite(it.id) },
        addWidget = onAddWidget?.let { add -> { add(it.id) } },
        askDelete = { confirmDeleteId = it.id },
        deleteNow = { vm.delete(it.id) },
    )

    // The floating button's measured height is kept free at the end of the list, at any text size.
    var bottomBarHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val listBottom = with(density) { bottomBarHeight.toDp() } + Spacing.s16
    val scroll = rememberScrollState()
    val savedScroll = rememberScrollState()

    val barButtons: @Composable () -> Unit = {
        if (!empty && currentPlatform.hasButtonsForGestures) {
            RoundIconButton(ReisjeIcon.Refresh, stringResource(Res.string.a11y_refresh), vm::refresh)
            Spacer(Modifier.size(Spacing.s8))
        }
        SettingsButton(onOpenSettings)
    }

    Box(Modifier.fillMaxSize().background(ReisjeTheme.colors.background).screenKeys(if (twoPane) savedScroll else scroll)) {
        PullToRefreshBox(
            refreshing = uiState.refreshing,
            onRefresh = vm::refresh,
            modifier = Modifier.fillMaxSize(),
            indicatorTop = with(density) { WindowInsets.statusBars.getTop(this).toDp() },
        ) {
            KeepFocusAbove(listBottom + Spacing.s16) {
                if (twoPane) {
                    // The countdown stays in view on the left while the other routes scroll on the right.
                    TwoPane(
                        Modifier.fillMaxSize(),
                        start = {
                            Column(Modifier.fillMaxSize().verticalScroll(scroll).panePadding().padding(bottom = Spacing.s12)) {
                                AppBar(onLogoLongPress = onOpenDebug)
                                Spacer(Modifier.size(Spacing.s12))
                                Column(Modifier.padding(horizontal = Spacing.screen)) {
                                    if (empty) EmptyHomeCard(onNewFavourite) else TopFavourite(content, actions, onRetry = vm::refresh)
                                }
                            }
                        },
                        end = {
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .verticalScroll(savedScroll)
                                    .panePadding()
                                    .padding(horizontal = Spacing.screen)
                                    .padding(bottom = listBottom),
                            ) {
                                // On the app bar's line: "Also saved" when there is one, and Settings at the window's top right.
                                Row(Modifier.fillMaxWidth().heightIn(min = MinSize.touch), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.weight(1f)) {
                                        if (content.others.isNotEmpty()) SectionHeader(stringResource(Res.string.section_also_saved))
                                    }
                                    barButtons()
                                }
                                Spacer(Modifier.size(Spacing.s12))
                                when {
                                    empty -> EmptyHomeTips()
                                    content.others.isEmpty() -> DashedButton(stringResource(Res.string.action_new_favourite), ReisjeIcon.Plus, onNewFavourite)
                                    else -> SavedRows(content, actions, onEdit)
                                }
                            }
                        },
                    )
                } else {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(scroll)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .pageWidth()
                            .padding(bottom = listBottom),
                    ) {
                        AppBar(onLogoLongPress = onOpenDebug) { barButtons() }
                        Spacer(Modifier.size(Spacing.section))
                        if (empty) EmptyHome(onNewFavourite) else HomeBody(content, actions, onEdit, onRetry = vm::refresh)
                    }
                }
            }
        }

        val bottomBar: @Composable (Modifier) -> Unit = { modifier ->
            Box(
                modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .pageWidth()
                    .padding(horizontal = Spacing.screen)
                    .padding(bottom = Spacing.s16)
                    .onSizeChanged { bottomBarHeight = it.height },
                contentAlignment = Alignment.Center,
            ) {
                // The toast takes the button's place; hiding the button keeps its shadow from showing round it.
                // With one favourite in two panes, the dashed tile in the list is the way to add another.
                val floating = !empty && !(twoPane && content.others.isEmpty())
                AnimatedVisibility(pendingUndo == null && floating, enter = fadeIn(), exit = fadeOut()) {
                    PillButton(
                        stringResource(Res.string.action_new_favourite),
                        onNewFavourite,
                        icon = ReisjeIcon.Plus,
                        floating = true,
                    )
                }
                UndoToastHost(pendingUndo, onUndo = vm::undo)
            }
        }
        if (twoPane) {
            TwoPane(Modifier.fillMaxSize(), start = {}, end = { bottomBar(Modifier.align(Alignment.BottomCenter).paneMargin()) })
        } else {
            bottomBar(Modifier.align(Alignment.BottomCenter))
        }

        val shown = confirmDelete ?: lastConfirm
        DeleteFavouriteDialog(
            visible = confirmDelete != null,
            name = shown?.name?.takeIf { it.isNotBlank() },
            from = shown?.from?.name.orEmpty(),
            to = shown?.to?.name.orEmpty(),
            color = (shown?.color ?: FavouriteColorId.Blue).ui,
            onDelete = {
                confirmDelete?.let { vm.delete(it.id) }
                confirmDeleteId = null
            },
            onKeep = { confirmDeleteId = null },
        )
    }
}

/** What can be done to a favourite from Home: tap, the touch-and-hold menu, and a swipe. */
private class FavouriteActions(
    val open: (Favourite) -> Unit,
    val edit: (Favourite) -> Unit,
    val addWidget: ((Favourite) -> Unit)?,
    /** From the menu: the confirmation dialog first. */
    val askDelete: (Favourite) -> Unit,
    /** A swipe is deliberate enough: deleted at once, with Undo. */
    val deleteNow: (Favourite) -> Unit,
)

/**
 * Wraps a favourite's card or row with its touch-and-hold menu (Edit favourite · Add as widget ·
 * Delete), opened where the finger is. A right-click and Shift+F10 open it too. [content] gets the [LongPress] to pass to the card.
 */
@Composable
private fun WithFavouriteMenu(favourite: Favourite, actions: FavouriteActions, content: @Composable (LongPress) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var press by remember { mutableStateOf(IntOffset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var enterDown by remember { mutableStateOf(false) }
    var openOnRelease by remember { mutableStateOf(false) }
    // Without a finger or a pointer: in the middle of the card.
    val openByKeyboard = { press = IntOffset(size.width / 2, size.height / 2); open = true }
    val editLabel = stringResource(Res.string.action_edit_favourite)
    val deleteLabel = stringResource(Res.string.action_delete)
    val longPress = LongPress(
        label = stringResource(Res.string.a11y_more_actions),
        // Holding Enter counts too. The menu then waits until it's let go: the card has to notice that, or it stays dark.
        onLongPress = { if (enterDown) openOnRelease = true else open = true },
        actions = listOf(
            CustomAccessibilityAction(editLabel) { actions.edit(favourite); true },
            CustomAccessibilityAction(deleteLabel) { actions.askDelete(favourite); true },
        ),
    )
    val onDown = remember { { at: Offset -> press = at.round() } }
    val onSecondary = remember { { at: Offset -> press = at.round(); open = true } }
    Box(
        Modifier
            .onSizeChanged { size = it }
            .onPressDown(onDown)
            .onSecondaryClick(onSecondary)
            .onMenuKey(openByKeyboard)
            .onPreviewKeyEvent { event ->
                if (event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter) {
                    enterDown = event.type == KeyEventType.KeyDown
                    if (!enterDown && openOnRelease) openByKeyboard()
                    if (!enterDown) openOnRelease = false
                }
                false
            },
    ) {
        content(longPress)
        MoreMenu(
            expanded = open,
            onDismiss = { open = false },
            touchPoint = press,
            entries = listOfNotNull(
                MenuEntry.Item(ReisjeIcon.Pencil, editLabel) { actions.edit(favourite) },
                actions.addWidget?.let { add -> MenuEntry.Item(ReisjeIcon.Widget, stringResource(Res.string.action_add_as_widget)) { add(favourite) } },
                MenuEntry.Divider,
                MenuEntry.Item(ReisjeIcon.Trash, deleteLabel, destructive = true) { actions.askDelete(favourite) },
            ),
        )
    }
}

/** Home in one column: the main card, then "Also saved". */
@Composable
private fun HomeBody(content: HomeContent, actions: FavouriteActions, onEdit: () -> Unit, onRetry: () -> Unit) {
    Column(Modifier.padding(horizontal = Spacing.screen)) {
        TopFavourite(content, actions, onRetry)
        if (content.others.isNotEmpty()) {
            Spacer(Modifier.size(Spacing.s16))
            SectionHeader(stringResource(Res.string.section_also_saved))
            Spacer(Modifier.size(Spacing.s10))
            SavedRows(content, actions, onEdit)
        }
    }
}

/** The banner when there is one, the main card, and "Updated 08:10" when the times are old. */
@Composable
private fun TopFavourite(content: HomeContent, actions: FavouriteActions, onRetry: () -> Unit) {
    val top = content.top ?: return
    Column {
        content.banner?.let { banner ->
            OfflineBanner(
                timesFrom = banner.timesFrom.hhmmAmsterdam(),
                onRetry = onRetry,
                serverError = banner.error == FetchError.Server,
            )
            Spacer(Modifier.size(Spacing.s12))
        }
        WithFavouriteMenu(top.favourite, actions) { longPress ->
            CompositionLocalProvider(LocalRouteShared provides RouteShared(top.favourite.id)) {
                MainCard(top, content, onOpenRoute = { actions.open(top.favourite) }, onRetry = onRetry, longPress = longPress)
            }
        }
        content.updatedAt?.let {
            Spacer(Modifier.size(Spacing.s8))
            Text(
                stringResource(Res.string.updated_at, it.hhmmAmsterdam()),
                ReisjeTheme.type.meta,
                color = ReisjeTheme.colors.textSecondary,
                modifier = Modifier.padding(horizontal = Spacing.s4),
            )
        }
    }
}

@Composable
private fun SettingsButton(onClick: () -> Unit) {
    RoundIconButton(ReisjeIcon.Settings, stringResource(Res.string.title_settings), onClick)
}

/** The "Also saved" rows, then Edit for the whole list (reorder, delete, change the big countdown). */
@Composable
private fun SavedRows(content: HomeContent, actions: FavouriteActions, onEdit: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s10)) {
        content.others.forEach { card ->
            key(card.favourite.id) {
                SwipeToDelete(stringResource(Res.string.action_delete), onDelete = { actions.deleteNow(card.favourite) }) {
                    WithFavouriteMenu(card.favourite, actions) { longPress ->
                        CompositionLocalProvider(LocalRouteShared provides RouteShared(card.favourite.id)) {
                            SavedRow(card, onClick = { actions.open(card.favourite) }, longPress = longPress)
                        }
                    }
                }
            }
        }
        PillButton(stringResource(Res.string.action_edit), onEdit, Modifier.fillMaxWidth(), style = PillStyle.Secondary, icon = ReisjeIcon.Pencil)
    }
}

/**
 * The main card in whichever state it's in. When the train on it changes (the one leaving has gone,
 * or another favourite moves on top) the new card slides up into place, unless motion is reduced.
 * Opening Route grows the card into Route's header; the shared bounds sit outside the
 * [AnimatedContent] so there's one card to grow, whichever state it's in.
 */
@Composable
private fun MainCard(top: FavouriteCard, content: HomeContent, onOpenRoute: () -> Unit, onRetry: () -> Unit, longPress: LongPress) {
    val reduceMotion = ReisjeTheme.reduceMotion
    AnimatedContent(
        targetState = top,
        modifier = Modifier.routeShared(RoutePart.Container),
        contentKey = { card ->
            val trainKey = (card.state as? CardState.Trains)?.first?.departure?.plannedDeparture
            "${card.favourite.id}/${card.state::class.simpleName}/$trainKey"
        },
        transitionSpec = {
            if (reduceMotion) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                (slideInVertically(tween(320)) { it / 4 } + fadeIn(tween(240))) togetherWith
                    (slideOutVertically(tween(240)) { -it / 6 } + fadeOut(tween(160))) using SizeTransform(clip = false)
            }
        },
        label = "main card",
    ) { card ->
        val f = card.favourite
        val color = f.color.ui
        val name = f.name.takeIf { it.isNotBlank() }
        val onTopBadge: (@Composable () -> Unit)? = content.onTopRule?.let { rule -> { OnTopLabel(rule.start, rule.end) } }
        when (val state = card.state) {
            CardState.Loading -> CountdownHeroSkeleton(color)
            is CardState.Trains -> CountdownHero(
                name = name,
                from = f.from.name,
                to = f.to.name,
                color = color,
                train = state.first.toTrainUi(),
                nextTrains = state.next.map { it.toTrainUi() },
                onClick = onOpenRoute,
                estimated = state.estimated,
                badge = onTopBadge.takeUnless { state.estimated },
                longPress = longPress,
                countdownSize = if (ReisjeTheme.windowLayout.smallCountdown) CountdownSize.L else CountdownSize.XL,
            )
            else -> MessageHero(
                name = name,
                from = f.from.name,
                to = f.to.name,
                color = color,
                message = heroMessage(state),
                onClick = onOpenRoute,
                action = retryAction(state, onRetry),
                badge = onTopBadge,
                longPress = longPress,
            )
        }
    }
}

@Composable
private fun SavedRow(card: FavouriteCard, onClick: () -> Unit, longPress: LongPress) {
    val f = card.favourite
    val name = f.name.takeIf { it.isNotBlank() }
    when (val state = card.state) {
        CardState.Loading -> SavedRouteRowSkeleton(f.color.ui)
        is CardState.Trains -> SavedRouteRow(name, f.from.compactName, f.to.compactName, f.color.ui, state.first.toTrainUi(), onClick, longPress = longPress)
        else -> SavedRouteRow(name, f.from.compactName, f.to.compactName, f.color.ui, train = null, onClick = onClick, status = statusLine(state), longPress = longPress)
    }
}

internal fun Instant.hhmmAmsterdam(): String = toLocalDateTime(Amsterdam).time.hhmm()
