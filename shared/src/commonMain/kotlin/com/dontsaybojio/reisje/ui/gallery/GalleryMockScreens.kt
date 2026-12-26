package com.dontsaybojio.reisje.ui.gallery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.action_edit
import com.dontsaybojio.reisje.resources.action_new_favourite
import com.dontsaybojio.reisje.resources.action_show_later_trains
import com.dontsaybojio.reisje.resources.section_also_saved
import com.dontsaybojio.reisje.resources.section_later
import com.dontsaybojio.reisje.resources.undo_deleted
import com.dontsaybojio.reisje.resources.title_settings
import com.dontsaybojio.reisje.ui.components.AppBar
import com.dontsaybojio.reisje.ui.components.CountdownHero
import com.dontsaybojio.reisje.ui.components.DeleteFavouriteDialog
import com.dontsaybojio.reisje.ui.components.DepartureList
import com.dontsaybojio.reisje.ui.components.PillButton
import com.dontsaybojio.reisje.ui.components.PillStyle
import com.dontsaybojio.reisje.ui.components.ReisjeIcon
import com.dontsaybojio.reisje.ui.components.RoundIconButton
import com.dontsaybojio.reisje.ui.components.RouteHeader
import com.dontsaybojio.reisje.ui.components.SavedRouteRow
import com.dontsaybojio.reisje.ui.components.SectionHeader
import com.dontsaybojio.reisje.ui.components.UndoToast
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.Spacing
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * `06-home.png`, assembled from phase 1 components with the screenshot's sample times. Settings and Edit
 * moved since that picture was made: Settings is at the top right, Edit below "Also saved".
 */
@Composable
fun HomeMockScreen(settings: GallerySettings) {
    GalleryFrame(settings) {
        ScreenBackground {
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 96.dp),
            ) {
                AppBar { RoundIconButton(ReisjeIcon.Settings, stringResource(Res.string.title_settings), {}) }
                Spacer(Modifier.size(Spacing.section))
                CountdownHero(
                    name = "To work",
                    from = "Zaandam",
                    to = "Amsterdam Centraal",
                    color = FavouriteColor.Blue,
                    train = Sample.hero,
                    nextTrains = Sample.heroNext,
                    onClick = {},
                    modifier = Modifier.padding(horizontal = Spacing.screen),
                )
                Spacer(Modifier.size(Spacing.s16))
                Column(Modifier.padding(horizontal = Spacing.screen), verticalArrangement = Arrangement.spacedBy(Spacing.s10)) {
                    SectionHeader(stringResource(Res.string.section_also_saved))
                    SavedRouteRow("Home", "Amsterdam C.", "Zaandam", FavouriteColor.Orange, Sample.home, onClick = {})
                    SavedRouteRow("Airport", "Zaandam", "Schiphol", FavouriteColor.Green, Sample.airport, onClick = {})
                    PillButton(stringResource(Res.string.action_edit), {}, Modifier.fillMaxWidth(), style = PillStyle.Secondary, icon = ReisjeIcon.Pencil)
                }
            }
            PillButton(
                stringResource(Res.string.action_new_favourite),
                {},
                Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = Spacing.s16),
                icon = ReisjeIcon.Plus,
                floating = true,
            )
        }
    }
}

/**
 * `07a-route.png`. The ··· menu opens `07b`; its Delete opens the confirmation (`12`) and then the
 * Undo toast, which goes away after 5 seconds.
 */
@Composable
fun RouteMockScreen(settings: GallerySettings, onBack: () -> Unit) {
    GalleryFrame(settings) {
        var menuOpen by remember { mutableStateOf(false) }
        var confirmOpen by remember { mutableStateOf(false) }
        var undoVisible by remember { mutableStateOf(false) }
        LaunchedEffect(undoVisible) {
            if (undoVisible) {
                delay(5_000)
                undoVisible = false
            }
        }
        ScreenBackground {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 110.dp),
            ) {
                RouteHeader(
                    name = "To work",
                    from = "Zaandam",
                    to = "Amsterdam Centraal",
                    color = FavouriteColor.Blue,
                    train = Sample.hero,
                    onBack = onBack,
                    onMore = { menuOpen = true },
                    onReverse = {},
                    menuOpen = menuOpen,
                    menu = { RouteMenu(menuOpen, onDismiss = { menuOpen = false }, onDelete = { confirmOpen = true }) },
                )
                Spacer(Modifier.size(Spacing.s16))
                SectionHeader(stringResource(Res.string.section_later), Modifier.padding(horizontal = Spacing.screen))
                Spacer(Modifier.size(Spacing.s10))
                DepartureList(Sample.later, Modifier.padding(horizontal = Spacing.screen))
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = Spacing.screen)
                    .padding(bottom = Spacing.s16),
            ) {
                PillButton(stringResource(Res.string.action_show_later_trains), {}, Modifier.fillMaxWidth(), style = PillStyle.Secondary)
                AnimatedVisibility(undoVisible, enter = fadeIn(), exit = fadeOut()) {
                    UndoToast(stringResource(Res.string.undo_deleted, "To work"), onUndo = { undoVisible = false })
                }
            }
            DeleteFavouriteDialog(
                visible = confirmOpen,
                name = "To work",
                from = "Zaandam",
                to = "Amsterdam Centraal",
                color = FavouriteColor.Blue,
                onDelete = { confirmOpen = false; undoVisible = true },
                onKeep = { confirmOpen = false },
            )
        }
    }
}
