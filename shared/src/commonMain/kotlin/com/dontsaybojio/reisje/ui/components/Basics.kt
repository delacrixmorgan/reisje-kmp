package com.dontsaybojio.reisje.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.ic_arrow_down
import com.dontsaybojio.reisje.resources.ic_arrow_left
import com.dontsaybojio.reisje.resources.ic_arrow_up
import com.dontsaybojio.reisje.resources.ic_check
import com.dontsaybojio.reisje.resources.ic_chevron_right
import com.dontsaybojio.reisje.resources.ic_clock
import com.dontsaybojio.reisje.resources.ic_close
import com.dontsaybojio.reisje.resources.ic_external
import com.dontsaybojio.reisje.resources.ic_more
import com.dontsaybojio.reisje.resources.ic_logo
import com.dontsaybojio.reisje.resources.ic_pencil
import com.dontsaybojio.reisje.resources.ic_pin
import com.dontsaybojio.reisje.resources.ic_plus
import com.dontsaybojio.reisje.resources.ic_refresh
import com.dontsaybojio.reisje.resources.ic_reorder
import com.dontsaybojio.reisje.resources.ic_settings
import com.dontsaybojio.reisje.resources.ic_swap
import com.dontsaybojio.reisje.resources.ic_train
import com.dontsaybojio.reisje.resources.ic_trash
import com.dontsaybojio.reisje.resources.ic_widget
import com.dontsaybojio.reisje.resources.ic_wifi_off
import com.dontsaybojio.reisje.ui.theme.LocalContentColor
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * Text in the Reisje type styles. The colour comes from [color], then [style], then [LocalContentColor],
 * so text on a favourite surface picks up that surface's on-colour without asking.
 */
@Composable
fun Text(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.resolve(color, textAlign),
        maxLines = maxLines,
        overflow = overflow,
    )
}

@Composable
fun Text(
    text: AnnotatedString,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.resolve(color, textAlign),
        maxLines = maxLines,
        overflow = overflow,
    )
}

@Composable
private fun TextStyle.resolve(color: Color, textAlign: TextAlign?): TextStyle {
    val resolved = when {
        color.isSpecified -> color
        this.color.isSpecified -> this.color
        else -> LocalContentColor.current
    }
    return copy(color = resolved, textAlign = textAlign ?: this.textAlign)
}

/** The Reisje stroke icon set (DESIGN.md §6 Icons), drawn from vector resources. */
enum class ReisjeIcon(internal val resource: DrawableResource) {
    /** The logo arrow. Unlike the others it is drawn as large as its tile: the margin is in the drawing. */
    Logo(Res.drawable.ic_logo),
    ArrowLeft(Res.drawable.ic_arrow_left),
    Swap(Res.drawable.ic_swap),
    More(Res.drawable.ic_more),
    Plus(Res.drawable.ic_plus),
    Pencil(Res.drawable.ic_pencil),
    Trash(Res.drawable.ic_trash),
    Widget(Res.drawable.ic_widget),
    Train(Res.drawable.ic_train),
    Clock(Res.drawable.ic_clock),
    WifiOff(Res.drawable.ic_wifi_off),
    Close(Res.drawable.ic_close),
    Check(Res.drawable.ic_check),
    Reorder(Res.drawable.ic_reorder),
    Pin(Res.drawable.ic_pin),
    Settings(Res.drawable.ic_settings),
    Refresh(Res.drawable.ic_refresh),
    ArrowUp(Res.drawable.ic_arrow_up),
    ArrowDown(Res.drawable.ic_arrow_down),
    ChevronRight(Res.drawable.ic_chevron_right),
    /** Leaves the app: a web page, an email, the store. */
    External(Res.drawable.ic_external),
}

/**
 * An icon tinted with [tint] (default: [LocalContentColor]). Pass a [contentDescription] when the icon
 * carries meaning on its own; leave it null when a text label next to it says the same thing.
 */
@Composable
fun Icon(
    icon: ReisjeIcon,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = LocalContentColor.current,
) {
    Image(
        painter = painterResource(icon.resource),
        contentDescription = null,
        colorFilter = ColorFilter.tint(tint),
        modifier = modifier
            .size(size)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier),
    )
}

/** A 1 dp row divider in the theme's separator colour, inset from both sides. */
@Composable
fun Divider(modifier: Modifier = Modifier, color: Color = ReisjeTheme.colors.separator, inset: Dp = 0.dp) {
    Box(
        modifier
            .padding(horizontal = inset)
            .fillMaxWidth()
            .height(1.dp)
            .background(color),
    )
}
