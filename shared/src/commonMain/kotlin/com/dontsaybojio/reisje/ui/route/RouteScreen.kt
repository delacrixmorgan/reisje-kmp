package com.dontsaybojio.reisje.ui.route

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.saveable.rememberSaveable
import com.dontsaybojio.reisje.data.FetchError
import com.dontsaybojio.reisje.platform.currentPlatform
import com.dontsaybojio.reisje.ui.components.TwoPane
import com.dontsaybojio.reisje.ui.components.pageWidth
import com.dontsaybojio.reisje.ui.components.paneMargin
import com.dontsaybojio.reisje.ui.components.panePadding
import com.dontsaybojio.reisje.ui.components.screenKeys
import com.dontsaybojio.reisje.ui.theme.windowLayout
import com.dontsaybojio.reisje.presentation.CardState
import com.dontsaybojio.reisje.presentation.LaterPages
import com.dontsaybojio.reisje.presentation.ReverseTarget
import com.dontsaybojio.reisje.presentation.RouteContent
import com.dontsaybojio.reisje.presentation.RouteSubject
import com.dontsaybojio.reisje.presentation.RouteViewModel
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.action_add_as_widget
import com.dontsaybojio.reisje.resources.action_delete
import com.dontsaybojio.reisje.resources.action_edit_favourite
import com.dontsaybojio.reisje.resources.action_retry
import com.dontsaybojio.reisje.resources.action_show_later_trains
import com.dontsaybojio.reisje.resources.later_failed
import com.dontsaybojio.reisje.resources.later_none
import com.dontsaybojio.reisje.resources.section_later
import com.dontsaybojio.reisje.resources.updated_at
import com.dontsaybojio.reisje.ui.components.DeleteFavouriteDialog
import com.dontsaybojio.reisje.ui.components.DepartureList
import com.dontsaybojio.reisje.ui.components.DepartureListSkeleton
import com.dontsaybojio.reisje.ui.components.MenuEntry
import com.dontsaybojio.reisje.ui.components.MoreMenu
import com.dontsaybojio.reisje.ui.components.OfflineBanner
import com.dontsaybojio.reisje.ui.components.PillButton
import com.dontsaybojio.reisje.ui.components.PillStyle
import com.dontsaybojio.reisje.ui.components.PullToRefreshBox
import com.dontsaybojio.reisje.ui.components.ReisjeIcon
import com.dontsaybojio.reisje.ui.components.RouteHeader
import com.dontsaybojio.reisje.ui.components.SectionHeader
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.components.toTrainUi
import com.dontsaybojio.reisje.ui.heroMessage
import com.dontsaybojio.reisje.ui.home.hhmmAmsterdam
import com.dontsaybojio.reisje.ui.motion.LocalRouteShared
import com.dontsaybojio.reisje.ui.motion.RouteShared
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Spacing
import com.dontsaybojio.reisje.ui.ui
import org.jetbrains.compose.resources.stringResource

/**
 * Route (`07a`–`07c`): the coloured header with the countdown, the "Later" list, "Show later trains",
 * Reverse and the ··· menu. Goes back on its own when the favourite is deleted.
 * In a wide window the header is a card beside the list (DESIGN.md §5).
 */
