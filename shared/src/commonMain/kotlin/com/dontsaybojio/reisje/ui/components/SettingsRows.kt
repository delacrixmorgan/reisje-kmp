package com.dontsaybojio.reisje.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.ui.theme.MinSize
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Shapes
import com.dontsaybojio.reisje.ui.theme.Spacing

/**
 * A row that opens something, for Settings: a label, the current choice ([value]) and an icon that says
 * where it goes ([ReisjeIcon.ChevronRight] stays in the app, [ReisjeIcon.External] leaves it). At large
 * text the value moves under the label. [destructive] colours it red, for a row that deletes something.
 */
@Composable
fun LinkRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    icon: ReisjeIcon = ReisjeIcon.ChevronRight,
    padding: Dp = Spacing.s16,
    destructive: Boolean = false,
) {
    val colors = ReisjeTheme.colors
    val type = ReisjeTheme.type
    val stacked = ReisjeTheme.isLargeText
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = MinSize.formRow)
            .tapTarget(Shapes.card, inside = true)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = padding, vertical = Spacing.s10),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, type.body.copy(fontWeight = type.routeName.fontWeight), color = if (destructive) colors.destructiveText else colors.textPrimary)
            if (value != null && stacked) Text(value, type.body, color = colors.textSecondary)
        }
        if (value != null && !stacked) Text(value, type.body, color = colors.textSecondary)
        Icon(icon, contentDescription = null, size = 18.dp, tint = if (destructive) colors.destructiveText else colors.iconMuted)
    }
}

/** One of several choices. Put them in a `Column` with `Modifier.selectableGroup()`. The whole row selects. */
@Composable
fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val type = ReisjeTheme.type
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = MinSize.formRow)
            .tapTarget(Shapes.dayButton)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .radioState(selected)
            .padding(vertical = Spacing.s10),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, type.body.copy(fontWeight = type.routeName.fontWeight), modifier = Modifier.weight(1f))
        RadioMark(selected)
    }
}

/** Yellow with an ink dot when selected, like the toggle's "on"; an empty ring otherwise. */
@Composable
private fun RadioMark(selected: Boolean) {
    val colors = ReisjeTheme.colors
    Canvas(Modifier.size(24.dp)) {
        if (selected) {
            drawCircle(colors.action)
            drawCircle(colors.onAction, radius = 5.dp.toPx())
        } else {
            val line = 2.dp.toPx()
            drawCircle(colors.textSecondary, radius = (size.minDimension - line) / 2, style = Stroke(line))
        }
    }
}
