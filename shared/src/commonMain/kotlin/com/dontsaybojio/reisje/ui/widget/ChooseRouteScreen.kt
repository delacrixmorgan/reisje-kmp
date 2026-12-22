package com.dontsaybojio.reisje.ui.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.union
import com.dontsaybojio.reisje.data.FavouritesRepository
import com.dontsaybojio.reisje.data.SettingsRepository
import com.dontsaybojio.reisje.ui.components.pageWidth
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.platform.StatusBarIcons
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.action_open_reisje
import com.dontsaybojio.reisje.resources.cd_close
import com.dontsaybojio.reisje.resources.title_widget_route
import com.dontsaybojio.reisje.resources.widget_route_empty
import com.dontsaybojio.reisje.resources.widget_route_intro
import com.dontsaybojio.reisje.ui.components.Divider
import com.dontsaybojio.reisje.ui.components.FavouriteTile
import com.dontsaybojio.reisje.ui.components.Icon
import com.dontsaybojio.reisje.ui.components.ListCard
import com.dontsaybojio.reisje.ui.components.PageTitleBar
import com.dontsaybojio.reisje.ui.components.PillButton
import com.dontsaybojio.reisje.ui.components.ReisjeIcon
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.components.routeText
import com.dontsaybojio.reisje.ui.components.tapTarget
import com.dontsaybojio.reisje.ui.theme.MinSize
import com.dontsaybojio.reisje.ui.theme.AppAppearance
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.Spacing
import com.dontsaybojio.reisje.ui.ui
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatform

/**
 * Android's widget settings: which route a widget shows. Opens when a widget is added from the
 * launcher's widget list, from the widget's own "Reconfigure" and from a widget whose route was
 * deleted. iOS does the same with the widget's Edit menu (App Intents), so this screen is Android only.
 */
@Composable
fun ChooseRouteScreen(
    favourites: List<Favourite>,
    selectedId: String?,
    onPick: (String) -> Unit,
    onClose: () -> Unit,
    onOpenApp: () -> Unit,
) {
    val colors = ReisjeTheme.colors
    Column(
        Modifier.fillMaxSize().background(colors.background).windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets(top = Spacing.s12))).verticalScroll(rememberScrollState()).pageWidth(),
    ) {
        PageTitleBar(
            title = stringResource(Res.string.title_widget_route),
            navigationIcon = ReisjeIcon.Close,
            navigationLabel = stringResource(Res.string.cd_close),
            onNavigate = onClose,
        )
        Column(Modifier.padding(Spacing.screen), verticalArrangement = Arrangement.spacedBy(Spacing.s16)) {
            if (favourites.isEmpty()) {
                Text(stringResource(Res.string.widget_route_empty), ReisjeTheme.type.body, color = colors.textBody)
                PillButton(stringResource(Res.string.action_open_reisje), onClick = onOpenApp, modifier = Modifier.fillMaxWidth())
                return@Column
            }
            Text(stringResource(Res.string.widget_route_intro), ReisjeTheme.type.body, color = colors.textBody)
            ListCard {
                favourites.forEachIndexed { i, f ->
                    if (i > 0) Divider(inset = Spacing.s16)
                    RouteChoice(f, selected = f.id == selectedId, onClick = { onPick(f.id) })
                }
            }
        }
    }
}

@Composable
private fun RouteChoice(f: Favourite, selected: Boolean, onClick: () -> Unit) {
    val colors = ReisjeTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = MinSize.savedRouteRow)
            .tapTarget(Shapes.card, inside = true)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics(mergeDescendants = true) { this.selected = selected }
            .padding(horizontal = Spacing.s16, vertical = Spacing.s12),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FavouriteTile(f.color.ui)
        Column(Modifier.weight(1f)) {
            if (f.name.isNotBlank()) Text(f.name, ReisjeTheme.type.caption, color = colors.textSecondary)
            Text(routeText(f.from.compactName, f.to.compactName), ReisjeTheme.type.routeNameSmall)
        }
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            if (selected) Icon(ReisjeIcon.Check, contentDescription = null, tint = colors.textPrimary)
        }
    }
}

/**
 * [ChooseRouteScreen] for a host activity (androidApp's widget settings): the user's favourites
 * from the app's own graph (`initKoin` must have run), in the Reisje theme.
 */
@Composable
fun WidgetRoutePicker(selectedId: String?, onPick: (String) -> Unit, onClose: () -> Unit, onOpenApp: () -> Unit) {
    val repository = remember { KoinPlatform.getKoin().get<FavouritesRepository>() }
    val ready by repository.ready.collectAsStateWithLifecycle()
    val favourites by repository.favourites.collectAsStateWithLifecycle()
    val settings = remember { KoinPlatform.getKoin().get<SettingsRepository>() }
    val settingsReady by settings.ready.collectAsStateWithLifecycle()
    val appSettings by settings.settings.collectAsStateWithLifecycle()
    AppAppearance(appSettings) {
        StatusBarIcons(light = ReisjeTheme.colors.isDark)
        if (!ready || !settingsReady) {
            Spacer(Modifier.fillMaxSize().background(ReisjeTheme.colors.background))
        } else {
            ChooseRouteScreen(favourites, selectedId, onPick, onClose, onOpenApp)
        }
    }
}
