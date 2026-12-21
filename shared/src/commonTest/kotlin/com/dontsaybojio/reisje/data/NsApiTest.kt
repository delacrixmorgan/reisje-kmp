package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.testing.STATIONS_FIXTURE
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Instant

class NsApiTest {

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun tripsRequestGoesToTheProxyWithOnlyAllowedParameters() = runTest {
        val engine = MockEngine { request ->
            assertEquals("http://proxy.test/v3/trips", request.url.toString().substringBefore('?'))
            assertEquals("ZD", request.url.parameters["fromStation"])
            assertEquals("ASD", request.url.parameters["toStation"])
            assertEquals("nl", request.url.parameters["lang"])
            assertEquals("2026-12-21T08:30:00+01:00", request.url.parameters["dateTime"])
            assertNull(request.headers["Ocp-Apim-Subscription-Key"], "the app never sends an NS key")
            respond("""{"trips":[]}""", HttpStatusCode.OK, jsonHeaders)
        }
        val api = ProxyNsApi("http://proxy.test/", engine)
        api.trips("ZD", "ASD", "nl", dateTime = Instant.parse("2026-12-21T07:30:00Z"))
        assertEquals(1, engine.requestHistory.size)
    }

    @Test
    fun dateTimeIsAmsterdamTimeInTheShapeTheProxyAccepts() {
        assertEquals("2026-12-21T08:30:00+01:00", formatNsQueryDateTime(Instant.parse("2026-12-21T07:30:00Z")))
        assertEquals("2026-07-01T08:30:00+02:00", formatNsQueryDateTime(Instant.parse("2026-07-01T06:30:00Z")))
        // The same pattern as proxy/src/routes.ts.
        val proxyRule = Regex("""^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2})?([+-]\d{2}:?\d{2}|Z)?$""")
        assertTrue(proxyRule.matches(formatNsQueryDateTime(Instant.parse("2026-12-21T07:30:12.345Z"))))
    }

    @Test
    fun parsesStations() = runTest {
        val api = ProxyNsApi("http://proxy.test", MockEngine { respond(STATIONS_FIXTURE, HttpStatusCode.OK, jsonHeaders) })
        val stations = api.stations().payload.map { it.toStation() }
        assertEquals(17, stations.size)
        val asd = stations.single { it.code == "ASD" }
        assertEquals("Amsterdam Centraal", asd.name)
        assertEquals("Amsterdam C.", asd.mediumName)
        assertEquals(listOf("Amsterdam CS", "Amsterdam"), asd.synonyms)
        assertEquals(0, asd.importance)
        assertTrue(asd.isDutch)
    }

    @Test
    fun errorsAreClassified() = runTest {
        val server = ProxyNsApi("http://proxy.test", MockEngine { respond("""{"error":"NS error"}""", HttpStatusCode.BadGateway, jsonHeaders) })
        assertEquals(FetchError.Server, failureOf { server.trips("ZD", "ASD", "en") })

        val offline = ProxyNsApi("http://proxy.test", MockEngine { throw IOException("no route to host") })
        assertEquals(FetchError.Offline, failureOf { offline.trips("ZD", "ASD", "en") })

        val garbage = ProxyNsApi("http://proxy.test", MockEngine { respond("<html>", HttpStatusCode.OK, jsonHeaders) })
        assertEquals(FetchError.Server, failureOf { garbage.trips("ZD", "ASD", "en") })
    }

    private suspend fun failureOf(block: suspend () -> Unit): FetchError {
        try {
            block()
        } catch (e: Exception) {
            return e.toFetchError()
        }
        fail("expected a failure")
    }
}
