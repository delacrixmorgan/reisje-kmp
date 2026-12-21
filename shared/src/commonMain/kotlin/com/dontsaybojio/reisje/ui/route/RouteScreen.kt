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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dontsaybojio.reisje.data.FetchError
import com.dontsaybojio.reisje.presentation.CardState
import com.dontsaybojio.reisje.presentation.ReverseTarget
import com.dontsaybojio.reisje.presentation.RouteContent
import com.dontsaybojio.reisje.presentation.RouteSubject
import com.dontsaybojio.reisje.presentation.RouteViewModel
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.action_add_as_widget
import com.dontsaybojio.reisje.resources.action_delete
import com.dontsaybojio.reisje.resources.action_edit_favourite
import com.dontsaybojio.reisje.resources.action_retry
import com.dontsaybojio.reisje.resources.action_show_fewer_trains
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
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Spacing
import com.dontsaybojio.reisje.ui.ui
import org.jetbrains.compose.resources.stringResource

/**
 * Route (`07a`–`07c`): the coloured header with the countdown, the "Later" list, "Show later trains",
 * Reverse and the ··· menu. Goes back on its own when the favourite is deleted.
 */
@Composable
fun RouteScreen(
    vm: RouteViewModel,
    onBack: () -> Unit,
    onReverse: (ReverseTarget) -> Unit,
    onEditFavourite: (String) -> Unit,
    onAddWidget: (String) -> Unit,
) {
    val subject by vm.subject.collectAsStateWithLifecycle()
    val content by vm.content.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()

    // Keep drawing the last subject while the screen animates away after a delete.
    val last = remember { arrayOfNulls<RouteSubject>(1) }
    subject?.let { last[0] = it }
    LaunchedEffect(subject == null) { if (subject == null) onBack() }
    val s = subject ?: last[0] ?: return

    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var bottomBarHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val color = s.color.ui
    val hasList = content.header is CardState.Trains || content.header is CardState.NoMoreToday

    Box(Modifier.fillMaxSize().background(ReisjeTheme.colors.background)) {
        PullToRefreshBox(
            refreshing = refreshing,
            onRefresh = vm::refresh,
            modifier = Modifier.fillMaxSize(),
            indicatorTop = with(density) { WindowInsets.statusBars.getTop(this).toDp() },
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = with(density) { bottomBarHeight.toDp() } + Spacing.s16 + Spacing.s16),
            ) {
                val header = content.header
                val train = (header as? CardState.Trains)?.first?.toTrainUi()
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
                    menu = {
                        MoreMenu(
                            expanded = menuOpen,
                            onDismiss = { menuOpen = false },
                            entries = listOf(
                                MenuEntry.Item(ReisjeIcon.Pencil, stringResource(Res.string.action_edit_favourite)) { onEditFavourite(s.favouriteId) },
                                MenuEntry.Item(ReisjeIcon.Widget, stringResource(Res.string.action_add_as_widget)) { onAddWidget(s.favouriteId) },
                                MenuEntry.Divider,
                                MenuEntry.Item(ReisjeIcon.Trash, stringResource(Res.string.action_delete), destructive = true) { confirmDelete = true },
                            ),
                        )
                    },
                )
                Column(Modifier.padding(horizontal = Spacing.screen)) {
                    RouteBody(content, hasList, onRetry = vm::refresh, onLoadMore = vm::loadNextPage)
                }
            }
        }

        if (hasList && content.later.isNotEmpty()) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = Spacing.screen)
                    .padding(bottom = Spacing.s16)
                    .onSizeChanged { bottomBarHeight = it.height },
            ) {
                val expanded = content.pages.expanded
                PillButton(
                    stringResource(if (expanded) Res.string.action_show_fewer_trains else Res.string.action_show_later_trains),
                    onClick = if (expanded) vm::showFewer else vm::showLater,
                    modifier = Modifier.fillMaxWidth(),
                    style = PillStyle.Secondary,
                )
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

@Composable
private fun RouteBody(content: RouteContent, hasList: Boolean, onRetry: () -> Unit, onLoadMore: () -> Unit) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    Spacer(Modifier.size(Spacing.s16))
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
            DepartureList(content.later.map { it.toTrainUi() })
            content.updatedAt?.let {
                Spacer(Modifier.size(Spacing.s8))
                Text(stringResource(Res.string.updated_at, it.hhmmAmsterdam()), type.meta, color = colors.textSecondary, modifier = Modifier.padding(horizontal = Spacing.s4))
            }
            val pages = content.pages
            if (pages.expanded) {
                Spacer(Modifier.size(Spacing.s12))
                when {
                    pages.error != null -> {
                        Text(stringResource(Res.string.later_failed), type.meta, color = colors.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.size(Spacing.s8))
                        PillButton(stringResource(Res.string.action_retry), onLoadMore, Modifier.fillMaxWidth(), style = PillStyle.Secondary)
                    }
                    pages.endReached -> Text(
                        stringResource(Res.string.later_none), type.meta, color = colors.textSecondary,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.s8),
                    )
                    else -> PillButton(
                        stringResource(Res.string.action_show_later_trains), onLoadMore, Modifier.fillMaxWidth(),
                        style = PillStyle.Secondary, enabled = !pages.loading,
                    )
                }
            }
        }
    }
}
