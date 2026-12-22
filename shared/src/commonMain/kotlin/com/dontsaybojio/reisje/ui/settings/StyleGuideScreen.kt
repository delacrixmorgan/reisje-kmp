package com.dontsaybojio.reisje.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.platform.currentPlatform
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.action_delete
import com.dontsaybojio.reisje.resources.action_edit
import com.dontsaybojio.reisje.resources.action_new_favourite
import com.dontsaybojio.reisje.resources.badge_big_countdown
import com.dontsaybojio.reisje.resources.badge_estimated
import com.dontsaybojio.reisje.resources.style_action_colour
import com.dontsaybojio.reisje.resources.style_action_colour_body
import com.dontsaybojio.reisje.resources.style_buttons
import com.dontsaybojio.reisje.resources.style_cards
import com.dontsaybojio.reisje.resources.style_cards_body
import com.dontsaybojio.reisje.resources.style_favourite_colours
import com.dontsaybojio.reisje.resources.style_favourite_colours_body
import com.dontsaybojio.reisje.resources.style_favourite_colours_body_web
import com.dontsaybojio.reisje.resources.style_icons
import com.dontsaybojio.reisje.resources.style_intro
import com.dontsaybojio.reisje.resources.style_labels
import com.dontsaybojio.reisje.resources.style_labels_body
import com.dontsaybojio.reisje.resources.style_theme_colours
import com.dontsaybojio.reisje.resources.style_theme_colours_body
import com.dontsaybojio.reisje.resources.style_type
import com.dontsaybojio.reisje.resources.style_type_body
import com.dontsaybojio.reisje.resources.title_settings
import com.dontsaybojio.reisje.resources.title_style_guide
import com.dontsaybojio.reisje.resources.welcome_sample_name
import com.dontsaybojio.reisje.ui.components.Badge
import com.dontsaybojio.reisje.ui.components.CountdownHero
import com.dontsaybojio.reisje.ui.components.Divider
import com.dontsaybojio.reisje.ui.components.Icon
import com.dontsaybojio.reisje.ui.components.ListCard
import com.dontsaybojio.reisje.ui.components.PillButton
import com.dontsaybojio.reisje.ui.components.PillStyle
import com.dontsaybojio.reisje.ui.components.ReisjeIcon
import com.dontsaybojio.reisje.ui.components.RoundIconButton
import com.dontsaybojio.reisje.ui.components.SavedRouteRow
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.components.TextPill
import com.dontsaybojio.reisje.ui.components.Toggle
import com.dontsaybojio.reisje.ui.components.TrainTypeChip
import com.dontsaybojio.reisje.ui.gallery.Sample
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.MinSize
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * The design system (DESIGN.md) as the app draws it: the real tokens and components, in the current
 * theme. Token names are the ones in code, so they aren't translated.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StyleGuideScreen(onBack: () -> Unit) {
    val colors = ReisjeTheme.colors
    SettingsPage(stringResource(Res.string.title_style_guide), onBack) {
        Paragraph(stringResource(Res.string.style_intro))
        Spacer(Modifier.size(Spacing.s24))

        PageSection(stringResource(Res.string.style_favourite_colours)) {
            Paragraph(stringResource(if (currentPlatform.hasWidgets) Res.string.style_favourite_colours_body else Res.string.style_favourite_colours_body_web))
            FavouriteColor.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s10)) {
                    pair.forEach { c -> ColourCard(stringResource(c.label), c.fill, c.onColor, Modifier.weight(1f)) }
                }
            }
        }
        PageSection(stringResource(Res.string.style_action_colour)) {
            Paragraph(stringResource(Res.string.style_action_colour_body))
            ColourCard("action", colors.action, colors.onAction, Modifier.fillMaxWidth())
        }
        PageSection(stringResource(Res.string.style_theme_colours)) {
            Paragraph(stringResource(Res.string.style_theme_colours_body))
            ListCard {
                val tokens = listOf(
                    "background" to colors.background,
                    "surface" to colors.surface,
                    "separator" to colors.separator,
                    "textPrimary" to colors.textPrimary,
                    "textBody" to colors.textBody,
                    "textSecondary" to colors.textSecondary,
                    "iconMuted" to colors.iconMuted,
                    "controlOff" to colors.controlOff,
                    "destructive" to colors.destructive,
                    "toast" to colors.toast,
                )
                tokens.forEachIndexed { i, (name, color) ->
                    if (i > 0) Divider(inset = Spacing.s16)
                    TokenRow(name, color)
                }
            }
        }
        PageSection(stringResource(Res.string.style_type)) {
            Paragraph(stringResource(Res.string.style_type_body))
            ListCard {
                val t = ReisjeTheme.type
                val styles = listOf(
                    "titleL" to t.titleL, "titleM" to t.titleM, "heroTime" to t.heroTime, "routeName" to t.routeName,
                    "sectionHeader" to t.sectionHeader, "body" to t.body, "ride" to t.ride, "meta" to t.meta,
                    "caption" to t.caption, "chip" to t.chip,
                )
                Column(Modifier.padding(Spacing.s16), verticalArrangement = Arrangement.spacedBy(Spacing.s10)) {
                    styles.forEach { (name, style) -> TypeRow(name, style) }
                }
            }
        }
        PageSection(stringResource(Res.string.style_icons)) {
            ListCard {
                FlowRow(
                    Modifier.padding(Spacing.s16),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s20),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s20),
                ) {
                    ReisjeIcon.entries.forEach { Icon(it, contentDescription = null, size = 24.dp) }
                }
            }
        }
        PageSection(stringResource(Res.string.style_buttons)) {
            // They show how a button looks and feels; there's nothing to do here.
            PillButton(stringResource(Res.string.action_new_favourite), {}, Modifier.fillMaxWidth(), icon = ReisjeIcon.Plus)
            PillButton(stringResource(Res.string.action_edit), {}, Modifier.fillMaxWidth(), style = PillStyle.Secondary, icon = ReisjeIcon.Pencil)
            PillButton(stringResource(Res.string.action_delete), {}, Modifier.fillMaxWidth(), style = PillStyle.Destructive)
            var on by rememberSaveable { mutableStateOf(true) }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s12), verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(ReisjeIcon.Settings, stringResource(Res.string.title_settings), {})
                TextPill(stringResource(Res.string.action_edit), {})
                Toggle(on, { on = it })
            }
        }
        PageSection(stringResource(Res.string.style_labels)) {
            Paragraph(stringResource(Res.string.style_labels_body))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s10), verticalArrangement = Arrangement.spacedBy(Spacing.s10)) {
                TrainTypeChip("IC")
                TrainTypeChip("SPR")
                Badge(stringResource(Res.string.badge_estimated))
                Badge(stringResource(Res.string.badge_big_countdown))
            }
        }
        PageSection(stringResource(Res.string.style_cards)) {
            Paragraph(stringResource(Res.string.style_cards_body))
            CountdownHero(
                name = stringResource(Res.string.welcome_sample_name),
                from = "Zaandam",
                to = "Amsterdam Centraal",
                color = FavouriteColor.Blue,
                train = Sample.hero,
                nextTrains = Sample.heroNext,
            )
            SavedRouteRow(null, "Amsterdam C.", "Zaandam", FavouriteColor.Orange, Sample.home, onClick = {})
            SavedRouteRow(null, "Zaandam", "Schiphol", FavouriteColor.Green, Sample.airport, onClick = {})
        }
    }
}

