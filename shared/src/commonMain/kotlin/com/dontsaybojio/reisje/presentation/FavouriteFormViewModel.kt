package com.dontsaybojio.reisje.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dontsaybojio.reisje.data.DirectTrainCheck
import com.dontsaybojio.reisje.data.DirectTrains
import com.dontsaybojio.reisje.data.FavouritesRepository
import com.dontsaybojio.reisje.data.StationRepository
import com.dontsaybojio.reisje.data.newFavouriteId
import com.dontsaybojio.reisje.data.runCatchingNonCancellation
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.FavouriteColorId
import com.dontsaybojio.reisje.domain.RouteKey
import com.dontsaybojio.reisje.domain.StationEnd
import com.dontsaybojio.reisje.domain.StationRef
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/**
 * Where "Nearest" comes from: `LocationNearestStation` in the app (CoreLocation, Fused Location).
 * Permission is asked only after "Use my location" on the Nearest station screen.
 */
fun interface NearestStationSource {
    /** The nearest station if location is allowed and one is close enough; null otherwise. Never asks for permission. */
    suspend fun nearest(): StationRef?
}

object NoNearestStation : NearestStationSource {
    override suspend fun nearest(): StationRef? = null
}

/** A station search result; [selected] is the station already chosen for that end (yellow check). */
data class StationOption(val station: StationRef, val selected: Boolean)

data class StationSearchUi(
    /** Which row is a search field; null when neither is. */
    val end: StationEnd? = null,
    val results: List<StationOption> = emptyList(),
    /** The query matched nothing. */
    val noMatches: Boolean = false,
    /** The station list couldn't be loaded (first launch, offline). */
    val failed: Boolean = false,
)

data class FavouriteFormUi(
    val form: FavouriteForm,
    val search: StationSearchUi,
    val status: RouteStatus,
    val canSave: Boolean,
    /** New favourite: the reverse route isn't saved yet, so "Also save the way back" shows. */
    val wayBackAvailable: Boolean,
)

