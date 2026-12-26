package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.FavouriteColorId
import com.dontsaybojio.reisje.domain.OnTopRule
import com.dontsaybojio.reisje.domain.StationRef
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.random.Random

/**
 * The user's favourites in their manual order (the order in Edit mode).
 *
 * [favourites] changes straight away on every call; storing it happens in the background.
 * The app shows nothing until [ready] is true, so the stored list never flashes in after an empty one.
 */
interface FavouritesRepository {
    val favourites: StateFlow<List<Favourite>>

    /** False until the stored favourites have been read. */
    val ready: StateFlow<Boolean>

    /** Appends [added] at the end of the list (New favourite, with its way back). */
    fun add(added: List<Favourite>)

    /** Replaces the favourite with the same id, in place (Edit favourite). */
    fun update(favourite: Favourite)

    /** Puts the favourites in the order of [ids] (Edit mode). Ids it doesn't know are ignored; any left out keep their place at the end. */
    fun reorder(ids: List<String>)

    /** Removes [id] and returns it with its position, for Undo; null if it wasn't there. */
    fun delete(id: String): RemovedFavourite?

    /** Puts a deleted favourite back where it was (Undo). */
    fun restore(removed: RemovedFavourite)

    /** Removes every favourite, for good (Reset app). */
    fun clear()
}

data class RemovedFavourite(val favourite: Favourite, val index: Int)

/** The list operations every [FavouritesRepository] shares; pure, so they're tested once. */
internal object FavouriteListOps {
    fun add(list: List<Favourite>, added: List<Favourite>): List<Favourite> {
        val ids = list.mapTo(mutableSetOf()) { it.id }
        return list + added.filter { ids.add(it.id) }
    }

    fun update(list: List<Favourite>, favourite: Favourite): List<Favourite> =
        list.map { if (it.id == favourite.id) favourite else it }

    fun reorder(list: List<Favourite>, ids: List<String>): List<Favourite> {
        val byId = list.associateBy { it.id }
        val ordered = ids.distinct().mapNotNull { byId[it] }
        val placed = ordered.mapTo(mutableSetOf()) { it.id }
        return ordered + list.filter { it.id !in placed }
    }

    fun delete(list: List<Favourite>, id: String): Pair<List<Favourite>, RemovedFavourite?> {
        val index = list.indexOfFirst { it.id == id }
        if (index < 0) return list to null
        return list.toMutableList().apply { removeAt(index) } to RemovedFavourite(list[index], index)
    }

    fun restore(list: List<Favourite>, removed: RemovedFavourite): List<Favourite> {
        if (list.any { it.id == removed.favourite.id }) return list
        return list.toMutableList().apply { add(removed.index.coerceIn(0, size), removed.favourite) }
    }
}

/** A new favourite id: random, short, and safe in file names and deep links (phase 6). */
fun newFavouriteId(random: Random = Random.Default): String =
    (1..12).map { ID_CHARS[random.nextInt(ID_CHARS.length)] }.joinToString("")

private const val ID_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789"

/** Favourites held in memory only: tests, previews and the gallery. The app uses [DataStoreFavouritesRepository]. */
class InMemoryFavouritesRepository(initial: List<Favourite> = SampleFavourites) : FavouritesRepository {
    private val state = MutableStateFlow(initial)
    override val favourites: StateFlow<List<Favourite>> = state.asStateFlow()
    override val ready: StateFlow<Boolean> = MutableStateFlow(true)

    override fun add(added: List<Favourite>) = state.update { FavouriteListOps.add(it, added) }

    override fun update(favourite: Favourite) = state.update { FavouriteListOps.update(it, favourite) }

    override fun reorder(ids: List<String>) = state.update { FavouriteListOps.reorder(it, ids) }

    override fun delete(id: String): RemovedFavourite? {
        var removed: RemovedFavourite? = null
        state.update { list -> FavouriteListOps.delete(list, id).also { removed = it.second }.first }
        return removed
    }

    override fun restore(removed: RemovedFavourite) = state.update { FavouriteListOps.restore(it, removed) }

    override fun clear() = state.update { emptyList() }
}

/**
 * The favourites in `06-home.png` and `08-evening-home.png`: "Home" goes on top from 16:00 to 20:00.
 * Used by tests and, in debug builds, by "Add sample favourites" on the developer menu.
 */
val SampleFavourites: List<Favourite> = listOf(
    Favourite("work", StationRef("ZD", "Zaandam"), StationRef("ASD", "Amsterdam Centraal", "Amsterdam C."), "To work", FavouriteColorId.Blue),
    Favourite(
        "home", StationRef("ASD", "Amsterdam Centraal", "Amsterdam C."), StationRef("ZD", "Zaandam"), "Home", FavouriteColorId.Orange,
        OnTopRule(DayOfWeek.entries.toSet(), LocalTime(16, 0), LocalTime(20, 0)),
    ),
    Favourite("airport", StationRef("ZD", "Zaandam"), StationRef("SHL", "Schiphol Airport"), "Airport", FavouriteColorId.Green),
)
