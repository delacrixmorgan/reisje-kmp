package com.dontsaybojio.reisje.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.ui.theme.Elevation
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.LocalContentColor
import com.dontsaybojio.reisje.ui.theme.MinSize
import com.dontsaybojio.reisje.ui.theme.ReisjePalette
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme

/** Where a [RoundIconButton] sits, which decides its fill and icon colour (DESIGN.md §6). */
sealed interface RoundButtonStyle {
    /** On the background: white fill (dark: surface), ink icon. */
    data object Surface : RoundButtonStyle

    /** On a white card: background-colour fill (the swap button in the route field). */
    data object Tonal : RoundButtonStyle

    /** On a favourite colour: white @ 20% fill, on-colour icon. */
    data class OnColor(val favourite: FavouriteColor) : RoundButtonStyle

    /** On a favourite colour while its menu is open: white fill, ink icon. */
    data object Active : RoundButtonStyle
}

/** A 44×44 circle with one icon. Always has a [contentDescription]. */
@Composable
fun RoundIconButton(
    icon: ReisjeIcon,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: RoundButtonStyle = RoundButtonStyle.Surface,
) {
    val colors = ReisjeTheme.colors
    val (fill, tint) = when (style) {
        RoundButtonStyle.Surface -> colors.surface to colors.textPrimary
        RoundButtonStyle.Tonal -> colors.background to colors.textPrimary
        is RoundButtonStyle.OnColor -> style.favourite.tint to style.favourite.onColor
        RoundButtonStyle.Active -> Color.White to ReisjePalette.Ink
    }
    Box(
        modifier
            .size(MinSize.touch)
            .tapTarget(CircleShape)
            .clip(CircleShape)
            .background(fill)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint)
    }
}

enum class PillStyle {
    /** Yellow fill, ink text: the main action on a screen. */
    Primary,

    /** White fill (dark: surface): "Show later trains". */
    Secondary,

    /** Background-colour fill, for a second action on a white surface: "Keep it". */
    Tonal,

    /** Red fill, white text: "Delete". 54 tall. */
    Destructive,

    /** Ink fill, white text, on the yellow Welcome screen ("Get started"), in both themes. */
    Ink,
}

/**
 * A full-radius pill button (DESIGN.md §6). Give it `fillMaxWidth()` for full-width actions;
 * [floating] adds the shadow for the button that floats over Home.
 */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PillStyle = PillStyle.Primary,
    icon: ReisjeIcon? = null,
    floating: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = ReisjeTheme.colors
    val (fill, enabledContent) = when (style) {
        PillStyle.Primary -> colors.action to colors.onAction
        PillStyle.Secondary -> colors.surface to colors.textPrimary
        PillStyle.Tonal -> colors.background to colors.textPrimary
        PillStyle.Destructive -> colors.destructive to colors.onDestructive
        PillStyle.Ink -> ReisjePalette.Ink to ReisjePalette.White
    }
    // Disabled: the fill stays, the label fades.
    val content = if (enabled) enabledContent else enabledContent.copy(alpha = 0.45f)
    val minHeight = if (style == PillStyle.Destructive) MinSize.destructiveButton else MinSize.pillButton
    // A button that is turned off while the keyboard is on it ("Show later trains", as it loads) keeps the focus:
    // otherwise Tab would start at the top of the screen again.
    var focused by remember { mutableStateOf(false) }
    val currentEnabled by rememberUpdatedState(enabled)
    Row(
        modifier
            .then(if (floating) Modifier.dropShadow(CircleShape, Elevation.floating) else Modifier)
            .heightIn(min = minHeight)
            .tapTarget(CircleShape, enabled = enabled)
            .clip(CircleShape)
            .background(fill)
            .onFocusChanged { focused = it.isFocused }
            .clickable(enabled = enabled || focused, role = Role.Button) { if (currentEnabled) onClick() }
            .semantics { if (!enabled) disabled() }
            .padding(horizontal = 28.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, size = 18.dp, tint = content)
        Text(text, ReisjeTheme.type.button, color = content, textAlign = TextAlign.Center)
    }
}

enum class TextPillStyle { Surface, Primary }

/** A small 44-tall text pill: a choice (white), "Done" in Edit mode (yellow). */
@Composable
fun TextPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TextPillStyle = TextPillStyle.Surface,
) {
    val colors = ReisjeTheme.colors
    val (fill, content) = when (style) {
        TextPillStyle.Surface -> colors.surface to colors.textPrimary
        TextPillStyle.Primary -> colors.action to colors.onAction
    }
    Box(
        modifier
            .heightIn(min = MinSize.touch)
            .widthIn(min = MinSize.touch)
            .tapTarget(CircleShape)
            .clip(CircleShape)
            .background(fill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, ReisjeTheme.type.buttonSmall, color = content)
    }
}

/**
 * A text-only button, 44 tall, no fill: "I'll pick stations myself" and "Skip" on Nearest station.
 * [color] defaults to the primary text colour.
 */
@Composable
fun PlainTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = ReisjeTheme.type.buttonSmall,
    color: Color = ReisjeTheme.colors.textPrimary,
) {
    Box(
        modifier
            .heightIn(min = MinSize.touch)
            .widthIn(min = MinSize.touch)
            .tapTarget(CircleShape)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style, color = color, textAlign = TextAlign.Center)
    }
}

/** The text-only destructive button ("Delete favourite" in Edit favourite). */
@Composable
fun DestructiveTextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = ReisjeTheme.colors.destructiveText
    Row(
        modifier
            .heightIn(min = MinSize.touch)
            .tapTarget(CircleShape)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides color) {
            Icon(ReisjeIcon.Trash, contentDescription = null)
            Text(text, ReisjeTheme.type.button)
        }
    }
}
