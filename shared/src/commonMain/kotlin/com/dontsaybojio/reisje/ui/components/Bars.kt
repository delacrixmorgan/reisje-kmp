package com.dontsaybojio.reisje.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.app_name
import com.dontsaybojio.reisje.ui.splash.splashLogo
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.MinSize
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Home's app bar: the yellow logo tile, the "Reisje" wordmark and an optional action on the right.
 * [onLogoLongPress] is for debug builds only: it opens the developer screens.
 */
@Composable
fun AppBar(
    modifier: Modifier = Modifier,
    onLogoLongPress: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = MinSize.touch).padding(horizontal = Spacing.screen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).then(
                if (onLogoLongPress != null) {
                    Modifier.pointerInput(onLogoLongPress) { detectTapGestures(onLongPress = { onLogoLongPress() }) }
                } else {
                    Modifier
                },
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LogoTile(Modifier.splashLogo())
            Spacer(Modifier.size(Spacing.s12))
            Text(
                stringResource(Res.string.app_name),
                ReisjeTheme.type.brand,
                modifier = Modifier.semantics { heading() },
                maxLines = 1,
            )
        }
        actions()
    }
}

/** The yellow tile with an ink arrow: the logo, the same drawing as the app icon. [onYellow] swaps the colours for the yellow Welcome screen. */
@Composable
fun LogoTile(modifier: Modifier = Modifier, size: Dp = 34.dp, onYellow: Boolean = false) {
    val colors = ReisjeTheme.colors
    val (fill, arrow) = if (onYellow) colors.onAction to colors.action else colors.action to colors.onAction
    Box(
        modifier.size(size).clip(RoundedCornerShape(size * (10f / 34f))).background(fill),
        contentAlignment = Alignment.Center,
    ) {
        Icon(ReisjeIcon.Logo, contentDescription = null, size = size, tint = arrow)
    }
}

/** A page's title row: a round Close or Back button, then the title in `titleM`. */
@Composable
fun PageTitleBar(
    title: String,
    navigationIcon: ReisjeIcon,
    navigationLabel: String,
    onNavigate: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = MinSize.touch).padding(horizontal = Spacing.screen),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIconButton(navigationIcon, navigationLabel, onNavigate)
        Text(title, ReisjeTheme.type.titleM, modifier = Modifier.weight(1f).semantics { heading() })
        actions()
    }
}

/** "Also saved", "Later": a section title, 4 dp further in than the cards below it. */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        ReisjeTheme.type.sectionHeader,
        modifier = modifier.padding(horizontal = Spacing.s4).semantics { heading() },
    )
}

/** A favourite's colour tile with the train icon: 44 in rows, 56 in dialogs, 40 in Edit mode. */
@Composable
fun FavouriteTile(color: FavouriteColor, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Box(
        modifier
            .size(size)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(size * (13f / 44f)))
            .background(color.fill),
        contentAlignment = Alignment.Center,
    ) {
        Icon(ReisjeIcon.Train, contentDescription = null, size = size * 0.5f, tint = color.onColor)
    }
}
