package com.dontsaybojio.reisje.android.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import androidx.core.net.toUri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.dontsaybojio.reisje.android.MainActivity
import com.dontsaybojio.reisje.android.R
import com.dontsaybojio.reisje.domain.Amsterdam
import com.dontsaybojio.reisje.domain.WidgetContent
import com.dontsaybojio.reisje.domain.WidgetCountdown
import com.dontsaybojio.reisje.domain.WidgetSnapshot
import com.dontsaybojio.reisje.domain.WidgetTrain
import com.dontsaybojio.reisje.platform.DeepLinks
import com.dontsaybojio.reisje.ui.theme.DarkColors
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.LightColors
import com.dontsaybojio.reisje.ui.theme.widgetColors
import com.dontsaybojio.reisje.ui.ui
import kotlinx.datetime.toLocalDateTime
import java.util.Locale
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The home-screen widget (DESIGN.md §8), small and medium. One Glance widget with two receivers: the
 * receivers set the default size in the widget list, and the layout follows the widget's actual width,
 * so a small one stretched wide becomes the medium layout. Copies `ui/widget/WidgetPreviews.kt`
 * (the in-app preview) as closely as Glance allows: system fonts, no tabular figures.
 */
class RouteWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // New session (widget added, process restarted): make sure the minute ticks are running.
        WidgetTicker.scheduleNext(context)
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            // "Now" comes from the state that WidgetTicker stamps: Glance keeps a session alive and
            // only recomposes, so a clock read here would go stale.
            val prefs = currentState<Preferences>()
            val now = prefs[RouteWidgets.TickKey]?.let(Instant::fromEpochMilliseconds) ?: Clock.System.now()
            val snapshot = RouteWidgets.readSnapshot(context)
            val view = RouteWidgets.view(snapshot, prefs[RouteWidgets.FavouriteKey], now + WidgetTicker.LEAD)
            val localized = remember(snapshot?.language) { context.inLanguage(snapshot?.language) }
            CompositionLocalProvider(LocalContext provides localized) { WidgetBody(view, appWidgetId) }
        }
    }
}

/** This context with its strings in [language] ("nl", "en"), as picked in the app's Settings; null leaves the phone's. */
private fun Context.inLanguage(language: String?): Context {
    language ?: return this
    // Only the locale is set (0 is "no font scale of its own"), so everything else still follows the phone.
    return createConfigurationContext(Configuration().apply { fontScale = 0f; setLocale(Locale.forLanguageTag(language)) })
}

class SmallRouteWidgetReceiver : RouteWidgetReceiver()

class MediumRouteWidgetReceiver : RouteWidgetReceiver()

abstract class RouteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RouteWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        RouteWidgets.keepRefreshing(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        // The last widget of this size is gone; stop only when no widget of either size is left.
        if (!RouteWidgets.hasWidgets(context)) RouteWidgets.stop(context)
    }
}

/** Widget colours: the shared [widgetColors] for light (favourite fill) and dark (surface, colour on the number). */
private class GlanceColors(color: FavouriteColor?) {
    private val light = color?.widgetColors(dark = false)
    private val dark = color?.widgetColors(dark = true)

    val background = pair(light?.background ?: LightColors.surface, dark?.background ?: DarkColors.surface)
    val text = pair(light?.text ?: LightColors.textPrimary, dark?.text ?: DarkColors.textPrimary)
    val secondary = pair(light?.secondaryText ?: LightColors.textSecondary, dark?.secondaryText ?: DarkColors.textSecondary)
    val number = pair(light?.number ?: LightColors.textPrimary, dark?.number ?: DarkColors.textPrimary)
    val panel = pair(light?.panel ?: Color.Transparent, dark?.panel ?: Color.Transparent)

    /** Glance has no border: the chip outline is a drawable, with a night version. */
    val chip = if (color == FavouriteColor.Orange) R.drawable.widget_chip_ink else R.drawable.widget_chip_white

    private fun pair(day: Color, night: Color): androidx.glance.unit.ColorProvider = ColorProvider(day = day, night = night)
}

