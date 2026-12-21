package com.dontsaybojio.reisje.ui.gallery

import kotlinx.datetime.toInstant
import kotlinx.datetime.LocalDateTime
import com.dontsaybojio.reisje.ui.widget.WidgetRouteUi
import com.dontsaybojio.reisje.ui.widget.SmallWidget
import com.dontsaybojio.reisje.ui.widget.MediumWidget
import com.dontsaybojio.reisje.ui.widget.LockScreenWidgets
import com.dontsaybojio.reisje.domain.Amsterdam
import com.dontsaybojio.reisje.domain.WidgetSnapshot
import com.dontsaybojio.reisje.domain.WidgetCountdown
import com.dontsaybojio.reisje.domain.WidgetContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.domain.StationEnd
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.action_add_as_widget
import com.dontsaybojio.reisje.resources.action_delete
import com.dontsaybojio.reisje.resources.action_delete_favourite
import com.dontsaybojio.reisje.resources.action_done
import com.dontsaybojio.reisje.resources.action_edit
import com.dontsaybojio.reisje.resources.action_edit_favourite
import com.dontsaybojio.reisje.resources.action_keep_it
import com.dontsaybojio.reisje.resources.action_new_favourite
import com.dontsaybojio.reisje.resources.action_save_favourite
import com.dontsaybojio.reisje.resources.action_show_later_trains
import com.dontsaybojio.reisje.resources.badge_big_countdown
import com.dontsaybojio.reisje.resources.badge_estimated
import com.dontsaybojio.reisje.resources.cd_back
import com.dontsaybojio.reisje.resources.cd_close
import com.dontsaybojio.reisje.resources.cd_more
import com.dontsaybojio.reisje.resources.cd_swap_stations
import com.dontsaybojio.reisje.resources.section_also_saved
import com.dontsaybojio.reisje.resources.section_later
import com.dontsaybojio.reisje.resources.tag_nearest
import com.dontsaybojio.reisje.resources.toggle_also_save_way_back
import com.dontsaybojio.reisje.resources.undo_deleted
import com.dontsaybojio.reisje.ui.components.Badge
import com.dontsaybojio.reisje.ui.components.ColourPicker
import com.dontsaybojio.reisje.ui.components.CountdownHero
import com.dontsaybojio.reisje.ui.components.CountdownHeroSkeleton
import com.dontsaybojio.reisje.ui.components.DayButtons
import com.dontsaybojio.reisje.ui.components.DeleteFavouriteDialog
import com.dontsaybojio.reisje.ui.components.DepartureList
import com.dontsaybojio.reisje.ui.components.DestructiveTextButton
import com.dontsaybojio.reisje.ui.components.Divider
import com.dontsaybojio.reisje.ui.components.FavouriteTile
import com.dontsaybojio.reisje.ui.components.Icon
import com.dontsaybojio.reisje.ui.components.ListCard
import com.dontsaybojio.reisje.ui.components.LogoTile
import com.dontsaybojio.reisje.ui.components.MenuEntry
import com.dontsaybojio.reisje.ui.components.MoreMenu
import com.dontsaybojio.reisje.ui.components.NameChip
import com.dontsaybojio.reisje.ui.components.OfflineBanner
import com.dontsaybojio.reisje.ui.components.PageTitleBar
import com.dontsaybojio.reisje.ui.components.PillButton
import com.dontsaybojio.reisje.ui.components.PillStyle
import com.dontsaybojio.reisje.ui.components.ReisjeIcon
import com.dontsaybojio.reisje.ui.components.RoundButtonStyle
import com.dontsaybojio.reisje.ui.components.RoundIconButton
import com.dontsaybojio.reisje.ui.components.RouteHeader
import com.dontsaybojio.reisje.ui.components.SavedRouteRow
import com.dontsaybojio.reisje.ui.components.SavedRouteRowSkeleton
import com.dontsaybojio.reisje.ui.components.SectionHeader
import com.dontsaybojio.reisje.ui.components.StationRouteField
import com.dontsaybojio.reisje.ui.components.Tag
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.components.TextPill
import com.dontsaybojio.reisje.ui.components.TextPillStyle
import com.dontsaybojio.reisje.ui.components.Toggle
import com.dontsaybojio.reisje.ui.components.ToggleRow
import com.dontsaybojio.reisje.ui.components.TrainTypeChip
import com.dontsaybojio.reisje.ui.components.UndoToast
import com.dontsaybojio.reisje.ui.components.AppBar
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.LocalContentColor
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.Spacing
import kotlinx.datetime.DayOfWeek
import com.dontsaybojio.reisje.resources.action_retry
import com.dontsaybojio.reisje.resources.state_first_train_tomorrow
import com.dontsaybojio.reisje.resources.state_no_more_trains
import com.dontsaybojio.reisje.resources.state_no_trains_title
import com.dontsaybojio.reisje.resources.state_offline_body
import com.dontsaybojio.reisje.resources.state_offline_title
import com.dontsaybojio.reisje.ui.components.DepartureListSkeleton
import com.dontsaybojio.reisje.ui.components.HeroAction
import com.dontsaybojio.reisje.ui.components.HeroMessage
import com.dontsaybojio.reisje.ui.components.MessageHero
import com.dontsaybojio.reisje.ui.components.OnTopLabel
import com.dontsaybojio.reisje.ui.components.TrainUi
import com.dontsaybojio.reisje.ui.components.rideText
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/**
 * Debug builds only: every phase 1 component, switchable between light and dark and up to the
 * largest text size. "Home" and "Route" open full-screen mock-ups of `06-home.png` and `07a-route.png`.
 */