@Composable
fun RouteScreen(
    vm: RouteViewModel,
    onBack: () -> Unit,
    onReverse: (ReverseTarget) -> Unit,
    onEditFavourite: (String) -> Unit,
    /** Null where there are no widgets: the menu leaves it out. */
    onAddWidget: ((String) -> Unit)?,
    /** Whether the coloured header is behind the status bar; false once it has scrolled away. */
    onHeaderAtTop: (Boolean) -> Unit,
) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val subject = uiState.subject
    val content = uiState.content

    // Keep drawing the last subject while the screen animates away after a delete.
    val last = remember { arrayOfNulls<RouteSubject>(1) }
    subject?.let { last[0] = it }
    LaunchedEffect(subject == null) { if (subject == null) onBack() }
    val s = subject ?: last[0] ?: return

    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var bottomBarHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val color = s.color.ui
    val hasList = content.header is CardState.Trains || content.header is CardState.NoMoreToday

    // The new trains can land behind the pinned button, so scroll to them once they are in.
    val layout = ReisjeTheme.windowLayout
    val twoPane = layout.twoPane
    // The full-width buttons are centred on the screen, not in what iPhone Duo's side status bar leaves free: they sit
    // well below it. In a low window the side insets are a camera cut-out or rounded corners, so they count there.
    val buttonSides = if (twoPane || layout.short) WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal) else WindowInsets()
    val pageScroll = rememberScrollState()
    val listScroll = rememberScrollState()
    val scroll = if (twoPane) listScroll else pageScroll
    var bodyTop by remember { mutableIntStateOf(0) }
    var listBottom by remember { mutableIntStateOf(0) }
    var reveal by remember { mutableStateOf<Reveal?>(null) }
    val statusBar = WindowInsets.statusBars.getTop(density)
    LaunchedEffect(reveal, content.pages, scroll) {
        val r = reveal ?: return@LaunchedEffect
        if (content.pages == r.pages || content.pages.loading) return@LaunchedEffect
        withFrameNanos { } // The new rows are measured by the next frame.
        // As far as the end of the list, but never past the first new train.
        val target = minOf(scroll.maxValue, r.oldBottom - statusBar)
        if (target > scroll.value) scroll.animateScrollTo(target)
        reveal = null
    }

    // Beside the list, the header is a card that never scrolls under the status bar.
    val statusBarBottom = if (!layout.short && WindowInsets.safeDrawing.getRight(density, LayoutDirection.Ltr) > 0) {
        with(density) { SideStatusBarBottom.roundToPx() }
    } else {
        statusBar
    }
    val headerAtTop by remember(statusBarBottom, twoPane) { derivedStateOf { twoPane || bodyTop == 0 || pageScroll.value < bodyTop - statusBarBottom } }
    LaunchedEffect(headerAtTop) { onHeaderAtTop(headerAtTop) }

    Box(Modifier.fillMaxSize().background(ReisjeTheme.colors.background).screenKeys(scroll)) {
        PullToRefreshBox(
            refreshing = uiState.refreshing,
            onRefresh = vm::refresh,
            modifier = Modifier.fillMaxSize(),
            indicatorTop = with(density) { WindowInsets.statusBars.getTop(this).toDp() },
        ) {
            val listBottomPadding = with(density) { bottomBarHeight.toDp() } + Spacing.s16 + Spacing.s16
            val routeHeader: @Composable () -> Unit = {
                val header = content.header
                val train = (header as? CardState.Trains)?.first?.toTrainUi()
                // The tapped Home card grows into this header (ui/motion/SharedTransitions.kt).
                CompositionLocalProvider(LocalRouteShared provides RouteShared(s.favouriteId, reversed = s.isTemporary)) {
                    RouteHeader(
                        name = s.name,
                        from = s.from.name,
                        to = s.to.name,
                        color = color,
                        train = train,
                        onBack = onBack,
                        onMore = if (s.isTemporary) null else ({ menuOpen = true }),
                        onReverse = { vm.reverseTarget()?.let(onReverse) },
                        menuOpen = menuOpen,
                        estimated = (header as? CardState.Trains)?.estimated == true,
                        message = if (train == null && header != CardState.Loading) heroMessage(header) else null,
                        card = twoPane,
                        onRefresh = if (currentPlatform.hasButtonsForGestures) vm::refresh else null,
                        menu = {
                            MoreMenu(
                                expanded = menuOpen,
                                onDismiss = { menuOpen = false },
                                entries = listOfNotNull(
                                    MenuEntry.Item(ReisjeIcon.Pencil, stringResource(Res.string.action_edit_favourite)) { onEditFavourite(s.favouriteId) },
                                    onAddWidget?.let { add -> MenuEntry.Item(ReisjeIcon.Widget, stringResource(Res.string.action_add_as_widget)) { add(s.favouriteId) } },
                                    MenuEntry.Divider,
                                    MenuEntry.Item(ReisjeIcon.Trash, stringResource(Res.string.action_delete), destructive = true) { confirmDelete = true },
                                ),
                            )
                        },
                    )
                }
            }
            val body: @Composable (Modifier) -> Unit = { modifier ->
                Column(modifier.onPlaced { bodyTop = it.boundsInParent().top.toInt() }.padding(horizontal = Spacing.screen)) {
                    RouteBody(
                        content, hasList,
                        onRetry = vm::refresh,
                        listModifier = Modifier.onPlaced { listBottom = it.boundsInParent().bottom.toInt() },
                    )
                }
            }
            if (twoPane) {
                // The countdown stays in view on the left while the later trains scroll on the right.
                TwoPane(
                    Modifier.fillMaxSize(),
                    start = {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(pageScroll)
                                .panePadding()
                                .padding(horizontal = Spacing.screen)
                                .padding(bottom = Spacing.s12),
                        ) { routeHeader() }
                    },
                    end = {
                        Column(
                            Modifier.fillMaxSize().verticalScroll(listScroll).panePadding().padding(bottom = listBottomPadding),
                        ) { body(Modifier) }
                    },
                )
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(pageScroll)
                        .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                        .padding(bottom = listBottomPadding),
                ) {
                    routeHeader()
                    // After a failure the body is only the Retry button.
                    val sides = if (content.header is CardState.Failed) buttonSides else WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                    body(Modifier.windowInsetsPadding(sides).pageWidth())
                }
            }
        }

        if (hasList && content.later.isNotEmpty()) {
            val background = ReisjeTheme.colors.background
            val showLater: @Composable (Modifier) -> Unit = { modifier ->
                Box(
                    modifier
                        .fillMaxWidth()
                        // The list fades out above the button: both are white, so they would run together.
                        .drawBehind {
                            val fade = Spacing.s16.toPx()
                            drawRect(Brush.verticalGradient(listOf(background.copy(alpha = 0f), background), endY = fade))
                        }
                        .windowInsetsPadding(buttonSides)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                        .pageWidth()
                        .padding(horizontal = Spacing.screen)
                        .padding(vertical = Spacing.s16)
                        .onSizeChanged { bottomBarHeight = it.height },
                ) {
                    val pages = content.pages
                    PillButton(
                        stringResource(if (pages.expanded && pages.error != null) Res.string.action_retry else Res.string.action_show_later_trains),
                        onClick = {
                            reveal = Reveal(pages, oldBottom = bodyTop + listBottom)
                            vm.showLater()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        style = PillStyle.Secondary,
                        enabled = !pages.expanded || !(pages.loading || pages.endReached),
                    )
                }
            }
            if (twoPane) {
                TwoPane(Modifier.fillMaxSize(), start = {}, end = { showLater(Modifier.align(Alignment.BottomCenter).paneMargin()) })
            } else {
                showLater(Modifier.align(Alignment.BottomCenter))
            }
        }

        DeleteFavouriteDialog(
            visible = confirmDelete,
            name = s.name,
            from = s.from.name,
            to = s.to.name,
            color = color,
            onDelete = { confirmDelete = false; vm.delete() },
            onKeep = { confirmDelete = false },
        )
    }
}

