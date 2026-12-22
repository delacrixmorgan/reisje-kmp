package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.domain.Amsterdam
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.format
import kotlinx.datetime.format.DateTimeComponents
import kotlinx.datetime.format.char
import kotlinx.datetime.offsetIn
import kotlinx.serialization.json.Json
import kotlin.time.Instant

/**
 * The NS Reisinformatie endpoints the app uses. In the app this is always [ProxyNsApi]:
 * the app never calls NS directly. Tests use fakes.
 */
interface NsApi {
    /**
     * `GET /v3/trips`. With [dateTime], NS returns trips around that moment instead of now
     * ("Show later trains").
     */
    suspend fun trips(fromStation: String, toStation: String, lang: String, dateTime: Instant? = null): TripsResponseDto

    /** `GET /v2/stations`: every station NS knows (about 785, 400 KB). */
    suspend fun stations(): StationsResponseDto
}

/**
 * Talks to the Reisje proxy (proxy/), which adds the NS subscription key.
 * The app only knows [baseUrl]. [engine] is for tests (Ktor's MockEngine).
 */
class ProxyNsApi(baseUrl: String, engine: HttpClientEngine? = null) : NsApi {

    private val config: HttpClientConfig<*>.() -> Unit = {
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) { requestTimeoutMillis = 15_000 }
        defaultRequest { url(baseUrl.trimEnd('/') + "/") }
        expectSuccess = true
    }
    private val client = if (engine != null) HttpClient(engine, config) else HttpClient(config)

    override suspend fun trips(fromStation: String, toStation: String, lang: String, dateTime: Instant?): TripsResponseDto = browserErrorsAsIo {
        client.get("v3/trips") {
            parameter("fromStation", fromStation)
            parameter("toStation", toStation)
            parameter("lang", lang)
            if (dateTime != null) parameter("dateTime", formatNsQueryDateTime(dateTime))
        }.body()
    }

    override suspend fun stations(): StationsResponseDto = browserErrorsAsIo { client.get("v2/stations").body() }

    companion object {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    }
}

/**
 * "2026-12-20T14:20:00+01:00": Amsterdam local time with its offset, whole seconds.
 * The proxy's allow-list accepts exactly this shape (proxy/src/routes.ts).
 */
fun formatNsQueryDateTime(instant: Instant): String =
    instant.format(nsQueryDateTimeFormat, instant.offsetIn(Amsterdam))

private val nsQueryDateTimeFormat = DateTimeComponents.Format {
    date(LocalDate.Formats.ISO)
    char('T')
    hour(); char(':'); minute(); char(':'); second()
    offset(UtcOffset.Formats.ISO)
}