@Composable
fun ComponentGalleryScreen(
    settings: GallerySettings,
    onSettingsChange: (GallerySettings) -> Unit,
    onBack: () -> Unit,
    onOpenHome: () -> Unit,
    onOpenRoute: () -> Unit,
) {
    GalleryFrame(settings) {
        var dialogOpen by remember { mutableStateOf(false) }
        Box(Modifier.fillMaxSize().background(ReisjeTheme.colors.background)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = Spacing.s28),
            ) {
                PageTitleBar("Components", ReisjeIcon.ArrowLeft, stringResource(Res.string.cd_back), onBack)
                GalleryControls(settings, onSettingsChange, Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.s12))
                Row(Modifier.padding(horizontal = Spacing.screen), horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                    PillButton("Home (06)", onOpenHome, style = PillStyle.Secondary)
                    PillButton("Route (07a)", onOpenRoute, style = PillStyle.Secondary)
                }
                ColoursSection()
                TypeSection()
                IconsSection()
                BarsSection()
                ButtonsSection()
                ChipsSection()
                MainCardSection()
                CardStatesSection()
                RouteHeaderSection()
                RowsSection()
                FormsSection()
                OverlaysSection(onOpenDialog = { dialogOpen = true })
                SkeletonSection()
                WidgetsSection()
            }
            DeleteFavouriteDialog(
                visible = dialogOpen,
                name = "To work",
                from = "Zaandam",
                to = "Amsterdam Centraal",
                color = FavouriteColor.Blue,
                onDelete = { dialogOpen = false },
                onKeep = { dialogOpen = false },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColoursSection() = GallerySection("Colour", "Favourite colours with their on-colour, then the theme tokens.") {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8), verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
        FavouriteColor.entries.forEach { c ->
            Column(Modifier.width(80.dp).clip(Shapes.card).background(c.fill).padding(Spacing.s10)) {
                Text("Aa 12", ReisjeTheme.type.routeName, color = c.onColor)
                Text(stringResource(c.label), ReisjeTheme.type.caption, color = c.onColor)
            }
        }
    }
    val colors = ReisjeTheme.colors
    val tokens = listOf(
        "background" to colors.background, "surface" to colors.surface, "separator" to colors.separator,
        "textPrimary" to colors.textPrimary, "textSecondary" to colors.textSecondary, "textBody" to colors.textBody,
        "iconMuted" to colors.iconMuted, "controlOff" to colors.controlOff, "chipLine" to colors.chipLine,
        "destructive" to colors.destructive, "destructiveText" to colors.destructiveText, "destructiveTint" to colors.destructiveTint,
        "action" to colors.action, "toast" to colors.toast,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8), verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
        tokens.forEach { (name, c) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(c).border(1.dp, colors.separator, CircleShape))
                Spacer(Modifier.size(Spacing.s6))
                Caption(name)
            }
        }
    }
}