/**
 * iPhone Duo keeps its clock and status icons down the right side, not along the top. The insets give their
 * width but not how far down they reach, which is what decides when the header has scrolled away from them.
 */
private val SideStatusBarBottom = 160.dp

/** A tap on "Show later trains": the [pages] at that moment, and where the list ended ([oldBottom], px from the top). */
private class Reveal(val pages: LaterPages, val oldBottom: Int)

@Composable
private fun RouteBody(
    content: RouteContent,
    hasList: Boolean,
    onRetry: () -> Unit,
    listModifier: Modifier,
) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    if (!ReisjeTheme.windowLayout.twoPane) Spacer(Modifier.size(Spacing.s16))
    content.banner?.let { banner ->
        OfflineBanner(banner.timesFrom.hhmmAmsterdam(), onRetry, serverError = banner.error == FetchError.Server)
        Spacer(Modifier.size(Spacing.s16))
    }
    when {
        content.header == CardState.Loading -> {
            SectionHeader(stringResource(Res.string.section_later))
            Spacer(Modifier.size(Spacing.s10))
            DepartureListSkeleton()
        }
        content.header is CardState.Failed -> {
            PillButton(stringResource(Res.string.action_retry), onRetry, Modifier.fillMaxWidth(), style = PillStyle.Secondary)
        }
        hasList && content.later.isNotEmpty() -> {
            SectionHeader(stringResource(Res.string.section_later))
            Spacer(Modifier.size(Spacing.s10))
            DepartureList(content.later.map { it.toTrainUi() }, listModifier)
            content.updatedAt?.let {
                Spacer(Modifier.size(Spacing.s8))
                Text(stringResource(Res.string.updated_at, it.hhmmAmsterdam()), type.meta, color = colors.textSecondary, modifier = Modifier.padding(horizontal = Spacing.s4))
            }
            val pages = content.pages
            if (pages.expanded) {
                val note = when {
                    pages.error != null -> Res.string.later_failed
                    pages.endReached -> Res.string.later_none
                    else -> null
                }
                note?.let {
                    Spacer(Modifier.size(Spacing.s12))
                    Text(stringResource(it), type.meta, color = colors.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