/** "#F26522", without the alpha: every token shown here is opaque. */
private fun Color.hex(): String = "#" + (toArgb() and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')

@Composable
private fun ColourCard(name: String, fill: Color, on: Color, modifier: Modifier) {
    Column(modifier.clip(Shapes.card).background(fill).padding(Spacing.s16)) {
        Text(name, ReisjeTheme.type.routeName, color = on)
        Text(fill.hex(), ReisjeTheme.type.meta, color = on)
    }
}

@Composable
private fun TokenRow(name: String, color: Color) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = MinSize.formRow).padding(horizontal = Spacing.s16, vertical = Spacing.s8),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(color).border(1.dp, ReisjeTheme.colors.dashedBorder, CircleShape))
        Text(name, ReisjeTheme.type.body, Modifier.weight(1f))
        Text(color.hex(), ReisjeTheme.type.meta, color = ReisjeTheme.colors.textSecondary)
    }
}

/** The style's name in the style itself, and its size and weight. */
@Composable
private fun TypeRow(name: String, style: TextStyle) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s12), verticalAlignment = Alignment.CenterVertically) {
        Text(name, style, Modifier.weight(1f))
        Text("${style.fontSize.value.toInt()} · ${style.fontWeight?.weight}", ReisjeTheme.type.meta, color = ReisjeTheme.colors.textSecondary)
    }
}
