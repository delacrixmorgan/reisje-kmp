package com.dontsaybojio.reisje.ui.firstlaunch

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.a11y_step_of
import com.dontsaybojio.reisje.resources.action_get_started
import com.dontsaybojio.reisje.resources.action_pick_stations_myself
import com.dontsaybojio.reisje.resources.action_skip
import com.dontsaybojio.reisje.resources.action_use_my_location
import com.dontsaybojio.reisje.resources.app_name
import com.dontsaybojio.reisje.resources.nearest_body
import com.dontsaybojio.reisje.resources.nearest_permission_next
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
import com.dontsaybojio.reisje.ui.theme.Elevation
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.LocalContentColor
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.Spacing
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
    CompositionLocalProvider(LocalContentColor provides colors.onAction) {
        FullHeightColumn(Modifier.background(colors.action)) {
            Spacer(Modifier.size(Spacing.s24))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LogoTile(size = 40.dp, onYellow = true)
                Spacer(Modifier.size(Spacing.s12))
                Text(stringResource(Res.string.app_name), type.brand, modifier = Modifier.semantics { heading() })
            }
            Spacer(Modifier.size(40.dp))
            ExampleCard()
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(Spacing.s28))
            Text(stringResource(Res.string.welcome_title), type.display, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.size(Spacing.s12))
            Text(stringResource(Res.string.welcome_body), type.body)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(Spacing.s28))
            PillButton(stringResource(Res.string.action_get_started), onGetStarted, Modifier.fillMaxWidth(), style = PillStyle.Ink)
            Spacer(Modifier.size(Spacing.s14))
            Text(
                stringResource(Res.string.welcome_attribution),
                type.meta,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.size(Spacing.s16))
        }
    }
}

/**
 * The example on Welcome: a blue main card on a tilted orange one. It's the real main card component,
 * so it follows the design and the text size. A picture only: screen readers skip it (the headline
 * below says the same thing, and the example times aren't real).
 */
@Composable
private fun ExampleCard() {
    Box(Modifier.fillMaxWidth().padding(horizontal = Spacing.s12, vertical = Spacing.s20).clearAndSetSemantics {}) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    rotationZ = -5f
                    translationX = 10.dp.toPx()
                    translationY = 6.dp.toPx()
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

    FullHeightColumn(Modifier.background(colors.background)) { screenHeight ->
        Row(Modifier.fillMaxWidth().padding(top = Spacing.s8), verticalAlignment = Alignment.CenterVertically) {
            StepIndicator(step = 1, steps = 2, modifier = Modifier.weight(1f))
            // Nudged so the word, not its tap area, lines up with the screen margin.
            PlainTextButton(stringResource(Res.string.action_skip), { finish(false) }, Modifier.offset(x = Spacing.s16), style = type.button)
        }
        Spacer(Modifier.size(Spacing.s20))
        NearbyPicture(heightLimit = screenHeight * 0.36f)
        Spacer(Modifier.size(Spacing.s28))
        Text(stringResource(Res.string.nearest_title), type.titleXL, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.size(Spacing.s12))
        Text(stringResource(Res.string.nearest_body), type.body, color = colors.textBody)
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.size(Spacing.s28))
        PillButton(stringResource(Res.string.action_use_my_location), { if (!answered) askForLocation() }, Modifier.fillMaxWidth())
        Spacer(Modifier.size(Spacing.s8))
        PlainTextButton(stringResource(Res.string.action_pick_stations_myself), { finish(false) }, Modifier.fillMaxWidth(), style = type.button)
        Spacer(Modifier.size(Spacing.s4))
        Text(
            stringResource(Res.string.nearest_permission_next),
            type.meta,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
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
 * A screen-high column with the first-launch side margins, at most 560 wide, that scrolls when its
 * content is taller (large text). Weighted spacers share out the free height when there is some.
 */
@Composable
private fun FullHeightColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.(screenHeight: Dp) -> Unit) {
    // The background fills behind the status bar; the content scrolls below it, never under its icons.
    BoxWithConstraints(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        val screenHeight = maxHeight
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                Modifier
                    // Phone-width on tablets and unfolded foldables.
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .heightIn(min = screenHeight)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .padding(horizontal = Spacing.s24),
            ) { content(screenHeight) }
        }
    }
}
