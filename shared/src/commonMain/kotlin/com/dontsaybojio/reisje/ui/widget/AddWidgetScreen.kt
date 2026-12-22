package com.dontsaybojio.reisje.ui.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dontsaybojio.reisje.domain.Amsterdam
import com.dontsaybojio.reisje.ui.components.TwoPane
import com.dontsaybojio.reisje.ui.components.pageWidth
import com.dontsaybojio.reisje.ui.components.panePadding
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.windowLayout
import com.dontsaybojio.reisje.domain.WidgetContent
import com.dontsaybojio.reisje.platform.WidgetSize
import com.dontsaybojio.reisje.presentation.AddWidgetViewModel
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.a11y_widget_preview
import com.dontsaybojio.reisje.resources.action_add_to_home_screen
import com.dontsaybojio.reisje.resources.action_done
import com.dontsaybojio.reisje.resources.cd_close
import com.dontsaybojio.reisje.resources.title_add_widget
import com.dontsaybojio.reisje.resources.widget_pin_failed
import com.dontsaybojio.reisje.resources.widget_preview_sample
import com.dontsaybojio.reisje.resources.widget_saved
import com.dontsaybojio.reisje.resources.widget_size_lock_screen
import com.dontsaybojio.reisje.resources.widget_size_medium
import com.dontsaybojio.reisje.resources.widget_size_small
import com.dontsaybojio.reisje.resources.widget_steps_android_manual_1
import com.dontsaybojio.reisje.resources.widget_steps_android_manual_2
import com.dontsaybojio.reisje.resources.widget_steps_android_manual_3
import com.dontsaybojio.reisje.resources.widget_steps_android_pin_1
import com.dontsaybojio.reisje.resources.widget_steps_android_pin_2
import com.dontsaybojio.reisje.resources.widget_steps_android_pin_3
import com.dontsaybojio.reisje.resources.widget_steps_ios_home_1
import com.dontsaybojio.reisje.resources.widget_steps_ios_home_2
import com.dontsaybojio.reisje.resources.widget_steps_ios_home_3
import com.dontsaybojio.reisje.resources.widget_steps_ios_lock_1
import com.dontsaybojio.reisje.resources.widget_steps_ios_lock_2
import com.dontsaybojio.reisje.resources.widget_steps_ios_lock_3
import com.dontsaybojio.reisje.ui.components.Icon
import com.dontsaybojio.reisje.ui.components.ListCard
import com.dontsaybojio.reisje.ui.components.PageTitleBar
import com.dontsaybojio.reisje.ui.components.PillButton
import com.dontsaybojio.reisje.ui.components.ReisjeIcon
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.components.TrainUi
import com.dontsaybojio.reisje.ui.components.routeText
import com.dontsaybojio.reisje.ui.components.trainSentence
import com.dontsaybojio.reisje.ui.theme.MinSize
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Spacing
import com.dontsaybojio.reisje.ui.ui
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** How this phone adds widgets, which decides the size chips, the steps and the button. */
enum class WidgetHost {
    /** Steps only; the Home Screen or Lock Screen is edited by hand. Button: "Done". */
    IOS,

    /** The app pins the widget itself: "Add to home screen" (`05d-add-widget-android.png`). */
    AndroidPin,

    /** A launcher that can't pin from an app: steps only. */
    AndroidManual,
}

