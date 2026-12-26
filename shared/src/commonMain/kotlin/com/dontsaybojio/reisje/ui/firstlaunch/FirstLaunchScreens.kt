package com.dontsaybojio.reisje.ui.firstlaunch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.platform.Platform
import com.dontsaybojio.reisje.platform.currentPlatform
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.ui.components.CountdownSize
import com.dontsaybojio.reisje.ui.components.TwoPane
import com.dontsaybojio.reisje.ui.components.panePadding
import com.dontsaybojio.reisje.ui.components.screenKeys
import com.dontsaybojio.reisje.ui.theme.windowLayout
import com.dontsaybojio.reisje.resources.a11y_step_of
import com.dontsaybojio.reisje.resources.action_get_started
import com.dontsaybojio.reisje.resources.action_pick_stations_myself
import com.dontsaybojio.reisje.resources.action_skip
import com.dontsaybojio.reisje.resources.action_use_my_location
import com.dontsaybojio.reisje.resources.app_name
import com.dontsaybojio.reisje.resources.nearest_body
import com.dontsaybojio.reisje.resources.nearest_permission_next
import com.dontsaybojio.reisje.resources.nearest_permission_next_web
import com.dontsaybojio.reisje.resources.nearest_sample_label
import com.dontsaybojio.reisje.resources.nearest_title
import com.dontsaybojio.reisje.resources.welcome_attribution
import com.dontsaybojio.reisje.resources.welcome_body
import com.dontsaybojio.reisje.resources.welcome_sample_name
import com.dontsaybojio.reisje.resources.welcome_title
import com.dontsaybojio.reisje.platform.rememberLocationPermissionRequest
import com.dontsaybojio.reisje.ui.components.CountdownHero
import com.dontsaybojio.reisje.ui.components.Icon
import com.dontsaybojio.reisje.ui.components.LogoTile
import com.dontsaybojio.reisje.ui.components.PillButton
import com.dontsaybojio.reisje.ui.components.PillStyle
import com.dontsaybojio.reisje.ui.components.PlainTextButton
import com.dontsaybojio.reisje.ui.components.ReisjeIcon
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.components.TrainUi
import com.dontsaybojio.reisje.ui.splash.LocalSplash
import com.dontsaybojio.reisje.ui.theme.Elevation
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.LocalContentColor
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.Spacing
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/**
 * Welcome (`01-welcome.png`): the yellow first screen, an example main card, one button.
 * Yellow in dark mode too: it's the brand screen, and ink on yellow reads in both.
 */
@Composable
fun WelcomeScreen(onGetStarted: () -> Unit) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    val layout = ReisjeTheme.windowLayout
    // Held here, above the two layouts, so turning the phone doesn't play it again.
    val fan = rememberFanOpening()
    CompositionLocalProvider(LocalContentColor provides colors.onAction) {
        if (layout.twoPane && layout.short) {
            ShortPanes(
                Modifier.background(colors.action),
                start = {
                    WelcomeBrand()
                    Spacer(Modifier.size(Spacing.s12))
                    ExampleCard(fan)
                },
                end = {
                    Text(stringResource(Res.string.welcome_title), type.titleXL, modifier = Modifier.semantics { heading() })
                    Spacer(Modifier.size(Spacing.s12))
                    Text(stringResource(Res.string.welcome_body), type.body)
                    Spacer(Modifier.size(Spacing.s24))
                    WelcomeActions(onGetStarted)
                },
            )
        } else FullHeightColumn(Modifier.background(colors.action)) {
            Spacer(Modifier.size(Spacing.s24))
            WelcomeBrand()
            Spacer(Modifier.size(40.dp))
            ExampleCard(fan)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(Spacing.s28))
            Text(stringResource(Res.string.welcome_title), type.display, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.size(Spacing.s12))
            Text(stringResource(Res.string.welcome_body), type.body)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(Spacing.s28))
            WelcomeActions(onGetStarted)
            Spacer(Modifier.size(Spacing.s16))
        }
    }
}

@Composable
private fun WelcomeBrand() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LogoTile(size = 40.dp, onYellow = true)
        Spacer(Modifier.size(Spacing.s12))
        Text(stringResource(Res.string.app_name), ReisjeTheme.type.brand, modifier = Modifier.semantics { heading() })
    }
}

