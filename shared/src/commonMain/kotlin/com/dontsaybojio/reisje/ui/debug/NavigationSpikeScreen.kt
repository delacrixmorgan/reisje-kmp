package com.dontsaybojio.reisje.ui.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val depthColors = listOf(DebugColors.Orange, DebugColors.Blue, DebugColors.Green, DebugColors.Yellow)

@Composable
internal fun NavigationSpikeScreen(depth: Int, onDeeper: () -> Unit, onBack: () -> Unit) {
    DebugScaffold(title = "Depth $depth", onBack = onBack) {
        val color = depthColors[(depth - 1) % depthColors.size]
        Box(
            Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(24.dp)).background(color),
            contentAlignment = Alignment.Center,
        ) {
            T("$depth", size = 72, weight = FontWeight.ExtraBold, color = if (color == DebugColors.Blue || color == DebugColors.Green) androidx.compose.ui.graphics.Color.White else DebugColors.Ink)
        }
        T("iOS: drag from the left edge. Android: swipe from either edge with gesture navigation; the previous screen should peek in (predictive back).", size = 15)
        DebugButton("Push depth ${depth + 1}", onClick = onDeeper)
    }
}
