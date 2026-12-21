package com.dontsaybojio.reisje.ui.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dontsaybojio.reisje.domain.Amsterdam
import com.dontsaybojio.reisje.domain.CountdownState
import com.dontsaybojio.reisje.ui.components.hhmm
import com.dontsaybojio.reisje.ui.components.toTrainUi
import com.dontsaybojio.reisje.ui.theme.figtree
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Instant

/** Debug only: the phase 2 repositories, countdown and on-top rules running on live proxy data. */
@Composable
internal fun DataDebugScreen(onBack: () -> Unit, vm: DataDebugViewModel = koinViewModel()) {
    val rows by vm.rows.collectAsStateWithLifecycle()
    val queryState = rememberTextFieldState(vm.query.value)
    LaunchedEffect(queryState) { snapshotFlow { queryState.text.toString() }.collect { vm.query.value = it } }
    val results by vm.results.collectAsStateWithLifecycle()
    val stationStatus by vm.stationStatus.collectAsStateWithLifecycle()
    val nearest by vm.nearest.collectAsStateWithLifecycle()
    val tnum = TextStyle(fontFamily = figtree(), fontFeatureSettings = "tnum")

    DebugScaffold(title = "Data layer", onBack = onBack) {
        T("Refreshes every 60 s while this screen is visible; backs off on errors. ★ = on top now.", size = 13, color = DebugColors.Muted)
        if (rows.isEmpty()) T("Loading…")
        rows.forEach { row ->
            DebugCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T("${if (row.onTop) "★ " else ""}${row.favourite.name}", weight = FontWeight.Bold)
                        T("${row.favourite.from.name} → ${row.favourite.to.name}", size = 14, color = DebugColors.Muted)
                    }
                    DebugButton("Refresh", color = DebugColors.Ink) { vm.refresh(row.favourite) }
                }
                val d = row.data
                val status = buildList {
                    add("fetched ${d.fetchedAt?.hhmmss() ?: "never"}")
                    if (d.refreshing) add("refreshing…")
                    d.error?.let { add("error: $it (${d.failures} in a row)") }
                }.joinToString(" · ")
                T(status, size = 13, color = if (d.error != null) DebugColors.Orange else DebugColors.Muted)
                when (val c = row.countdown) {
                    CountdownState.NothingKnown -> T("No trains known", size = 15, color = DebugColors.Muted)
                    is CountdownState.NoMoreToday -> T(
                        "No more trains tonight · first train tomorrow ${c.firstTomorrow.departure.hhmmss().take(5)}",
                        size = 15, weight = FontWeight.SemiBold,
                    )
                    is CountdownState.Trains -> c.trains.take(5).forEach { t ->
                        val ui = t.toTrainUi()
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            val delay = if (t.departure.delayMinutes > 0) " +${t.departure.delayMinutes}" else ""
                            T("${ui.departure.hhmm()}$delay", size = 17, weight = FontWeight.Bold, style = tnum,
                                color = if (t.departure.delayMinutes > 0) DebugColors.Orange else DebugColors.Ink)
                            T("  ${ui.trainType} · ${ui.rideMinutes} min ride", size = 13, color = DebugColors.Muted, modifier = Modifier.weight(1f))
                            T(if (t.isLeavingNow) "Now" else "${t.minutesLeft} min", size = 20, weight = FontWeight.ExtraBold, style = tnum)
                        }
                    }
                }
            }
        }

        T("Stations", size = 20, weight = FontWeight.Bold)
        T(stationStatus, size = 13, color = DebugColors.Muted)
        BasicTextField(
            state = queryState,
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = TextStyle(fontSize = 17.sp, color = DebugColors.Ink),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(14.dp),
            decorator = { inner ->
                if (queryState.text.isEmpty()) T("Search: try “ams c”, “den bosch”, “liege”", color = DebugColors.Muted)
                inner()
            },
        )
        results.forEach { s ->
            T("${s.name}  ·  ${s.code} · ${s.country}${if (s.synonyms.isNotEmpty()) " · aka ${s.synonyms.joinToString()}" else ""}", size = 14)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DebugButton("Near Zaandam", color = DebugColors.Blue) { vm.findNearest("Zaanstad centre", 52.4380, 4.8270) }
            DebugButton("Near Berlin", color = DebugColors.Blue) { vm.findNearest("Berlin", 52.5200, 13.4050) }
        }
        nearest?.let { (label, n) ->
            T(
                if (n == null) "$label: no Dutch station within 25 km"
                else "$label: ${n.station.name} (${n.station.code}), ${(n.distanceMeters / 100).toInt() / 10.0} km",
                size = 14, weight = FontWeight.SemiBold,
            )
        }
    }
}

private fun Instant.hhmmss(): String = toLocalDateTime(Amsterdam).let {
    "${it.hour.toString().padStart(2, '0')}:${it.minute.toString().padStart(2, '0')}:${it.second.toString().padStart(2, '0')}"
}
