package com.dontsaybojio.reisje.presentation

import androidx.lifecycle.SavedStateHandle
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Where "Nearest" comes from: `LocationNearestStation` in the app (CoreLocation, Fused Location).
 * Permission is asked only after "Use my location" on the Nearest station screen.
 */
fun interface NearestStationSource {
    /** The nearest station if location is allowed and one is close enough; null otherwise. Never asks for permission. */
    suspend fun nearest(): StationRef?

    /** Drops a station found earlier, and a lookup still running (Reset app). */
    suspend fun forget() {}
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

/** Everything New favourite and Edit favourite show. */
data class FavouriteFormUiState(
    val form: FavouriteForm,
    val search: StationSearchUi,
    val status: RouteStatus,
    val canSave: Boolean,
    /** New favourite: the reverse route isn't saved yet, so "Also save the way back" shows. */
    val wayBackAvailable: Boolean,
    /** Set once saved (New favourite: the first of the pair): the screen then closes. */
    val savedFavouriteId: String? = null,
)

/**
 * New favourite ([favouriteId] null) or Edit favourite. Station search runs on the device, over [StationRepository]'s cached list.
 *
 * What's been filled in is kept in [savedState], so it's still there when Android ends the app's
 * process in the background and the user comes back.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FavouriteFormViewModel(
    val favouriteId: String?,
    private val favourites: FavouritesRepository,
    private val stations: StationRepository,
    private val directTrains: DirectTrainCheck,
    nearestStation: NearestStationSource,
    private val undoDelete: UndoDelete,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    val isNew: Boolean = favouriteId == null
    private val original: Favourite? = favouriteId?.let { id -> favourites.favourites.value.firstOrNull { it.id == id } }

    private val restored: Draft? = savedState.get<String>(DRAFT_KEY)
        ?.let { runCatching { Json.decodeFromString(Draft.serializer(), it) }.getOrNull() }

    private val form = MutableStateFlow(
        restored?.form ?: original?.let(FavouriteForm::of) ?: FavouriteForm(color = FavouriteForm.defaultColor(favourites.favourites.value)),
    )
    private val searchEnd = MutableStateFlow(if (restored != null) restored.searchEnd else if (original == null) StationEnd.From else null)
    private val query = MutableStateFlow(restored?.query.orEmpty())
    private val checks = MutableStateFlow<Map<RouteKey, DirectTrains>>(emptyMap())
    private var checkJob: Job? = null
    private var checkingRoute: RouteKey? = null

    private val savedId = MutableStateFlow<String?>(null)

    /** The favourite was deleted elsewhere while being edited (or never existed): the screen closes. */
    val missing: Boolean get() = favouriteId != null && original == null

    private val results = combine(query, searchEnd, form.map { it.from to it.to }.distinctUntilChanged(), favourites.favourites) { q, end, _, list -> Triple(q, end, list) }
        .mapLatest { (q, end, list) -> searchResults(q, end, list) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SearchResult())

    val uiState: StateFlow<FavouriteFormUiState> = combine(form, searchEnd, results, checks, favourites.favourites, ::buildUi)
        .combine(savedId) { ui, id -> ui.copy(savedFavouriteId = id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, buildUi(form.value, searchEnd.value, SearchResult(), checks.value, favourites.favourites.value))

    init {
        viewModelScope.launch {
            combine(form, searchEnd, query, ::Draft).collect { savedState[DRAFT_KEY] = Json.encodeToString(Draft.serializer(), it) }
        }
        // NS's answer isn't kept: ask again for the restored route.
        if (restored != null) routeChanged()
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
        if (savedId.value != null) return
        viewModelScope.launch {
            checkJob?.join()
            // Built from the inputs, not read from [uiState]: that may not have caught up with the answer yet.
            val current = buildUi(form.value, searchEnd.value, results.value, checks.value, favourites.favourites.value)
            if (!current.canSave) return@launch
            val f = current.form
            val from = f.from ?: return@launch
            val to = f.to ?: return@launch
            val name = f.name.trim()
            if (original == null) {
                val id = newFavouriteId()
                val added = buildList {
                    add(Favourite(id, from, to, name, f.color))
                    // The way back in the same colour, unnamed: the user names it if they want to.
                    if (f.wayBack && current.wayBackAvailable) add(Favourite(newFavouriteId(), to, from, "", f.color))
                }
                favourites.add(added)
                savedId.value = id
            } else {
                favourites.update(original.copy(from = from, to = to, name = name, color = f.color, onTop = f.onTopRule))
                savedId.value = original.id
            }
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

    @Serializable
    private data class Draft(val form: FavouriteForm, val searchEnd: StationEnd?, val query: String)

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

    private fun buildUi(f: FavouriteForm, end: StationEnd?, r: SearchResult, c: Map<RouteKey, DirectTrains>, list: List<Favourite>): FavouriteFormUiState {
        val issue = f.issue(list, favouriteId)
        val unchanged = original != null && f.route == original.route
        val status = routeStatus(issue, f.route?.let { c[it] }, unchanged)
        return FavouriteFormUiState(
            form = f,
            search = StationSearchUi(end, r.options, r.noMatches, r.failed),
            status = status,
            canSave = canSave(issue, status),
            wayBackAvailable = isNew && f.wayBackAvailable(list),
        )
    }

    private companion object {
        const val MAX_RESULTS = 8
        const val DRAFT_KEY = "draft"
    }
}