/**
 * Add a widget (`05a`–`05d`): after saving a New favourite ([justSaved] shows "… is saved."), from
 * Route's ··· menu and from the touch-and-hold menu on Home. The preview is the favourite's own
 * trains, drawn with the widget components.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddWidgetScreen(
    vm: AddWidgetViewModel,
    justSaved: Boolean,
    host: WidgetHost,
    onPin: (WidgetSize) -> Boolean,
    onClose: () -> Unit,
) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val favourite = uiState.favourite
    val preview = uiState.preview
    LaunchedEffect(favourite) { if (favourite == null) onClose() }
    val f = favourite ?: return

    val sizes = if (host == WidgetHost.IOS) WidgetSize.entries else listOf(WidgetSize.Small, WidgetSize.Medium)
    var size by rememberSaveable { mutableStateOf(WidgetSize.Small) }
    var pinFailed by rememberSaveable { mutableStateOf(false) }
    val colors = ReisjeTheme.colors

    val layout = ReisjeTheme.windowLayout

    // The parts of the page; the window's size decides how they are arranged.
    val titleBar: @Composable () -> Unit = {
        PageTitleBar(
            title = stringResource(Res.string.title_add_widget),
            navigationIcon = ReisjeIcon.Close,
            navigationLabel = stringResource(Res.string.cd_close),
            onNavigate = onClose,
        )
    }
    val saved: @Composable () -> Unit = {
        if (justSaved) {
            SavedCard(stringResource(Res.string.widget_saved, routeText(f.from.name, f.to.name)))
            Spacer(Modifier.size(Spacing.s16))
        }
    }
    val sizeChips: @Composable () -> Unit = {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s10), verticalArrangement = Arrangement.spacedBy(Spacing.s10)) {
            sizes.forEach { s -> ChoiceChip(stringResource(s.label), selected = s == size, onClick = { size = s; pinFailed = false }) }
        }
    }
    // The preview band: yellow, light in both themes, so the widget reads as an object on it.
    val previewBand: @Composable (Modifier) -> Unit = { modifier ->
        val route = WidgetRouteUi(f.from.compactName, f.to.compactName, f.color.ui)
        val sentence = previewSentence(f.name, f.from.compactName, f.to.compactName, preview.content)
        Box(
            modifier
                .fillMaxWidth()
                .background(colors.action.copy(alpha = if (colors.isDark) 0.22f else 0.4f))
                .padding(vertical = if (layout.short) Spacing.s16 else Spacing.s24, horizontal = Spacing.s12)
                .clearAndSetSemantics { contentDescription = sentence },
            contentAlignment = Alignment.Center,
        ) {
            ScaleToFit {
                when (size) {
                    WidgetSize.Small -> SmallWidget(route, preview.content)
                    WidgetSize.Medium -> MediumWidget(route, preview.content)
                    WidgetSize.LockScreen -> LockScreenWidgets(route, preview.content, preview.now, Modifier.width(360.dp))
                }
            }
        }
        if (preview.sample) {
            Text(
                stringResource(Res.string.widget_preview_sample),
                ReisjeTheme.type.caption,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.s8, start = Spacing.screen, end = Spacing.screen),
            )
        }
    }
    val steps: @Composable () -> Unit = {
        Steps(stepsFor(host, size), Modifier.padding(horizontal = Spacing.screen))
        if (pinFailed) {
            Spacer(Modifier.size(Spacing.s16))
            Text(
                stringResource(Res.string.widget_pin_failed),
                ReisjeTheme.type.bodySmall,
                color = colors.destructiveText,
                modifier = Modifier.padding(horizontal = Spacing.screen),
            )
        }
    }
    val button: @Composable () -> Unit = {
        val buttonModifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.screen).padding(top = Spacing.s8, bottom = Spacing.s16)
        if (host == WidgetHost.AndroidPin && !pinFailed) {
            PillButton(
                stringResource(Res.string.action_add_to_home_screen),
                onClick = { if (!onPin(size)) pinFailed = true },
                modifier = buttonModifier,
            )
        } else {
            PillButton(stringResource(Res.string.action_done), onClick = onClose, modifier = buttonModifier)
        }
    }
    val pageScroll = rememberScrollState()
    val stepsScroll = rememberScrollState()

    Box(Modifier.fillMaxSize().background(colors.background)) {
        if (layout.twoPane) {
            // The preview on the left, what to do with it on the right.
            TwoPane(
                Modifier.fillMaxSize(),
                start = {
                    Column(Modifier.fillMaxSize().verticalScroll(pageScroll).panePadding()) {
                        titleBar()
                        Spacer(Modifier.size(Spacing.s12))
                        Column(Modifier.padding(horizontal = Spacing.screen).padding(bottom = Spacing.s16)) {
                            sizeChips()
                            Spacer(Modifier.size(Spacing.s16))
                            previewBand(Modifier.clip(Shapes.mainCard))
                        }
                    }
                },
                end = {
                    Column(Modifier.fillMaxSize().panePadding()) {
                        Column(Modifier.weight(1f).verticalScroll(stepsScroll)) {
                            // Level with the size chips.
                            Spacer(Modifier.size(MinSize.touch + Spacing.s12))
                            Column(Modifier.padding(horizontal = Spacing.screen)) { saved() }
                            steps()
                            Spacer(Modifier.size(Spacing.s16))
                        }
                        button()
                    }
                },
            )
        } else {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).pageWidth()) {
                Column(Modifier.weight(1f).verticalScroll(pageScroll)) {
                    titleBar()
                    Spacer(Modifier.size(Spacing.s12))
                    Column(Modifier.padding(horizontal = Spacing.screen)) {
                        saved()
                        sizeChips()
                    }
                    Spacer(Modifier.size(Spacing.s16))
                    previewBand(Modifier)
                    Spacer(Modifier.size(Spacing.s20))
                    steps()
                    Spacer(Modifier.size(Spacing.s16))
                }
                button()
            }
        }
    }
}

private val WidgetSize.label: StringResource
    get() = when (this) {
        WidgetSize.Small -> Res.string.widget_size_small
        WidgetSize.Medium -> Res.string.widget_size_medium
        WidgetSize.LockScreen -> Res.string.widget_size_lock_screen
    }

private fun stepsFor(host: WidgetHost, size: WidgetSize): List<StringResource> = when {
    host == WidgetHost.IOS && size == WidgetSize.LockScreen ->
        listOf(Res.string.widget_steps_ios_lock_1, Res.string.widget_steps_ios_lock_2, Res.string.widget_steps_ios_lock_3)
    host == WidgetHost.IOS ->
        listOf(Res.string.widget_steps_ios_home_1, Res.string.widget_steps_ios_home_2, Res.string.widget_steps_ios_home_3)
    host == WidgetHost.AndroidPin ->
        listOf(Res.string.widget_steps_android_pin_1, Res.string.widget_steps_android_pin_2, Res.string.widget_steps_android_pin_3)
    else ->
        listOf(Res.string.widget_steps_android_manual_1, Res.string.widget_steps_android_manual_2, Res.string.widget_steps_android_manual_3)
}

/** "✓ Zaandam → Amsterdam Centraal is saved." on a white card. */
@Composable
private fun SavedCard(text: String) {
    val colors = ReisjeTheme.colors
    ListCard {
        Row(
            Modifier.fillMaxWidth().heightIn(min = MinSize.formRow).padding(horizontal = Spacing.s16, vertical = Spacing.s12),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(colors.action), contentAlignment = Alignment.Center) {
                Icon(ReisjeIcon.Check, contentDescription = null, size = 18.dp, tint = colors.onAction)
            }
            Text(text, ReisjeTheme.type.routeNameSmall, modifier = Modifier.weight(1f))
        }
    }
}