@Composable
private fun WelcomeActions(onGetStarted: () -> Unit) {
    PillButton(stringResource(Res.string.action_get_started), onGetStarted, Modifier.fillMaxWidth(), style = PillStyle.Ink)
    Spacer(Modifier.size(Spacing.s14))
    Text(
        stringResource(Res.string.welcome_attribution),
        ReisjeTheme.type.meta,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** How long the blue card is alone before the orange one fans out: long enough to be seen first. */
private const val FAN_DELAY_MS = 250L

/**
 * How far the orange card has fanned out from behind the blue one: 0 hidden, 1 at rest, briefly a
 * little over 1 as it settles. Opens once per visit to Welcome, not again on rotation, folding or
 * coming back from Nearest station. Already open when motion is reduced. Read it while drawing only.
 */
@Composable
private fun rememberFanOpening(): () -> Float {
    val reduceMotion = ReisjeTheme.reduceMotion
    var opened by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (opened || reduceMotion) 1f else 0f) }
    // The splash is still over it at first.
    val splashFinished = LocalSplash.current.finished
    LaunchedEffect(splashFinished) {
        if (splashFinished && progress.value < 1f) {
            delay(FAN_DELAY_MS)
            opened = true
            progress.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow, visibilityThreshold = 0.001f))
        }
    }
    return remember(progress) { { progress.value } }
}

/**
 * The example on Welcome: a blue main card on a tilted orange one, which [fan] opens from behind it.
 * It's the real main card component, so it follows the design and the text size. A picture only:
 * screen readers skip it (the headline below says the same thing, and the example times aren't real).
 */
@Composable
private fun ExampleCard(fan: () -> Float) {
    Box(Modifier.fillMaxWidth().padding(horizontal = Spacing.s12, vertical = Spacing.s20).clearAndSetSemantics {}) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    // At 0 it's exactly behind the blue card, so it needs no fade.
                    val open = fan()
                    rotationZ = -5f * open
                    translationX = 10.dp.toPx() * open
                    translationY = 6.dp.toPx() * open
                }
                .clip(Shapes.mainCard)
                .background(FavouriteColor.Orange.fill),
        )
        CountdownHero(
            name = stringResource(Res.string.welcome_sample_name),
            from = "Zaandam",
            to = "Amsterdam Centraal",
            color = FavouriteColor.Blue,
            train = TrainUi(departure = LocalTime(8, 14), arrival = LocalTime(8, 25), rideMinutes = 11, trainType = "IC", minutesLeft = 2),
            nextTrains = emptyList(),
            modifier = Modifier.dropShadow(Shapes.mainCard, Elevation.floating),
            countdownSize = if (ReisjeTheme.windowLayout.smallCountdown) CountdownSize.L else CountdownSize.XL,
        )
    }
}

/**
 * Nearest station (`02-nearest-station.png`): says what location is for before the system asks.
 * "Use my location" shows the system prompt; whatever the answer, the user moves on to the empty Home.
 * Skip and "I'll pick stations myself" move on without asking. [onDone] gets whether location is allowed.
 */
@Composable
fun NearestStationScreen(onDone: (locationAllowed: Boolean) -> Unit) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    // One answer only, even if a button is tapped twice while the prompt opens.
    var answered by remember { mutableStateOf(false) }
    val finish = { allowed: Boolean ->
        if (!answered) {
            answered = true
            onDone(allowed)
        }
    }
    val askForLocation = rememberLocationPermissionRequest(onResult = finish)

    val stepRow: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            StepIndicator(step = 1, steps = 2, modifier = Modifier.weight(1f))
            // Nudged so the word, not its tap area, lines up with the screen margin.
            PlainTextButton(stringResource(Res.string.action_skip), { finish(false) }, Modifier.offset(x = Spacing.s16), style = type.button)
        }
    }
    val actions: @Composable () -> Unit = {
        PillButton(stringResource(Res.string.action_use_my_location), { if (!answered) askForLocation() }, Modifier.fillMaxWidth())
        Spacer(Modifier.size(Spacing.s8))
        PlainTextButton(stringResource(Res.string.action_pick_stations_myself), { finish(false) }, Modifier.fillMaxWidth(), style = type.button)
        Spacer(Modifier.size(Spacing.s4))
        Text(
            stringResource(if (currentPlatform == Platform.Web) Res.string.nearest_permission_next_web else Res.string.nearest_permission_next),
            type.meta,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    val layout = ReisjeTheme.windowLayout
    if (layout.twoPane && layout.short) {
        ShortPanes(
            Modifier.background(colors.background),
            start = { NearbyPicture(heightLimit = 280.dp) },
            end = {
                stepRow()
                Text(stringResource(Res.string.nearest_title), type.titleL, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.size(Spacing.s8))
                Text(stringResource(Res.string.nearest_body), type.body, color = colors.textBody)
                Spacer(Modifier.size(Spacing.s20))
                actions()
            },
        )
        return
    }

    FullHeightColumn(Modifier.background(colors.background)) { screenHeight ->
        Spacer(Modifier.size(Spacing.s8))
        stepRow()
        Spacer(Modifier.size(Spacing.s20))
        NearbyPicture(heightLimit = screenHeight * 0.36f)
        Spacer(Modifier.size(Spacing.s28))
        Text(stringResource(Res.string.nearest_title), type.titleXL, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.size(Spacing.s12))
        Text(stringResource(Res.string.nearest_body), type.body, color = colors.textBody)
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.size(Spacing.s28))
        actions()
        Spacer(Modifier.size(Spacing.s16))
    }
}

