package com.dontsaybojio.reisje.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant

/**
 * Contract test against a trimmed copy of a real NS `/v3/trips` ZD → ASD response (2026-12-20),
 * with one synthetic cancelled trip and one synthetic trip with a transfer added.
 */
class TripMappingTest {

    private val response = ProxyNsApi.json.decodeFromString<TripsResponseDto>(FIXTURE)

    @Test
    fun cancelledAndTransferTripsNeverReachTheUi() {
        val mapped = response.trips.map { it.map() }
        assertEquals(DropReason.Cancelled, mapped.single { it.trip.uid == "synthetic-cancelled" }.dropped)
        assertEquals(DropReason.Transfer, mapped.single { it.trip.uid == "synthetic-transfer" }.dropped)

        val departures = response.toDepartures()
        assertEquals(3, departures.size)
        assertEquals(listOf("SPR", "IC", "SPR"), departures.map { it.trainType })
    }

    @Test
    fun usesActualDepartureTimeWhenDelayed() {
        val first = response.toDepartures().first()
        assertEquals(Instant.parse("2026-12-20T13:20:00Z"), first.plannedDeparture)
        assertEquals(Instant.parse("2026-12-20T13:21:00Z"), first.departure)
        assertEquals(1, first.delayMinutes)
        assertEquals(11, first.rideMinutes)
        assertEquals("4", first.track)
    }

    @Test
    fun parsesNsOffsetFormat() {
        assertEquals(Instant.parse("2026-03-29T00:59:00Z"), parseNsDateTime("2026-03-29T01:59:00+0100"))
        assertEquals(Instant.parse("2026-03-29T01:00:00Z"), parseNsDateTime("2026-03-29T03:00:00+0200"))
        assertNotNull(parseNsDateTime("2026-12-20T14:20:00+0100"))
        assertNull(parseNsDateTime("not a date"))
    }
}

