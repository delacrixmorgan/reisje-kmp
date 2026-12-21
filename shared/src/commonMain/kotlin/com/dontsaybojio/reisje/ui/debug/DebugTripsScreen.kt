package com.dontsaybojio.reisje.ui.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.data.MappedTrip
import com.dontsaybojio.reisje.data.ProxyNsApi
import com.dontsaybojio.reisje.data.map
import com.dontsaybojio.reisje.domain.Departure
import com.dontsaybojio.reisje.data.WidgetSync
import org.koin.mp.KoinPlatform
import com.dontsaybojio.reisje.platform.PlatformHooks
import com.dontsaybojio.reisje.ui.theme.figtree
import kotlinx.coroutines.launch
import com.dontsaybojio.reisje.domain.Amsterdam
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

private val amsterdam = Amsterdam

private sealed interface TripsState {
    data object Loading : TripsState
    data class Loaded(val trips: List<MappedTrip>, val at: Instant) : TripsState
    data class Failed(val message: String) : TripsState
}

@Composable
internal fun DebugTripsScreen(hooks: PlatformHooks, onBack: () -> Unit) {
    val api = remember(hooks.proxyBaseUrl) { ProxyNsApi(hooks.proxyBaseUrl) }
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<TripsState>(TripsState.Loading) }
    var reload by remember { mutableIntStateOf(0) }
    var widgetStatus by remember { mutableStateOf<String?>(null) }
    val tnum = TextStyle(fontFamily = figtree(), fontFeatureSettings = "tnum")

    LaunchedEffect(reload) {
        state = TripsState.Loading
        state = runCatching { api.trips("ZD", "ASD", lang = "en") }
            .fold(
                onSuccess = { r -> TripsState.Loaded(r.trips.map { it.map() }, Clock.System.now()) },
                onFailure = { e -> TripsState.Failed("${e::class.simpleName}: ${e.message}") },
            )
    }

    val widgetSync = remember { KoinPlatform.getKoin().get<WidgetSync>() }

    /** Phase 6: fetch every favourite (two pages) and rewrite the widget snapshot, as background work does. */
    fun refreshWidgets() {
        widgetStatus = "Refreshing widgets…"
        scope.launch {
            widgetStatus = runCatching { widgetSync.refresh() to widgetSync.write() }.fold(
                { (failures, snapshot) ->
                    val trains = snapshot.routes.joinToString { "${it.from}→${it.to}: ${it.departures.size}" }
                    "Widget snapshot written · ${snapshot.routes.size} routes · $failures failed · trains $trains"
                },
                { "Widget refresh failed: ${it.message}" },
            )
        }
    }

    DebugScaffold(title = "ZD → ASD", onBack = onBack) {
        T("GET ${hooks.proxyBaseUrl}/v3/trips?fromStation=ZD&toStation=ASD", size = 13, color = DebugColors.Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DebugButton("Reload") { reload++ }
            DebugButton("Refresh widgets", color = DebugColors.Blue) { refreshWidgets() }
        }
        widgetStatus?.let { T(it, size = 14, weight = FontWeight.SemiBold, color = DebugColors.Green) }

        when (val s = state) {
            TripsState.Loading -> T("Loading…")
            is TripsState.Failed -> DebugCard {
                T("Request failed", weight = FontWeight.Bold, color = DebugColors.Orange)
                T(s.message, size = 14)
                T("Is the proxy running? cd proxy && npm run dev", size = 13, color = DebugColors.Muted)
            }
            is TripsState.Loaded -> {
                val kept = s.trips.mapNotNull { it.departure }
                val dropped = s.trips.filter { it.dropped != null }
                T("${s.trips.size} trips from NS · ${kept.size} shown · ${dropped.size} dropped · fetched ${s.at.hhmmss()}", size = 14, weight = FontWeight.SemiBold)
                kept.forEach { DepartureLine(it, s.at, tnum) }
                if (dropped.isNotEmpty()) {
                    T("Dropped (never reach the UI)", size = 13, color = DebugColors.Muted)
                    dropped.forEach { m ->
                        val leg = m.trip.legs.firstOrNull()
                        T("${m.dropped} · ${leg?.origin?.plannedDateTime ?: "?"} · transfers ${m.trip.transfers} · ${m.trip.status}", size = 13, color = DebugColors.Muted)
                    }
                }
            }
        }
    }
}

/** Minutes on the right, departure time / ride / train type on the left (DESIGN.md). */
@Composable
private fun DepartureLine(d: Departure, now: Instant, tnum: TextStyle) {
    val minutes = ((d.departure - now).inWholeSeconds / 60).coerceAtLeast(0)
    DebugCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val delay = if (d.delayMinutes > 0) "  +${d.delayMinutes}" else ""
                T("${d.departure.hhmm()}$delay", size = 20, weight = FontWeight.Bold, style = tnum,
                    color = if (d.delayMinutes > 0) DebugColors.Orange else DebugColors.Ink)
                T("${d.rideMinutes} min ride · ${d.trainType} · track ${d.track ?: "–"} · planned ${d.plannedDeparture.hhmm()}", size = 13, color = DebugColors.Muted)
            }
            T(if (minutes == 0L) "Now" else "$minutes min", size = 28, weight = FontWeight.ExtraBold, style = tnum)
        }
    }
}

private fun Instant.hhmm(): String = toLocalDateTime(amsterdam).let { "${it.hour.pad()}:${it.minute.pad()}" }
private fun Instant.hhmmss(): String = toLocalDateTime(amsterdam).let { "${it.hour.pad()}:${it.minute.pad()}:${it.second.pad()}" }
private fun Int.pad() = toString().padStart(2, '0')