/**
 * New favourite ([favouriteId] null) or Edit favourite. [done] turns true once saved; the screen
 * then closes. Station search runs on the device, over [StationRepository]'s cached list.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FavouriteFormViewModel(
    val favouriteId: String?,
    private val favourites: FavouritesRepository,
    private val stations: StationRepository,
    private val directTrains: DirectTrainCheck,
    nearestStation: NearestStationSource,
    private val undoDelete: UndoDelete,
) : ViewModel() {

    val isNew: Boolean = favouriteId == null
    private val original: Favourite? = favouriteId?.let { id -> favourites.favourites.value.firstOrNull { it.id == id } }

    private val form = MutableStateFlow(
        original?.let(FavouriteForm::of) ?: FavouriteForm(color = FavouriteForm.defaultColor(favourites.favourites.value)),
    )
    private val searchEnd = MutableStateFlow(if (original == null) StationEnd.From else null)
    private val query = MutableStateFlow("")
    private val checks = MutableStateFlow<Map<RouteKey, DirectTrains>>(emptyMap())
    private var checkJob: Job? = null
    private var checkingRoute: RouteKey? = null

    private val saved = MutableStateFlow(false)
    val done: StateFlow<Boolean> = saved.asStateFlow()

    /** The favourite that was saved (New favourite: the first of the pair), once [done]. */
    var savedFavouriteId: String? = null
        private set

    /** The favourite was deleted elsewhere while being edited (or never existed): the screen closes. */
    val missing: Boolean get() = favouriteId != null && original == null

    private val results = combine(query, searchEnd, form.map { it.from to it.to }.distinctUntilChanged(), favourites.favourites) { q, end, _, list -> Triple(q, end, list) }
        .mapLatest { (q, end, list) -> searchResults(q, end, list) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SearchResult())

    val ui: StateFlow<FavouriteFormUi> = combine(form, searchEnd, results, checks, favourites.favourites, ::buildUi)
        .stateIn(viewModelScope, SharingStarted.Eagerly, buildUi(form.value, searchEnd.value, SearchResult(), checks.value, favourites.favourites.value))

    init {
        if (original == null) {
            viewModelScope.launch {
                val nearest = runCatchingNonCancellation { nearestStation.nearest() }.getOrNull() ?: return@launch
                // Only into an empty From the user isn't typing in.
                if (form.value.from != null || (searchEnd.value == StationEnd.From && query.value.isNotEmpty())) return@launch
                form.update { it.copy(from = nearest, fromIsNearest = true) }
                if (searchEnd.value == StationEnd.From) searchEnd.value = if (form.value.to == null) StationEnd.To else null
            }
        }
    }

    fun startSearch(end: StationEnd) {
        query.value = ""
        searchEnd.value = end
    }

    fun stopSearch() {
        searchEnd.value = null
        query.value = ""
    }

    fun setQuery(text: String) {
        query.value = text
    }

    /** A result was tapped. Moves on to the other station if it's still empty. */
    fun choose(station: StationRef) {
        val end = searchEnd.value ?: return
        form.update { it.withStation(end, station) }
        query.value = ""
        val other = if (end == StationEnd.From) StationEnd.To else StationEnd.From
        searchEnd.value = if (form.value.station(other) == null) other else null
        routeChanged()
    }

    /**
     * The keyboard's search key: takes the best match for [text], the field's text as it is now.
     * Searched here rather than read from the results shown, which can lag a fast typist by a keystroke.
     */
    fun chooseFirst(text: String) {
        val end = searchEnd.value ?: return
        if (text.isBlank()) return stopSearch()
        viewModelScope.launch {
            val first = searchResults(text, end, favourites.favourites.value).options.firstOrNull() ?: return@launch
            if (searchEnd.value == end) choose(first.station)
        }
    }

    fun swap() {
        form.update { it.swapped() }
        routeChanged()
    }

    fun setColor(color: FavouriteColorId) = form.update { it.copy(color = color) }

    fun setName(name: String) = form.update { it.copy(name = name) }

    fun setWayBack(on: Boolean) = form.update { it.copy(wayBack = on) }

    fun setOnTopEnabled(on: Boolean) = form.update { it.copy(onTopEnabled = on) }

    fun toggleDay(day: DayOfWeek) = form.update { f -> f.copy(onTopDays = if (day in f.onTopDays) f.onTopDays - day else f.onTopDays + day) }

    fun setOnTopStart(time: LocalTime) = form.update { it.copy(onTopStart = time) }

    fun setOnTopEnd(time: LocalTime) = form.update { it.copy(onTopEnd = time) }

    /** Saves once NS has answered for this route (waiting for an answer that's on its way). */
    fun save() {
        if (saved.value) return
        viewModelScope.launch {
            checkJob?.join()
            // Built from the inputs, not read from [ui]: that may not have caught up with the answer yet.
            val current = buildUi(form.value, searchEnd.value, results.value, checks.value, favourites.favourites.value)
            if (!current.canSave) return@launch
            val f = current.form
            val from = f.from ?: return@launch
            val to = f.to ?: return@launch
            val name = f.name.trim()
            if (original == null) {
                val added = buildList {
                    add(Favourite(newFavouriteId(), from, to, name, f.color).also { savedFavouriteId = it.id })
                    // The way back in the same colour, unnamed: the user names it if they want to.
                    if (f.wayBack && current.wayBackAvailable) add(Favourite(newFavouriteId(), to, from, "", f.color))
                }
                favourites.add(added)
            } else {
                favourites.update(original.copy(from = from, to = to, name = name, color = f.color, onTop = f.onTopRule))
                savedFavouriteId = original.id
            }
            saved.value = true
        }
    }

    /** Edit favourite's "Delete favourite", after the dialog: deleted, with Undo on the screen it returns to. */
    fun delete() {
        favouriteId?.let(undoDelete::delete)
    }

    private fun routeChanged() {
        val f = form.value
        val route = f.route ?: return
        if (f.issue(favourites.favourites.value, favouriteId) != null) return
        if (original != null && route == original.route) return
        if (route in checks.value || route == checkingRoute) return
        checkJob?.cancel()
        checkingRoute = route
        checkJob = viewModelScope.launch {
            val answer = runCatchingNonCancellation { directTrains.check(route) }.getOrDefault(DirectTrains.Unknown)
            checks.update { it + (route to answer) }
            if (checkingRoute == route) checkingRoute = null
        }
    }

    private data class SearchResult(val options: List<StationOption> = emptyList(), val noMatches: Boolean = false, val failed: Boolean = false)

    private suspend fun searchResults(q: String, end: StationEnd?, list: List<Favourite>): SearchResult {
        if (end == null) return SearchResult()
        val chosen = form.value.station(end)?.code
        if (q.isBlank()) {
            // Before typing: the stations already in your favourites, the likeliest picks.
            val known = list.flatMap { listOf(it.from, it.to) }.distinctBy { it.code }.take(MAX_RESULTS)
            return SearchResult(known.map { StationOption(it, it.code == chosen) })
        }
        return runCatchingNonCancellation { stations.search(q, MAX_RESULTS) }.fold(
            onSuccess = { found -> SearchResult(found.map { StationOption(it.ref, it.code == chosen) }, noMatches = found.isEmpty()) },
            onFailure = { SearchResult(failed = true) },
        )
    }

    private fun buildUi(f: FavouriteForm, end: StationEnd?, r: SearchResult, c: Map<RouteKey, DirectTrains>, list: List<Favourite>): FavouriteFormUi {
        val issue = f.issue(list, favouriteId)
        val unchanged = original != null && f.route == original.route
        val status = routeStatus(issue, f.route?.let { c[it] }, unchanged)
        return FavouriteFormUi(
            form = f,
            search = StationSearchUi(end, r.options, r.noMatches, r.failed),
            status = status,
            canSave = canSave(issue, status),
            wayBackAvailable = isNew && f.wayBackAvailable(list),
        )
    }

    private companion object {
        const val MAX_RESULTS = 8
    }
}