@Composable
private fun WidgetBody(view: WidgetView, appWidgetId: Int) {
    val context = LocalContext.current
    val route = (view as? WidgetView.Showing)?.route
    val c = GlanceColors(route?.colorId?.ui)
    val modifier = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .background(c.background)
        // The launcher's own widget radius (Android 12+); older launchers draw square corners.
        .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) GlanceModifier.cornerRadius(android.R.dimen.system_app_widget_background_radius) else GlanceModifier)
        .clickable(tapAction(context, view, appWidgetId))
        .semantics { contentDescription = sentence(context, view) }
    Box(modifier) {
        when (view) {
            is WidgetView.Showing ->
                if (LocalSize.current.width >= MEDIUM_MIN_WIDTH) MediumLayout(view.route, view.content, c) else SmallLayout(view.route, view.content, c)
            WidgetView.Deleted -> MessageLayout(context.getString(R.string.widget_route_deleted), context.getString(R.string.widget_pick_another), c)
            WidgetView.NoRoutes -> MessageLayout(context.getString(R.string.widget_no_routes), context.getString(R.string.widget_add_route), c)
            WidgetView.NoData -> MessageLayout(context.getString(R.string.widget_no_times), context.getString(R.string.widget_open_to_update), c)
        }
    }
}

private val MEDIUM_MIN_WIDTH = 250.dp

/** From here the medium layout has room for a bigger number. */
private val TALL_MIN_HEIGHT = 190.dp

