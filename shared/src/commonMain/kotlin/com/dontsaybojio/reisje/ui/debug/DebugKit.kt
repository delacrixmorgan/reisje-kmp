package com.dontsaybojio.reisje.ui.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Bare-bones building blocks for phase 0 debug and spike screens only.
 * The real design system (ReisjeTheme, components, string resources) arrives in phase 1.
 */
internal object DebugColors {
    val Ink = Color(0xFF202221)
    val Orange = Color(0xFFF26522)
    val Yellow = Color(0xFFFFC80B)
    val Green = Color(0xFF00712A)
    val Blue = Color(0xFF005599)
    val Paper = Color(0xFFF7F4EE)
    val Line = Color(0x1F202221)
    val Muted = Color(0x99202221)
}

@Composable
internal fun T(
    text: String,
    size: Int = 17,
    weight: FontWeight = FontWeight.Normal,
    color: Color = DebugColors.Ink,
    style: TextStyle = TextStyle.Default,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.merge(TextStyle(fontSize = size.sp, fontWeight = weight, color = color)),
    )
}

@Composable
internal fun DebugScaffold(
    title: String,
    onBack: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(DebugColors.Paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (onBack != null) {
                Row(
                    Modifier.size(44.dp).clip(CircleShape).background(DebugColors.Line).clickable(onClick = onBack),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) { T("←", size = 20, weight = FontWeight.Bold) }
            }
            T(title, size = 22, weight = FontWeight.Bold)
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
internal fun DebugButton(label: String, color: Color = DebugColors.Orange, onClick: () -> Unit) {
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(color)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Ink on orange and yellow (see DESIGN.md), white on the darker colours.
        val onColor = if (color == DebugColors.Orange || color == DebugColors.Yellow) DebugColors.Ink else Color.White
        T(label, weight = FontWeight.SemiBold, color = onColor)
    }
}

@Composable
internal fun DebugCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

@Composable
internal fun DebugRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            T(title, weight = FontWeight.SemiBold)
            T(subtitle, size = 14, color = DebugColors.Muted)
        }
        Spacer(Modifier.size(8.dp))
        T("→", size = 20, color = DebugColors.Muted)
    }
}