@Composable
private fun TypeSection() = GallerySection("Type", "Figtree 500–800; times and minutes use tabular figures.") {
    val t = ReisjeTheme.type
    val styles: List<Pair<String, TextStyle>> = listOf(
        "brand" to t.brand, "titleL" to t.titleL, "titleM" to t.titleM, "heroTime 08:14" to t.heroTime,
        "heroTimeRange 08:14 → 08:25" to t.heroTimeRange, "routeName" to t.routeName, "routeNameSmall" to t.routeNameSmall,
        "sectionHeader" to t.sectionHeader, "rowTime 11:11" to t.rowTime, "listTime 08:19" to t.listTime, "listDetail 14 min ride" to t.listDetail, "rowMinutes 17 min" to t.rowMinutes,
        "savedMinutes 13 min" to t.savedMinutes, "station" to t.station, "body" to t.body, "ride 11 min ride" to t.ride,
        "meta 08:18 · 11 min ride" to t.meta, "caption" to t.caption, "chip" to t.chip, "button" to t.button,
        "buttonSmall" to t.buttonSmall,
    )
    ListCard {
        Column(Modifier.padding(Spacing.s16), verticalArrangement = Arrangement.spacedBy(Spacing.s6)) {
            styles.forEach { (name, style) -> Text(name, style) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconsSection() = GallerySection("Icons") {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s16), verticalArrangement = Arrangement.spacedBy(Spacing.s12)) {
        ReisjeIcon.entries.forEach { icon ->
            Column(Modifier.width(64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, contentDescription = null, size = 22.dp)
                Caption(icon.name)
            }
        }
    }
}

@Composable
private fun BarsSection() = GallerySection("App bar and page titles") {
    Box(Modifier.bleed(Spacing.screen)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s16)) {
            AppBar { TextPill(stringResource(Res.string.action_edit), {}) }
            PageTitleBar(stringResource(Res.string.action_new_favourite), ReisjeIcon.Close, stringResource(Res.string.cd_close), {})
            PageTitleBar(stringResource(Res.string.action_edit_favourite), ReisjeIcon.ArrowLeft, stringResource(Res.string.cd_back), {})
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s12), verticalAlignment = Alignment.CenterVertically) {
        LogoTile()
        LogoTile(size = 56.dp)
        FavouriteTile(FavouriteColor.Orange)
        FavouriteTile(FavouriteColor.Green)
        FavouriteTile(FavouriteColor.Blue, size = 56.dp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ButtonsSection() = GallerySection("Buttons") {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
        RoundIconButton(ReisjeIcon.ArrowLeft, stringResource(Res.string.cd_back), {})
        RoundIconButton(ReisjeIcon.Close, stringResource(Res.string.cd_close), {})
        ListCard(Modifier.width(76.dp)) {
            Box(Modifier.padding(Spacing.s16)) {
                RoundIconButton(ReisjeIcon.Swap, stringResource(Res.string.cd_swap_stations), {}, style = RoundButtonStyle.Tonal)
            }
        }
    }
    FavouriteColor.entries.forEach { c ->
        Row(
            Modifier.fillMaxWidth().clip(Shapes.card).background(c.fill).padding(Spacing.s12),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
        ) {
            val style = RoundButtonStyle.OnColor(c)
            RoundIconButton(ReisjeIcon.ArrowLeft, stringResource(Res.string.cd_back), {}, style = style)
            Spacer(Modifier.weight(1f))
            RoundIconButton(ReisjeIcon.Swap, stringResource(Res.string.cd_swap_stations), {}, style = style)
            RoundIconButton(ReisjeIcon.More, stringResource(Res.string.cd_more), {}, style = style)
            RoundIconButton(ReisjeIcon.More, stringResource(Res.string.cd_more), {}, style = RoundButtonStyle.Active)
        }
    }
    PillButton(stringResource(Res.string.action_save_favourite), {}, Modifier.fillMaxWidth())
    Box(Modifier.fillMaxWidth().padding(vertical = Spacing.s8), contentAlignment = Alignment.Center) {
        PillButton(stringResource(Res.string.action_new_favourite), {}, icon = ReisjeIcon.Plus, floating = true)
    }
    PillButton(stringResource(Res.string.action_show_later_trains), {}, Modifier.fillMaxWidth(), style = PillStyle.Secondary)
    PillButton(stringResource(Res.string.action_save_favourite) + " (disabled)", {}, Modifier.fillMaxWidth(), enabled = false)
    ListCard {
        Column(Modifier.padding(Spacing.s20), verticalArrangement = Arrangement.spacedBy(Spacing.s12)) {
            PillButton(stringResource(Res.string.action_delete), {}, Modifier.fillMaxWidth(), style = PillStyle.Destructive)
            PillButton(stringResource(Res.string.action_keep_it), {}, Modifier.fillMaxWidth(), style = PillStyle.Tonal)
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8), verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
        TextPill(stringResource(Res.string.action_edit), {})
        TextPill(stringResource(Res.string.action_done), {}, style = TextPillStyle.Primary)
        DestructiveTextButton(stringResource(Res.string.action_delete_favourite), {})
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipsSection() = GallerySection("Chips", "Train-type chips are outline only and identical for every type.") {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8), verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
        TrainTypeChip("IC")
        TrainTypeChip("SPR")
        Badge(stringResource(Res.string.badge_estimated))
        Badge(stringResource(Res.string.badge_big_countdown))
        Tag(stringResource(Res.string.tag_nearest))
    }
    FavouriteColor.entries.forEach { c ->
        Row(
            Modifier.fillMaxWidth().clip(Shapes.card).background(c.fill).padding(Spacing.s12),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NameChip("To work", c)
            TrainTypeChip("IC", on = c)
            TrainTypeChip("SPR", on = c)
        }
    }
}

@Composable
private fun MainCardSection() = GallerySection("Main card (CountdownHero)", "Tap \"−1 min\" to see the crossfade and \"Now\".") {
    var minutes by remember { mutableIntStateOf(2) }
    CountdownHero(
        name = "To work",
        from = "Zaandam",
        to = "Amsterdam Centraal",
        color = FavouriteColor.Blue,
        train = Sample.hero.copy(minutesLeft = minutes),
        nextTrains = Sample.heroNext,
        onClick = {},
    )
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
        TextPill("−1 min", { minutes = (minutes - 1).coerceAtLeast(0) })
        TextPill("Reset", { minutes = 2 })
        TextPill("72 min", { minutes = 72 })
    }
    CountdownHero(
        name = "Home",
        from = "Amsterdam Centraal",
        to = "Zaandam",
        color = FavouriteColor.Orange,
        train = Sample.home,
        nextTrains = emptyList(),
    )
    CountdownHero(
        name = "Airport",
        from = "Zaandam",
        to = "Schiphol Airport",
        color = FavouriteColor.Green,
        train = Sample.airport.copy(minutesLeft = 0),
        nextTrains = Sample.heroNext.take(1),
    )
    CountdownHero(
        name = "Weekend",
        from = "Zaandam",
        to = "Alkmaar",
        color = FavouriteColor.Ink,
        train = Sample.hero.copy(minutesLeft = 72),
        nextTrains = Sample.heroNext,
        badge = { Badge(stringResource(Res.string.badge_estimated)) },
    )
}

/** The phase 3 states (`13-home-states.png`, `08-evening-home.png`) with the screenshots' sample times. */
@Composable
private fun CardStatesSection() = GallerySection("Card states (13)", "Leaving now, offline, no more trains, no times, on top.") {
    OfflineBanner("08:10", onRetry = {})
    CountdownHero(
        name = "To work", from = "Zaandam", to = "Amsterdam Centraal", color = FavouriteColor.Blue,
        train = Sample.hero.copy(minutesLeft = 0), nextTrains = listOf(Sample.heroNext.first().copy(minutesLeft = 5)),
    )
    CountdownHero(
        name = "To work", from = "Zaandam", to = "Amsterdam Centraal", color = FavouriteColor.Blue,
        train = Sample.hero, nextTrains = Sample.heroNext, estimated = true,
        badge = { Badge(stringResource(Res.string.badge_estimated)) },
    )
    MessageHero(
        name = "Home", from = "Amsterdam Centraal", to = "Zaandam", color = FavouriteColor.Blue,
        message = HeroMessage(
            stringResource(Res.string.state_no_more_trains),
            stringResource(Res.string.state_first_train_tomorrow, rideText(14)),
            LocalTime(5, 58),
        ),
    )
    MessageHero(
        name = "Airport", from = "Zaandam", to = "Schiphol Airport", color = FavouriteColor.Green,
        message = HeroMessage(stringResource(Res.string.state_offline_title), stringResource(Res.string.state_offline_body)),
        action = HeroAction(stringResource(Res.string.action_retry)) {},
    )
    CountdownHero(
        name = "Home", from = "Amsterdam Centraal", to = "Zaandam", color = FavouriteColor.Orange,
        train = TrainUi(LocalTime(17, 46), LocalTime(17, 57), 11, "IC", 4),
        nextTrains = listOf(
            TrainUi(LocalTime(17, 52), null, 14, "SPR", 10),
            TrainUi(LocalTime(17, 57), null, 11, "IC", 15),
            TrainUi(LocalTime(18, 4), null, 14, "SPR", 22),
        ),
        badge = { OnTopLabel(LocalTime(16, 0), LocalTime(20, 0)) },
    )
    SavedRouteRow("Weekend", "Zaandam", "Alkmaar", FavouriteColor.Ink, train = null, onClick = {}, status = stringResource(Res.string.state_no_trains_title))
    Box(Modifier.bleed(Spacing.screen)) {
        RouteHeader(
            name = "Home", from = "Amsterdam Centraal", to = "Zaandam", color = FavouriteColor.Ink, train = null,
            onBack = {}, onMore = null, onReverse = {},
            message = HeroMessage(stringResource(Res.string.state_no_more_trains), stringResource(Res.string.state_first_train_tomorrow, rideText(14)), LocalTime(5, 58)),
        )
    }
    DepartureListSkeleton(rows = 2)
}

@Composable
private fun RouteHeaderSection() = GallerySection("Route header", "Open the menu with ···") {
    var menuOpen by remember { mutableStateOf(false) }
    Box(Modifier.bleed(Spacing.screen)) {
        RouteHeader(
            name = "To work",
            from = "Zaandam",
            to = "Amsterdam Centraal",
            color = FavouriteColor.Blue,
            train = Sample.hero,
            onBack = {},
            onMore = { menuOpen = true },
            onReverse = {},
            menuOpen = menuOpen,
            menu = { RouteMenu(menuOpen, onDismiss = { menuOpen = false }, onDelete = {}) },
        )
    }
    RouteHeader(
        name = "Home",
        from = "Amsterdam Centraal",
        to = "Zaandam",
        color = FavouriteColor.Orange,
        train = Sample.home,
        onBack = {},
        onMore = {},
    )
}

@Composable
internal fun RouteMenu(expanded: Boolean, onDismiss: () -> Unit, onDelete: () -> Unit) {
    MoreMenu(
        expanded = expanded,
        onDismiss = onDismiss,
        entries = listOf(
            MenuEntry.Item(ReisjeIcon.Pencil, stringResource(Res.string.action_edit_favourite)) {},
            MenuEntry.Item(ReisjeIcon.Widget, stringResource(Res.string.action_add_as_widget)) {},
            MenuEntry.Divider,
            MenuEntry.Item(ReisjeIcon.Trash, stringResource(Res.string.action_delete), destructive = true, onClick = onDelete),
        ),
    )
}

@Composable
private fun RowsSection() = GallerySection("Rows") {
    SectionHeader(stringResource(Res.string.section_later))
    DepartureList(Sample.later.take(3))
    SectionHeader(stringResource(Res.string.section_also_saved))
    SavedRouteRow("Home", "Amsterdam C.", "Zaandam", FavouriteColor.Orange, Sample.home, onClick = {})
    SavedRouteRow("Airport", "Zaandam", "Schiphol", FavouriteColor.Green, Sample.airport, onClick = {})
    SavedRouteRow(null, "Zaandam", "Alkmaar", FavouriteColor.Ink, Sample.hero.copy(minutesLeft = 0), onClick = {})
}

@Composable
private fun FormsSection() = GallerySection("Forms") {
    var colour by remember { mutableStateOf(FavouriteColor.Blue) }
    val query = rememberTextFieldState("Amst")
    var wayBack by remember { mutableStateOf(true) }
    var onTop by remember { mutableStateOf(true) }
    var days by remember {
        mutableStateOf(setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY))
    }
    var from by remember { mutableStateOf("Zaandam") }
    var to by remember { mutableStateOf("Amsterdam Centraal") }

    Caption("New favourite: From filled by location, To being searched.")
    StationRouteField(
        from = "Zaandam",
        to = null,
        color = colour,
        onSwap = {},
        fromIsNearest = true,
        searching = StationEnd.To,
        searchState = query,
        autoFocus = false,
    )
    Caption("Edit favourite: both stations set. Swap works.")
    StationRouteField(
        from = from,
        to = to,
        color = colour,
        onSwap = { val f = from; from = to; to = f },
        onStationClick = {},
    )
    ColourPicker(colour, { colour = it })
    ListCard {
        ToggleRow(stringResource(Res.string.toggle_also_save_way_back), wayBack, { wayBack = it })
        Divider(inset = Spacing.s16)
        Row(Modifier.padding(horizontal = Spacing.s16, vertical = Spacing.s12), verticalAlignment = Alignment.CenterVertically) {
            Caption("Toggle on its own", Modifier.weight(1f))
            Toggle(onTop, { onTop = it })
        }
        Divider(inset = Spacing.s16)
        DayButtons(days, { d -> days = if (d in days) days - d else days + d }, colour, Modifier.padding(Spacing.s16))
    }
    Box(Modifier.clip(Shapes.card).background(ReisjeTheme.colors.surface).padding(Spacing.s12)) {
        ColourPicker(colour, { colour = it })
    }
}