/** A size chip: outlined when off, ink-filled when on (`05a`). */
@Composable
private fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = ReisjeTheme.colors
    Box(
        Modifier
            .heightIn(min = MinSize.touch)
            .clip(CircleShape)
            .then(if (selected) Modifier.background(colors.textPrimary) else Modifier.border(1.5.dp, colors.textPrimary, CircleShape))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = Spacing.s18, vertical = Spacing.s10),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, ReisjeTheme.type.button, color = if (selected) colors.background else colors.textPrimary, maxLines = 1)
    }
}

/** Numbered steps: an ink circle with the number, then the step. */
@Composable
private fun Steps(steps: List<StringResource>, modifier: Modifier = Modifier) {
    val colors = ReisjeTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s16)) {
        steps.forEachIndexed { i, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s16)) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(colors.textPrimary), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", ReisjeTheme.type.caption, color = colors.background)
                }
                Text(stringResource(step), ReisjeTheme.type.body, color = colors.textBody, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** What a screen reader says for the preview: the main card's sentence, prefixed with "Preview of the widget." */
@Composable
private fun previewSentence(name: String, from: String, to: String, content: WidgetContent): String {
    val train = (content as? WidgetContent.Trains)?.next?.let {
        TrainUi(it.departure.toLocalDateTime(Amsterdam).time, arrival = null, rideMinutes = it.rideMinutes, trainType = it.trainType, minutesLeft = it.minutesLeft)
    }
    return stringResource(Res.string.a11y_widget_preview, trainSentence(name.ifBlank { null }, from, to, train))
}

/**
 * Shows a widget at its real size, or scaled down to fit a narrow phone (a medium widget is 364
 * wide), like a picture of it rather than a reflowed layout.
 */
@Composable
private fun ScaleToFit(content: @Composable () -> Unit) {
    Layout(content) { measurables, constraints ->
        val placeable = measurables.single().measure(Constraints())
        val scale = if (constraints.hasBoundedWidth && placeable.width > constraints.maxWidth) {
            constraints.maxWidth.toFloat() / placeable.width
        } else {
            1f
        }
        val width = (placeable.width * scale).toInt()
        val height = (placeable.height * scale).toInt()
        layout(width, height) {
            placeable.placeWithLayer(0, 0) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}