/** A route opens its Route screen; a deleted one opens this widget's settings; otherwise the app. */
private fun tapAction(context: Context, view: WidgetView, appWidgetId: Int): Action {
    val intent = when (view) {
        is WidgetView.Showing -> Intent(Intent.ACTION_VIEW, DeepLinks.route(view.route.id).toUri(), context, MainActivity::class.java)
        WidgetView.Deleted -> Intent(context, RouteWidgetConfigActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            // Unique per widget, so each one's PendingIntent keeps its own id.
            .setData("reisje-widget://configure/$appWidgetId".toUri())
        else -> Intent(Intent.ACTION_VIEW, DeepLinks.HOME.toUri(), context, MainActivity::class.java)
    }
    return actionStartActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
}

@Composable
private fun SmallLayout(route: WidgetSnapshot.Route, content: WidgetContent, c: GlanceColors) {
    val context = LocalContext.current
    Column(GlanceModifier.fillMaxSize().padding(16.dp)) {
        RouteLines(route, c)
        Spacer(GlanceModifier.defaultWeight())
        when (content) {
            is WidgetContent.Trains -> {
                Row(GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.End, verticalAlignment = Alignment.Bottom) {
                    CountdownNumber(content.next.minutesLeft, c)
                }
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TimeAndChip(content.next, c)
                    Spacer(GlanceModifier.width(6.dp))
                    // Takes what's left, right-aligned; WidgetCountdown.thenMinutes keeps it short enough to fit.
                    val then = WidgetCountdown.thenMinutes(content.later)
                    Text(
                        if (then.isEmpty()) "" else context.getString(R.string.widget_then, then.joinToString(", ")),
                        style = TextStyle(color = c.secondary, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight(),
                    )
                }
            }
            else -> Message(content, c)
        }
    }
}

@Composable
private fun MediumLayout(route: WidgetSnapshot.Route, content: WidgetContent, c: GlanceColors) {
    val size = LocalSize.current
    // 134 of 364 in the design: the left column takes about 40% of the inner width.
    val inner = size.width - 32.dp - 12.dp
    val left = inner * 0.4f
    // The system font has no tabular figures: a fixed column for the times keeps the chips aligned.
    val fontScale = LocalContext.current.resources.configuration.fontScale
    val timeWidth = 46.dp * fontScale
    // A narrow panel drops the chip, as on iOS, so the minutes always fit.
    val showChip = inner * 0.6f - 28.dp >= 154.dp * fontScale
    // Launchers often make it taller than the design's 170: the number grows into the extra height.
    val big = if (size.height >= TALL_MIN_HEIGHT) 68.sp else 52.sp
    Row(GlanceModifier.fillMaxSize().padding(horizontal = 16.dp)) {
        // The number's box has empty space under its baseline; less padding there puts the digits
        // level with the panel's bottom edge.
        val bottom = if (content is WidgetContent.Trains) (16.dp - (countdownSize(content.next.minutesLeft, big).value * 0.27f).dp).coerceAtLeast(0.dp) else 16.dp
        Column(GlanceModifier.width(left).fillMaxHeight().padding(top = 16.dp, bottom = bottom)) {
            RouteLines(route, c)
            when (content) {
                is WidgetContent.Trains -> {
                    Spacer(GlanceModifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) { TimeAndChip(content.next, c) }
                    Spacer(GlanceModifier.defaultWeight())
                    Row(GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.End, verticalAlignment = Alignment.Bottom) {
                        CountdownNumber(content.next.minutesLeft, c, big)
                    }
                }
                else -> {
                    Spacer(GlanceModifier.defaultWeight())
                    Message(content, c)
                }
            }
        }
        val later = (content as? WidgetContent.Trains)?.later.orEmpty()
        if (later.isNotEmpty()) {
            Spacer(GlanceModifier.width(12.dp))
            Box(GlanceModifier.defaultWeight().fillMaxHeight().padding(vertical = 16.dp)) {
                Column(GlanceModifier.fillMaxSize().background(c.panel).cornerRadius(16.dp).padding(horizontal = 14.dp, vertical = 6.dp)) {
                    later.forEach { train ->
                        // Equal shares of the panel's height, so the rows fill it at any size.
                        Row(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                            Text(time(train), style = TextStyle(color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Medium), maxLines = 1, modifier = GlanceModifier.width(timeWidth))
                            if (showChip) {
                                Spacer(GlanceModifier.width(6.dp))
                                Chip(train.trainType, c)
                            }
                            Spacer(GlanceModifier.defaultWeight())
                            Text(minutesText(LocalContext.current, train.minutesLeft), style = TextStyle(color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteLines(route: WidgetSnapshot.Route, c: GlanceColors) {
    val style = TextStyle(color = c.secondary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    Text(route.from, style = style, maxLines = 1)
    Text("→ ${route.to}", style = style, maxLines = 1)
}

/** "2 min", "1 h 5 min" or "Now": the number big, the unit small (DESIGN.md `countdownWidget`). */
@Composable
private fun CountdownNumber(minutes: Int, c: GlanceColors, size: TextUnit = 52.sp) {
    val context = LocalContext.current
    val big = countdownSize(minutes, size)
    val number = TextStyle(color = c.number, fontSize = big, fontWeight = FontWeight.Bold, fontFamily = Black)
    val unit = TextStyle(color = c.number, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    when {
        minutes <= 0 -> Text(context.getString(R.string.widget_now), style = number, maxLines = 1)
        minutes < 60 -> {
            Text("$minutes", style = number, maxLines = 1)
            Text(" " + context.getString(R.string.widget_min), style = unit, maxLines = 1, modifier = GlanceModifier.padding(bottom = unitDrop(big)))
        }
        else -> {
            Text("${minutes / 60}", style = number, maxLines = 1)
            Text(" " + context.getString(R.string.widget_hours) + " ", style = unit, maxLines = 1, modifier = GlanceModifier.padding(bottom = unitDrop(big)))
            Text("${minutes % 60}", style = number, maxLines = 1)
            Text(" " + context.getString(R.string.widget_min), style = unit, maxLines = 1, modifier = GlanceModifier.padding(bottom = unitDrop(big)))
        }
    }
}

/** "Now" and "1 h 5 min" are wider, so they stay at 40. */
private fun countdownSize(minutes: Int, size: TextUnit): TextUnit = if (minutes in 1..59) size else 40.sp

/** Lifts the unit onto the number's baseline (bottom-aligned boxes differ by the descent). */
private fun unitDrop(big: TextUnit) = (big.value * 0.2f).dp

/** Roboto Black: the heaviest system weight, closest to Figtree 800. */
private val Black = FontFamily("sans-serif-black")

@Composable
private fun TimeAndChip(train: WidgetTrain, c: GlanceColors) {
    Text(time(train), style = TextStyle(color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold), maxLines = 1)
    Spacer(GlanceModifier.width(6.dp))
    Chip(train.trainType, c)
}

/** The train-type chip: an outline only, identical for every type (DESIGN.md §6). */
@Composable
private fun Chip(type: String, c: GlanceColors) {
    Box(GlanceModifier.background(ImageProvider(c.chip)).padding(horizontal = 5.dp, vertical = 1.dp)) {
        Text(type, style = TextStyle(color = c.text, fontSize = 11.sp, fontWeight = FontWeight.Bold), maxLines = 1)
    }
}

@Composable
private fun Message(content: WidgetContent, c: GlanceColors) {
    val context = LocalContext.current
    val (title, body) = when (content) {
        is WidgetContent.FirstTomorrow ->
            context.getString(R.string.widget_no_more_trains) to context.getString(R.string.widget_first_train, time(content.train))
        else -> context.getString(R.string.widget_no_times) to context.getString(R.string.widget_open_to_update)
    }
    Text(title, style = TextStyle(color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold), maxLines = 2)
    Text(body, style = TextStyle(color = c.secondary, fontSize = 13.sp, fontWeight = FontWeight.Medium), maxLines = 2)
}

@Composable
private fun MessageLayout(title: String, body: String, c: GlanceColors) {
    Column(GlanceModifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.Bottom) {
        Text(title, style = TextStyle(color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold), maxLines = 2)
        Text(body, style = TextStyle(color = c.secondary, fontSize = 13.sp, fontWeight = FontWeight.Medium), maxLines = 3)
    }
}

private fun time(train: WidgetTrain): String = train.departure.toLocalDateTime(Amsterdam).time.let {
    "${it.hour.toString().padStart(2, '0')}:${it.minute.toString().padStart(2, '0')}"
}

private fun minutesText(context: Context, minutes: Int): String = when {
    minutes <= 0 -> context.getString(R.string.widget_now)
    minutes < 60 -> "$minutes " + context.getString(R.string.widget_min)
    else -> "${minutes / 60} ${context.getString(R.string.widget_hours)} ${minutes % 60} ${context.getString(R.string.widget_min)}"
}

/** One sentence for TalkBack, like the main card's: "Zaandam to Amsterdam C. 08:14, leaves in 2 minutes." */
private fun sentence(context: Context, view: WidgetView): String = when (view) {
    is WidgetView.Showing -> {
        val route = context.getString(R.string.widget_a11y_route, view.route.from, view.route.to)
        val name = view.route.name.takeIf { it.isNotBlank() }?.let { "$it. " }.orEmpty()
        val train = when (val content = view.content) {
            is WidgetContent.Trains -> {
                val next = content.next
                val leaves = if (next.minutesLeft <= 0) {
                    context.getString(R.string.widget_a11y_leaving_now)
                } else {
                    context.resources.getQuantityString(R.plurals.widget_a11y_leaves_in, next.minutesLeft, next.minutesLeft)
                }
                "${time(next)}, $leaves."
            }
            is WidgetContent.FirstTomorrow -> context.getString(R.string.widget_no_more_trains) + ". " +
                context.getString(R.string.widget_first_train, time(content.train)) + "."
            WidgetContent.NoTimes -> context.getString(R.string.widget_no_times) + "."
        }
        "$name$route. $train"
    }
    WidgetView.Deleted -> context.getString(R.string.widget_route_deleted) + ". " + context.getString(R.string.widget_pick_another)
    WidgetView.NoRoutes -> context.getString(R.string.widget_no_routes) + ". " + context.getString(R.string.widget_add_route)
    WidgetView.NoData -> context.getString(R.string.widget_no_times) + ". " + context.getString(R.string.widget_open_to_update)
}