@Composable
private fun OverlaysSection(onOpenDialog: () -> Unit) = GallerySection("Menu, dialog, toast, banner") {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clip(Shapes.card).background(FavouriteColor.Blue.fill).padding(Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Anchored menu", ReisjeTheme.type.routeName, color = FavouriteColor.Blue.onColor, modifier = Modifier.weight(1f))
        Box {
            RoundIconButton(
                ReisjeIcon.More,
                stringResource(Res.string.cd_more),
                { menuOpen = true },
                style = if (menuOpen) RoundButtonStyle.Active else RoundButtonStyle.OnColor(FavouriteColor.Blue),
            )
            RouteMenu(menuOpen, onDismiss = { menuOpen = false }, onDelete = onOpenDialog)
        }
    }
    PillButton("Open delete dialog", onOpenDialog, Modifier.fillMaxWidth(), style = PillStyle.Secondary)
    UndoToast(stringResource(Res.string.undo_deleted, "To work"), onUndo = {})
    OfflineBanner("08:10", onRetry = {})
}

@Composable
private fun SkeletonSection() = GallerySection("Skeletons") {
    CountdownHeroSkeleton(FavouriteColor.Blue)
    SavedRouteRowSkeleton(FavouriteColor.Orange)
    SavedRouteRowSkeleton(FavouriteColor.Green)
}

