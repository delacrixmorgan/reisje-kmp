package com.dontsaybojio.reisje.domain

import com.dontsaybojio.reisje.data.ProxyNsApi
import com.dontsaybojio.reisje.data.StationsResponseDto
import com.dontsaybojio.reisje.data.toStation
import com.dontsaybojio.reisje.testing.STATIONS_FIXTURE
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StationSearchTest {

    private val stations = ProxyNsApi.json.decodeFromString<StationsResponseDto>(STATIONS_FIXTURE).payload.map { it.toStation() }

    private fun codes(query: String, limit: Int = 20) = StationSearch.search(stations, query, limit).map { it.code }
    private fun first(query: String) = codes(query).firstOrNull()

    @Test
    fun findsByCodeNameAndSynonym() {
        assertEquals("ASD", first("asd"))
        assertEquals("ASD", first("Amsterdam")) // a synonym of Amsterdam Centraal
        assertEquals("ASD", first("ams c"))
        assertEquals("ASD", first("amsterdam cs"))
        assertEquals("GVC", first("den haag"))
        assertEquals("KOLN", first("keulen"))
        assertEquals("SHL", first("amsterdam airport"))
    }

    @Test
    fun ignoresAccentsCaseAndPunctuation() {
        assertEquals("HT", first("'s-Hertogenbosch"))
        assertEquals("HT", first("s hertogenbosch"))
        assertEquals("HT", first("hertogenbosch"))
        assertEquals("HT", first("DEN BOSCH"))
        assertEquals("LUIK", first("liege"))
        assertEquals("KOLN", first("köln"))
        assertEquals("KOLN", first("koln"))
    }

    @Test
    fun ranksNameStartsBeforeWordStartsAndBiggerStationsFirst() {
        // Zaandam (intercity) and Zaandam Kogerveld (sprinter) start with "zaan"; Koog aan de Zaan has it as a word.
        assertEquals(listOf("ZD", "ZDK", "KZ"), codes("zaan"))
        // All Amsterdam stations: Centraal (exact synonym) first, then the rest by size, then A–Z.
        assertEquals(listOf("ASD", "ASS", "ASA", "ASDZ"), codes("amsterdam").take(4))
    }

    @Test
    fun dutchStationsComeFirstWithinATier() {
        fun s(code: String, country: String) = Station(code, "Bergen", null, country, null, null, emptyList(), importance = 6)
        val list = listOf(s("BERGEN-N", "N"), s("BERGEN-NL", "NL"))
        assertEquals(listOf("BERGEN-NL", "BERGEN-N"), StationSearch.search(list, "bergen").map { it.code })
    }

    @Test
    fun emptyQueryAndLimit() {
        assertEquals(emptyList(), codes("   "))
        assertEquals(2, codes("a", limit = 2).size)
        assertEquals(emptyList(), codes("xyzzy"))
    }

    @Test
    fun nearestDutchStation() {
        assertEquals("ZD", NearestStation.find(stations, 52.4380, 4.8270)?.station?.code)
        assertEquals("ZDK", NearestStation.find(stations, 52.4560, 4.8230)?.station?.code)
        // Abroad: Brussels-Noord is in the list but isn't Dutch, and no Dutch station is within 25 km.
        assertNull(NearestStation.find(stations, 50.8600, 4.3610))
        assertNull(NearestStation.find(stations, 52.5200, 13.4050))
    }

    @Test
    fun preciseReadingSuggestsTheNearestStation() {
        // About 100 m from Zaandam: precise (30 m) or unknown accuracy both take it.
        assertEquals("ZD", NearestStation.suggest(stations, 52.4380, 4.8140, accuracyMeters = 30.0)?.station?.code)
        assertEquals("ZD", NearestStation.suggest(stations, 52.4380, 4.8140, accuracyMeters = null)?.station?.code)
        // Up to 200 m counts as precise, even where two stations are close together (Kogerveld and Koog, 1 km apart).
        assertEquals("ZDK", NearestStation.suggest(stations, 52.4570, 4.8170, accuracyMeters = 200.0)?.station?.code)
        // Abroad: still nothing.
        assertNull(NearestStation.suggest(stations, 50.8600, 4.3610, accuracyMeters = 10.0))
    }

    @Test
    fun approximateReadingSuggestsOnlyWhenNoOtherStationCouldBeNearer() {
        // Approximate (2 km) at Zaandam: Kogerveld is 2 km further, which the 2 km circle can't rule out.
        assertNull(NearestStation.suggest(stations, 52.4389, 4.8136, accuracyMeters = 2_000.0))
        // In Den Bosch the next station in the list is far away: the suggestion stands.
        assertEquals("HT", NearestStation.suggest(stations, 51.6905, 5.2936, accuracyMeters = 2_000.0)?.station?.code)
        // A little better than 1 km is enough at Zaandam (Kogerveld is just over 2 km further).
        assertEquals("ZD", NearestStation.suggest(stations, 52.4389, 4.8136, accuracyMeters = 900.0)?.station?.code)
    }

    @Test
    fun distanceIsPlausible() {
        val zd = stations.first { it.code == "ZD" }
        val asd = stations.first { it.code == "ASD" }
        val km = NearestStation.distanceMeters(zd.lat!!, zd.lng!!, asd.lat!!, asd.lng!!) / 1000
        assertTrue(km in 8.0..10.0, "ZD → ASD is about 9 km as the crow flies, got $km")
    }
}