private const val FIXTURE = """
{
 "trips": [
  {
   "uid": "arnu|fromStation=8400731|requestedFromStation=8400731|toStation=8400058|requestedToStation=8400058|plannedFromTime=2026-12-20T14:20:00+01:00|plannedArrivalTime=2026-12-20T14:32:00+01:00|excludeHighSpeedTrains=false|showLiftInfo=false|searchForAccessibleTrip=false|localTrainsOnly=false|disabledTransportModalities=BUS,FERRY,TRAM,METRO|travelAssistance=false|tripSummaryHash=971682036",
   "plannedDurationInMinutes": 12,
   "actualDurationInMinutes": 11,
   "transfers": 0,
   "status": "NORMAL",
   "legs": [
    {
     "cancelled": false,
     "partCancelled": false,
     "direction": "Rhenen",
     "origin": {
      "name": "Zaandam",
      "stationCode": "ZD",
      "plannedDateTime": "2026-12-20T14:20:00+0100",
      "actualDateTime": "2026-12-20T14:21:00+0100",
      "plannedTrack": "4",
      "actualTrack": "4"
     },
     "destination": {
      "name": "Amsterdam Centraal",
      "stationCode": "ASD",
      "plannedDateTime": "2026-12-20T14:32:00+0100",
      "actualDateTime": "2026-12-20T14:32:00+0100",
      "plannedTrack": "4b",
      "actualTrack": "4b"
     },
     "product": {
      "categoryCode": "SPR",
      "shortCategoryName": "SPR",
      "longCategoryName": "Sprinter"
     }
    }
   ]
  },
  {
   "uid": "synthetic-cancelled",
   "plannedDurationInMinutes": 12,
   "actualDurationInMinutes": 12,
   "transfers": 0,
   "status": "CANCELLED",
   "legs": [
    {
     "cancelled": true,
     "partCancelled": false,
     "direction": "Boxtel",
     "origin": {
      "name": "Zaandam",
      "stationCode": "ZD",
      "plannedDateTime": "2026-12-20T14:25:00+0100",
      "actualDateTime": "2026-12-20T14:25:00+0100",
      "plannedTrack": "4",
      "actualTrack": "4"
     },
     "destination": {
      "name": "Amsterdam Centraal",
      "stationCode": "ASD",
      "plannedDateTime": "2026-12-20T14:37:00+0100",
      "actualDateTime": "2026-12-20T14:37:00+0100",
      "plannedTrack": "4",
      "actualTrack": "4"
     },
     "product": {
      "categoryCode": "IC",
      "shortCategoryName": "IC",
      "longCategoryName": "Intercity"
     }
    }
   ]
  },
  {
   "uid": "arnu|fromStation=8400731|requestedFromStation=8400731|toStation=8400058|requestedToStation=8400058|plannedFromTime=2026-12-20T14:25:00+01:00|plannedArrivalTime=2026-12-20T14:37:00+01:00|excludeHighSpeedTrains=false|showLiftInfo=false|searchForAccessibleTrip=false|localTrainsOnly=false|disabledTransportModalities=BUS,FERRY,TRAM,METRO|travelAssistance=false|tripSummaryHash=487884197",
   "plannedDurationInMinutes": 12,
   "actualDurationInMinutes": 12,
   "transfers": 0,
   "status": "NORMAL",
   "legs": [
    {
     "cancelled": false,
     "partCancelled": false,
     "direction": "Boxtel",
     "origin": {
      "name": "Zaandam",
      "stationCode": "ZD",
      "plannedDateTime": "2026-12-20T14:25:00+0100",
      "actualDateTime": "2026-12-20T14:25:00+0100",
      "plannedTrack": "4",
      "actualTrack": "4"
     },
     "destination": {
      "name": "Amsterdam Centraal",
      "stationCode": "ASD",
      "plannedDateTime": "2026-12-20T14:37:00+0100",
      "actualDateTime": "2026-12-20T14:37:00+0100",
      "plannedTrack": "4",
      "actualTrack": "4"
     },
     "product": {
      "categoryCode": "IC",
      "shortCategoryName": "IC",
      "longCategoryName": "Intercity"
     }
    }
   ]
  },
  {
   "uid": "synthetic-transfer",
   "plannedDurationInMinutes": 12,
   "actualDurationInMinutes": 12,
   "transfers": 1,
   "status": "NORMAL",
   "legs": [
    {
     "cancelled": false,
     "partCancelled": false,
     "direction": "Woerden",
     "origin": {
      "name": "Zaandam",
      "stationCode": "ZD",
      "plannedDateTime": "2026-12-20T14:35:00+0100",
      "actualDateTime": "2026-12-20T14:35:00+0100",
      "plannedTrack": "5",
      "actualTrack": "5"
     },
     "destination": {
      "name": "Amsterdam Centraal",
      "stationCode": "ASD",
      "plannedDateTime": "2026-12-20T14:47:00+0100",
      "actualDateTime": "2026-12-20T14:47:00+0100",
      "plannedTrack": "2b",
      "actualTrack": "2b"
     },
     "product": {
      "categoryCode": "SPR",
      "shortCategoryName": "SPR",
      "longCategoryName": "Sprinter"
     }
    },
    {
     "cancelled": false,
     "partCancelled": false,
     "direction": "Woerden",
     "origin": {
      "name": "Zaandam",
      "stationCode": "ZD",
      "plannedDateTime": "2026-12-20T14:35:00+0100",
      "actualDateTime": "2026-12-20T14:35:00+0100",
      "plannedTrack": "5",
      "actualTrack": "5"
     },
     "destination": {
      "name": "Amsterdam Centraal",
      "stationCode": "ASD",
      "plannedDateTime": "2026-12-20T14:47:00+0100",
      "actualDateTime": "2026-12-20T14:47:00+0100",
      "plannedTrack": "2b",
      "actualTrack": "2b"
     },
     "product": {
      "categoryCode": "SPR",
      "shortCategoryName": "SPR",
      "longCategoryName": "Sprinter"
     }
    }
   ]
  },
  {
   "uid": "arnu|fromStation=8400731|requestedFromStation=8400731|toStation=8400058|requestedToStation=8400058|plannedFromTime=2026-12-20T14:35:00+01:00|plannedArrivalTime=2026-12-20T14:47:00+01:00|excludeHighSpeedTrains=false|showLiftInfo=false|searchForAccessibleTrip=false|localTrainsOnly=false|disabledTransportModalities=BUS,FERRY,TRAM,METRO|travelAssistance=false|tripSummaryHash=3928168633",
   "plannedDurationInMinutes": 12,
   "actualDurationInMinutes": 12,
   "transfers": 0,
   "status": "NORMAL",
   "legs": [
    {
     "cancelled": false,
     "partCancelled": false,
     "direction": "Woerden",
     "origin": {
      "name": "Zaandam",
      "stationCode": "ZD",
      "plannedDateTime": "2026-12-20T14:35:00+0100",
      "actualDateTime": "2026-12-20T14:35:00+0100",
      "plannedTrack": "5",
      "actualTrack": "5"
     },
     "destination": {
      "name": "Amsterdam Centraal",
      "stationCode": "ASD",
      "plannedDateTime": "2026-12-20T14:47:00+0100",
      "actualDateTime": "2026-12-20T14:47:00+0100",
      "plannedTrack": "2b",
      "actualTrack": "2b"
     },
     "product": {
      "categoryCode": "SPR",
      "shortCategoryName": "SPR",
      "longCategoryName": "Sprinter"
     }
    }
   ]
  }
 ],
 "scrollRequestForwardContext": "ctx"
}

"""
