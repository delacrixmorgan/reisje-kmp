package com.dontsaybojio.reisje.domain

import kotlinx.serialization.Serializable
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A station from NS's list. Serializable because the list is cached as a file for a week. */
@Serializable
data class Station(
    val code: String,
    /** "Amsterdam Centraal" */
    val name: String,
    /** "Amsterdam C." */
    val mediumName: String?,
    /** NS country code: "NL", "D", "B", … */
    val country: String,
    val lat: Double?,
    val lng: Double?,
    val synonyms: List<String>,
    /** 0 for the biggest stations (MEGA_STATION) up to 8 for unknown types; ranks search results. */
    val importance: Int,
) {
    val isDutch: Boolean get() = country == "NL"
    val ref: StationRef get() = StationRef(code, name, mediumName?.takeIf { it != name })
}

/**
 * Local station search (no request per keystroke). Results come in tiers:
 *
 * 1. the code, the name or a synonym equals the query ("asd", "Amsterdam", "Den Bosch");
 * 2. the name starts with the query;
 * 3. every word of the query starts a word of a name or synonym ("ams c" → Amsterdam Centraal);
 * 4. a name or synonym contains the query.
 *
 * Within a tier: Dutch stations first, then bigger stations, then alphabetical.
 * Accents, case and punctuation are ignored ("liege" finds Liège, "s hertogenbosch" finds 's-Hertogenbosch).
 */
object StationSearch {

    fun search(stations: List<Station>, query: String, limit: Int = 20): List<Station> {
        val q = normalize(query)
        if (q.isEmpty()) return emptyList()
        val qWords = q.split(' ')
        return stations
            .mapNotNull { s -> tier(s, q, qWords)?.let { it to s } }
            .sortedWith(
                compareBy<Pair<Int, Station>> { it.first }
                    .thenBy { if (it.second.isDutch) 0 else 1 }
                    .thenBy { it.second.importance }
                    .thenBy { normalize(it.second.name) },
            )
            .take(limit)
            .map { it.second }
    }

    private fun tier(s: Station, q: String, qWords: List<String>): Int? {
        val name = normalize(s.name)
        val names = buildList {
            add(name)
            s.mediumName?.let { add(normalize(it)) }
            s.synonyms.forEach { add(normalize(it)) }
        }
        return when {
            s.code.equals(q.replace(" ", ""), ignoreCase = true) || names.any { it == q } -> 0
            name.startsWith(q) -> 1
            names.any { n -> val words = n.split(' '); qWords.all { qw -> words.any { it.startsWith(qw) } } } -> 2
            names.any { it.contains(q) } -> 3
            else -> null
        }
    }

    /** Lower case, accents removed, anything that isn't a letter or digit becomes a single space. */
    fun normalize(text: String): String {
        val sb = StringBuilder(text.length)
        for (c in text.lowercase()) {
            val folded = FOLD[c]
            when {
                folded != null -> sb.append(folded)
                c.isLetterOrDigit() -> sb.append(c)
                else -> sb.append(' ')
            }
        }
        return sb.toString().split(' ').filter { it.isNotEmpty() }.joinToString(" ")
    }

    private val FOLD: Map<Char, String> = buildMap {
        fun map(chars: String, to: String) = chars.forEach { put(it, to) }
        map("àáâãäåā", "a"); map("æ", "ae"); map("çčć", "c"); map("èéêëēė", "e"); map("ìíîïī", "i")
        map("ñń", "n"); map("òóôõöøō", "o"); map("œ", "oe"); map("ùúûüū", "u"); map("ýÿ", "y")
        map("ß", "ss"); map("šś", "s"); map("žźż", "z"); map("ł", "l"); map("ř", "r"); map("ě", "e")
    }
}

/** A station and how far away it is. */
data class NearbyStation(val station: Station, val distanceMeters: Double)

/**
 * The nearest **Dutch** station to a location (New favourite's "Nearest" prefill).
 * Null when none is within [maxDistanceMeters]: abroad, a far-off suggestion is worse than none.
 */
object NearestStation {
    const val DEFAULT_MAX_DISTANCE_METERS = 25_000.0

    fun find(
        stations: List<Station>,
        lat: Double,
        lng: Double,
        maxDistanceMeters: Double = DEFAULT_MAX_DISTANCE_METERS,
    ): NearbyStation? = stations
        .asSequence()
        .filter { it.isDutch && it.lat != null && it.lng != null }
        .map { NearbyStation(it, distanceMeters(lat, lng, it.lat!!, it.lng!!)) }
        .filter { it.distanceMeters <= maxDistanceMeters }
        .minByOrNull { it.distanceMeters }

    /** Above this accuracy radius a reading counts as approximate (Android "approximate", iOS without precise location). */
    const val APPROXIMATE_ACCURACY_METERS = 200.0

    /**
     * The station to suggest for a reading that is only accurate to [accuracyMeters]. A precise reading
     * takes the nearest station. An approximate one (accuracy worse than [APPROXIMATE_ACCURACY_METERS])
     * takes it only if no other station could be nearer from anywhere in the accuracy circle: the
     * runner-up must be more than twice the accuracy further away. Otherwise null, because a confident
     * wrong suggestion is worse than none.
     */
    fun suggest(
        stations: List<Station>,
        lat: Double,
        lng: Double,
        accuracyMeters: Double?,
        maxDistanceMeters: Double = DEFAULT_MAX_DISTANCE_METERS,
    ): NearbyStation? {
        val ranked = stations
            .asSequence()
            .filter { it.isDutch && it.lat != null && it.lng != null }
            .map { NearbyStation(it, distanceMeters(lat, lng, it.lat!!, it.lng!!)) }
            .sortedBy { it.distanceMeters }
            .take(2)
            .toList()
        val nearest = ranked.firstOrNull()?.takeIf { it.distanceMeters <= maxDistanceMeters } ?: return null
        val accuracy = accuracyMeters?.takeIf { it > APPROXIMATE_ACCURACY_METERS } ?: return nearest
        val runnerUp = ranked.getOrNull(1) ?: return nearest
        return nearest.takeIf { runnerUp.distanceMeters - nearest.distanceMeters > 2 * accuracy }
    }

    /** Great-circle (haversine) distance. */
    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = (lat2 - lat1).toRadians()
        val dLng = (lng2 - lng1).toRadians()
        val a = sin(dLat / 2).let { it * it } +
            cos(lat1.toRadians()) * cos(lat2.toRadians()) * sin(dLng / 2).let { it * it }
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(a))
    }

    private const val EARTH_RADIUS_METERS = 6_371_000.0
    private fun Double.toRadians() = this * kotlin.math.PI / 180.0
}