/** Two short bars, the current one in ink. Read as "Step 1 of 2". */
@Composable
private fun StepIndicator(step: Int, steps: Int, modifier: Modifier = Modifier) {
    val colors = ReisjeTheme.colors
    val label = stringResource(Res.string.a11y_step_of, step, steps)
    Row(
        modifier.clearAndSetSemantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s6),
    ) {
        repeat(steps) { i ->
            Box(
                Modifier
                    .size(width = 24.dp, height = 6.dp)
                    .clip(CircleShape)
                    .background(if (i + 1 == step) colors.textPrimary else colors.controlOff),
            )
        }
    }
}

/**
 * Rings round a station, with "Zaandam · 400 m". An example, so screen readers skip it.
 * Its shape follows the design (1.14:1) but it never takes more than [maxHeight], so the buttons stay
 * on screen on short, wide screens; the rings scale with the shorter side.
 */
@Composable
private fun NearbyPicture(heightLimit: Dp) {
    val colors = ReisjeTheme.colors
    val blue = FavouriteColor.Blue
    val ring = blue.outline(colors.isDark)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(ring.copy(alpha = if (colors.isDark) 0.10f else 0.14f))
            .clearAndSetSemantics {},
    ) {
        val pictureHeight = minOf(maxWidth / 1.14f, heightLimit)
        val side = minOf(maxWidth, pictureHeight)
        Box(Modifier.fillMaxWidth().height(pictureHeight), contentAlignment = Alignment.Center) {
            Box(Modifier.size(side * 0.87f).clip(CircleShape).background(ring.copy(alpha = 0.12f)))
            Box(Modifier.size(side * 0.57f).clip(CircleShape).background(ring.copy(alpha = 0.18f)))
            Box(Modifier.size(side * 0.28f).clip(CircleShape).background(blue.fill), contentAlignment = Alignment.Center) {
                Icon(ReisjeIcon.Train, contentDescription = null, size = side * 0.11f, tint = blue.onColor)
            }
            Box(
                Modifier
                    .padding(top = side * 0.51f)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .padding(horizontal = Spacing.s12, vertical = Spacing.s4),
            ) {
                Text(stringResource(Res.string.nearest_sample_label, "Zaandam", 400), ReisjeTheme.type.buttonSmall, maxLines = 1)
            }
        }
    }
}

/**
 * First launch on a phone in landscape: the picture on the left, the text and buttons on the right,
 * each centred top to bottom and scrolling when it doesn't fit.
 */
@Composable
private fun ShortPanes(modifier: Modifier, start: @Composable ColumnScope.() -> Unit, end: @Composable ColumnScope.() -> Unit) {
    val endScroll = rememberScrollState()
    val pane: @Composable (ScrollState, @Composable ColumnScope.() -> Unit) -> Unit = { scroll, content ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .panePadding()
                .padding(horizontal = Spacing.s24)
                .padding(bottom = Spacing.s12),
            verticalArrangement = Arrangement.Center,
            content = content,
        )
    }
    TwoPane(modifier.fillMaxSize().screenKeys(endScroll), start = { pane(rememberScrollState(), start) }, end = { pane(endScroll, end) })
}

/**
 * A screen-high column with the first-launch side margins, at most 560 wide, that scrolls when its
 * content is taller (large text). Weighted spacers share out the free height when there is some.
 */
@Composable
private fun FullHeightColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.(screenHeight: Dp) -> Unit) {
    // The background fills behind the status bar; the content scrolls below it, never under its icons.
    val scroll = rememberScrollState()
    BoxWithConstraints(modifier.fillMaxSize().screenKeys(scroll).windowInsetsPadding(WindowInsets.statusBars)) {
        val screenHeight = maxHeight
        Column(
            // The side insets go outside the width limit, so the column is centred in the free space even when only one
            // side has them (iPhone Duo's status bar, a camera cut-out).
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    // Phone-width on tablets and unfolded foldables.
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .heightIn(min = screenHeight)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    .padding(horizontal = Spacing.s24),
            ) { content(screenHeight) }
        }
    }
}
