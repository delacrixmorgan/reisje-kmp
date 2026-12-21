package com.dontsaybojio.reisje.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.figtree_bold
import com.dontsaybojio.reisje.resources.figtree_extrabold
import com.dontsaybojio.reisje.resources.figtree_medium
import com.dontsaybojio.reisje.resources.figtree_semibold
import org.jetbrains.compose.resources.Font

/** Figtree at the four bundled weights (static files cut from the variable font in phase 0). */
@Composable
fun figtree(): FontFamily = FontFamily(
    Font(Res.font.figtree_medium, FontWeight.Medium),
    Font(Res.font.figtree_semibold, FontWeight.SemiBold),
    Font(Res.font.figtree_bold, FontWeight.Bold),
    Font(Res.font.figtree_extrabold, FontWeight.ExtraBold),
)

/** Tabular figures: every time and minute value uses them so columns line up. */
internal const val TABULAR = "tnum"

/**
 * DESIGN.md §3. Styles carry no colour: components pick it from the theme or the favourite colour.
 * Styles marked "tnum" are for times and minutes.
 */
@Immutable
data class ReisjeTypography(
    /** The number on Home's main card. tnum. Capped at 1.25× (see [cappedSp]). */
    val countdownXL: TextStyle,
    /** The number in Route's header. tnum. Capped at 1.25×. */
    val countdownL: TextStyle,
    /** The number in widget previews. tnum. */
    val countdownWidget: TextStyle,
    val countdownUnitXL: TextStyle,
    val countdownUnitL: TextStyle,
    val countdownUnitWidget: TextStyle,
    val brand: TextStyle,
    /** Welcome's headline ("Your next train, at a glance."). */
    val display: TextStyle,
    /** First-launch titles ("Start from the station you're at?"). */
    val titleXL: TextStyle,
    val titleL: TextStyle,
    val titleM: TextStyle,
    /** Departure time on the main card. tnum. */
    val heroTime: TextStyle,
    /** "08:14 → 08:25" in Route's header. tnum. */
    val heroTimeRange: TextStyle,
    val routeName: TextStyle,
    /** Route line in saved-route rows. */
    val routeNameSmall: TextStyle,
    val sectionHeader: TextStyle,
    /** Departure time in the main card's inner panel. tnum. */
    val rowTime: TextStyle,
    /** Departure and arrival time in Route's list. tnum. */
    val listTime: TextStyle,
    /** Ride time in Route's list ("14 min ride"). tnum. */
    val listDetail: TextStyle,
    /** Minutes in rows. tnum. */
    val rowMinutes: TextStyle,
    /** Minutes in saved-route rows. tnum. */
    val savedMinutes: TextStyle,
    /** Station name in the route field. */
    val station: TextStyle,
    /** Descriptions: onboarding, empty states, dialogs. */
    val body: TextStyle,
    /** Ride time on cards and rows ("11 min ride"). tnum. */
    val ride: TextStyle,
    /** Tips and other short supporting copy (empty Home's "Good to know"). */
    val bodySmall: TextStyle,
    /** Secondary line in saved-route rows ("08:18 · 11 min ride"). tnum. */
    val meta: TextStyle,
    /** Labels: "To work", "From", "Home". */
    val caption: TextStyle,
    val chip: TextStyle,
    val button: TextStyle,
    val buttonSmall: TextStyle,
)

@Composable
internal fun reisjeTypography(family: FontFamily = figtree()): ReisjeTypography {
    val base = TextStyle(
        fontFamily = family,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
    fun style(size: Int, line: Int, weight: FontWeight, tnum: Boolean = false, tracking: Double = 0.0) = base.copy(
        fontSize = size.sp,
        lineHeight = line.sp,
        fontWeight = weight,
        fontFeatureSettings = if (tnum) TABULAR else null,
        letterSpacing = if (tracking != 0.0) tracking.em else base.letterSpacing,
    )
    val extraBold = FontWeight.ExtraBold
    val bold = FontWeight.Bold
    val semi = FontWeight.SemiBold
    val medium = FontWeight.Medium
    return ReisjeTypography(
        countdownXL = style(104, 104, extraBold, tnum = true, tracking = -0.04),
        countdownL = style(80, 84, extraBold, tnum = true, tracking = -0.04),
        countdownWidget = style(56, 58, extraBold, tnum = true, tracking = -0.03),
        countdownUnitXL = style(26, 30, bold),
        countdownUnitL = style(22, 26, bold),
        countdownUnitWidget = style(17, 20, bold),
        brand = style(26, 31, extraBold),
        display = style(34, 39, extraBold, tracking = -0.02),
        titleXL = style(30, 36, extraBold, tracking = -0.01),
        titleL = style(26, 31, extraBold),
        titleM = style(24, 29, extraBold),
        heroTime = style(26, 31, extraBold, tnum = true),
        heroTimeRange = style(22, 27, extraBold, tnum = true),
        routeName = style(18, 23, bold),
        routeNameSmall = style(17, 21, bold),
        sectionHeader = style(17, 22, extraBold),
        rowTime = style(17, 22, extraBold, tnum = true),
        listTime = style(16, 20, extraBold, tnum = true),
        listDetail = style(14, 18, medium, tnum = true),
        rowMinutes = style(18, 23, extraBold, tnum = true),
        savedMinutes = style(20, 25, extraBold, tnum = true),
        station = style(20, 25, bold),
        body = style(17, 24, medium),
        ride = style(15, 20, semi, tnum = true),
        bodySmall = style(15, 21, medium),
        meta = style(14, 18, semi, tnum = true),
        caption = style(13, 17, bold),
        chip = style(11, 14, bold),
        button = style(17, 22, extraBold),
        buttonSmall = style(15, 20, bold),
    )
}