/** For mock screens: content colour reset to the theme's, as a screen root would. */
@Composable
internal fun ScreenBackground(content: @Composable BoxScope.() -> Unit) {
    CompositionLocalProvider(LocalContentColor provides ReisjeTheme.colors.textPrimary) {
        Box(Modifier.fillMaxSize().background(ReisjeTheme.colors.background), content = content)
    }
}

/** Phase 6: the widget components behind Add a widget's preview (`09-widgets.png`), at 08:12. */
@Composable
private fun WidgetsSection() = GallerySection("Widgets (09)", "The Glance and SwiftUI widgets copy these. Orange shows \"then 13\" only: \"13, 21\" would wrap.") {
    val now = LocalDateTime(2026, 12, 21, 8, 12).toInstant(Amsterdam)
    fun at(h: Int, m: Int, type: String): WidgetSnapshot.Item {
        val t = LocalDateTime(2026, 12, 21, h, m).toInstant(Amsterdam).epochSeconds
        return WidgetSnapshot.Item(t, t, if (type == "IC") 11 else 14, type)
    }
    val work = WidgetCountdown.content(listOf(at(8, 14, "IC"), at(8, 19, "SPR"), at(8, 23, "IC"), at(8, 29, "SPR")), now)
    val home = WidgetCountdown.content(listOf(at(8, 18, "IC"), at(8, 25, "SPR"), at(8, 33, "IC")), now)
    val zaandam = WidgetRouteUi("Zaandam", "Amsterdam C.", FavouriteColor.Blue)
    val back = WidgetRouteUi("Amsterdam C.", "Zaandam", FavouriteColor.Orange)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        SmallWidget(zaandam, work)
        SmallWidget(back, home)
        SmallWidget(WidgetRouteUi("Zaandam", "Schiphol Airport", FavouriteColor.Green), WidgetContent.NoTimes)
        SmallWidget(
            WidgetRouteUi("Zaandam", "Amsterdam C.", FavouriteColor.Ink),
            WidgetCountdown.content(listOf(at(5, 58, "SPR").let { it.copy(departureEpochSeconds = it.departureEpochSeconds + 86_400, plannedEpochSeconds = it.plannedEpochSeconds + 86_400) }), LocalDateTime(2026, 12, 22, 1, 12).toInstant(Amsterdam)),
        )
    }
    Row(Modifier.horizontalScroll(rememberScrollState())) { MediumWidget(zaandam, work) }
    LockScreenWidgets(zaandam, work, now)
}
