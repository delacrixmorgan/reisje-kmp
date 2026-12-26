package com.dontsaybojio.reisje.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.dontsaybojio.reisje.platform.AppLinks
import com.dontsaybojio.reisje.platform.LinkOpener
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.method_api_body
import com.dontsaybojio.reisje.resources.method_api_stations
import com.dontsaybojio.reisje.resources.method_api_title
import com.dontsaybojio.reisje.resources.method_api_trips
import com.dontsaybojio.reisje.resources.method_countdown_body
import com.dontsaybojio.reisje.resources.method_countdown_title
import com.dontsaybojio.reisje.resources.method_left_out_body
import com.dontsaybojio.reisje.resources.method_left_out_title
import com.dontsaybojio.reisje.resources.method_ns_portal
import com.dontsaybojio.reisje.resources.method_refresh_body
import com.dontsaybojio.reisje.resources.method_server_body
import com.dontsaybojio.reisje.resources.method_source_body
import com.dontsaybojio.reisje.resources.method_source_title
import com.dontsaybojio.reisje.resources.title_methodology
import com.dontsaybojio.reisje.ui.components.Divider
import com.dontsaybojio.reisje.ui.components.LinkRow
import com.dontsaybojio.reisje.ui.components.ListCard
import com.dontsaybojio.reisje.ui.components.ReisjeIcon
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Where the times come from and what happens to them. Keep it in step with `proxy/src/routes.ts` (the
 * calls and how long answers are kept), `DepartureRepository` (how often) and `TripMapping` (what's left out).
 */
@Composable
fun MethodologyScreen(links: LinkOpener, onBack: () -> Unit) {
    SettingsPage(stringResource(Res.string.title_methodology), onBack) {
        PageSection(stringResource(Res.string.method_source_title)) {
            Paragraph(stringResource(Res.string.method_source_body))
            ListCard {
                LinkRow(
                    stringResource(Res.string.method_ns_portal),
                    { links.open(AppLinks.NS_API_PORTAL) {} },
                    icon = ReisjeIcon.External,
                )
            }
        }
        PageSection(stringResource(Res.string.method_api_title)) {
            Paragraph(stringResource(Res.string.method_api_body))
            ListCard {
                ApiCall("/v3/trips", stringResource(Res.string.method_api_trips))
                Divider(inset = Spacing.s16)
                ApiCall("/v2/stations", stringResource(Res.string.method_api_stations))
            }
            Paragraph(stringResource(Res.string.method_server_body))
        }
        PageSection(stringResource(Res.string.method_countdown_title)) {
            Paragraph(stringResource(Res.string.method_countdown_body))
            Paragraph(stringResource(Res.string.method_refresh_body))
        }
        PageSection(stringResource(Res.string.method_left_out_title)) { Paragraph(stringResource(Res.string.method_left_out_body)) }
    }
}

@Composable
private fun ApiCall(path: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.s16, vertical = Spacing.s12)) {
        Text(path, ReisjeTheme.type.routeNameSmall)
        Text(body, ReisjeTheme.type.bodySmall, color = ReisjeTheme.colors.textSecondary)
    }
}
