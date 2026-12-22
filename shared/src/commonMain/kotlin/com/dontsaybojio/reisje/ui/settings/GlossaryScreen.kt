package com.dontsaybojio.reisje.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.glossary_intercity
import com.dontsaybojio.reisje.resources.glossary_intercity_body
import com.dontsaybojio.reisje.resources.glossary_intro
import com.dontsaybojio.reisje.resources.glossary_other_body
import com.dontsaybojio.reisje.resources.glossary_other_title
import com.dontsaybojio.reisje.resources.glossary_sprinter
import com.dontsaybojio.reisje.resources.glossary_sprinter_body
import com.dontsaybojio.reisje.resources.glossary_which_body
import com.dontsaybojio.reisje.resources.glossary_which_title
import com.dontsaybojio.reisje.resources.title_glossary
import com.dontsaybojio.reisje.ui.components.ListCard
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.components.TrainTypeChip
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** What the labels next to a ride time mean: Sprinter (SPR) and Intercity (IC), and how they differ. */
@Composable
fun GlossaryScreen(onBack: () -> Unit) {
    SettingsPage(stringResource(Res.string.title_glossary), onBack) {
        Paragraph(stringResource(Res.string.glossary_intro))
        Spacer(Modifier.size(Spacing.s20))
        TrainTypeCard(
            code = "SPR",
            name = stringResource(Res.string.glossary_sprinter),
            body = stringResource(Res.string.glossary_sprinter_body),
            stopsAt = Stops.toSet(),
        )
        Spacer(Modifier.size(Spacing.s10))
        TrainTypeCard(
            code = "IC",
            name = stringResource(Res.string.glossary_intercity),
            body = stringResource(Res.string.glossary_intercity_body),
            stopsAt = setOf(Stops.first, 3, Stops.last),
        )
        Spacer(Modifier.size(Spacing.s24))
        PageSection(stringResource(Res.string.glossary_which_title)) { Paragraph(stringResource(Res.string.glossary_which_body)) }
        PageSection(stringResource(Res.string.glossary_other_title)) { Paragraph(stringResource(Res.string.glossary_other_body)) }
    }
}

/** The stations on the drawn line. */
private val Stops = 0..6

@Composable
private fun TrainTypeCard(code: String, name: String, body: String, stopsAt: Set<Int>) {
    ListCard {
        Column(Modifier.padding(Spacing.s16)) {
            Row(
                Modifier.semantics(mergeDescendants = true) { heading() },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(name, ReisjeTheme.type.routeName)
                TrainTypeChip(code)
            }
            Spacer(Modifier.size(Spacing.s16))
            StopsLine(stopsAt)
            Spacer(Modifier.size(Spacing.s16))
            Text(body, ReisjeTheme.type.body, color = ReisjeTheme.colors.textBody)
        }
    }
}

/** The same line for both trains: a filled dot where it stops, a small mark where it passes. The text says it too. */
@Composable
private fun StopsLine(stopsAt: Set<Int>) {
    val colors = ReisjeTheme.colors
    Canvas(Modifier.fillMaxWidth().height(20.dp).clearAndSetSemantics { }) {
        val r = 7.dp.toPx()
        val y = size.height / 2
        val step = (size.width - 2 * r) / Stops.last
        drawLine(colors.controlOff, Offset(r, y), Offset(size.width - r, y), 4.dp.toPx(), StrokeCap.Round)
        for (i in Stops) {
            val at = Offset(r + i * step, y)
            if (i in stopsAt) {
                drawCircle(colors.textPrimary, r, at)
            } else {
                drawCircle(colors.surface, 4.dp.toPx(), at)
                drawCircle(colors.iconMuted, 4.dp.toPx(), at, style = Stroke(2.dp.toPx()))
            }
        }
    }
}
