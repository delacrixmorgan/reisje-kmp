package com.dontsaybojio.reisje.data

import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** With the browser's own `fetch`, whose failures a fake engine can't show. */
class BrowserFetchTest {

    @Test
    fun noConnectionCountsAsOffline() = runTest {
        // Nothing listens there. A browser reports no connection, and an answer without CORS, the same way.
        val api = ProxyNsApi("http://localhost:1")
        for (fetch in listOf<suspend () -> Any>({ api.trips("ZD", "ASD", "en") }, { api.stations() })) {
            assertEquals(FetchError.Offline, assertFailsWith<IOException> { fetch() }.toFetchError())
        }
    }
}
