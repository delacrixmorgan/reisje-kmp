package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.FavouriteColorId
import com.dontsaybojio.reisje.domain.OnTopRule
import com.dontsaybojio.reisje.domain.StationRef
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FavouritesRepositoryTest {

    private val dir = Path(SystemTemporaryDirectory, "reisje-test-${Random.nextLong().toULong()}")
    private val file = Path(dir, DataStoreFavouritesRepository.FILE_NAME)

    @AfterTest
    fun cleanUp() {
        listOf(file, Path(dir, "${DataStoreFavouritesRepository.FILE_NAME}.tmp")).forEach { SystemFileSystem.delete(it, mustExist = false) }
        SystemFileSystem.delete(dir, mustExist = false)
    }

    /** A repository on [dir], as the app makes one; [use] runs once it's ready, then its scope ends. */
    private suspend fun <T> withRepository(use: suspend (DataStoreFavouritesRepository) -> T): T = withContext(Dispatchers.Default) {
        SystemFileSystem.createDirectories(dir)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val repo = DataStoreFavouritesRepository.create(dir.toString(), scope)
        try {
            repo.ready.first { it }
            use(repo)
        } finally {
            // DataStore allows one active instance per file: end this one before the next "launch".
            scope.coroutineContext.job.cancelAndJoin()
        }
    }

    private val work = Favourite("work", StationRef("ZD", "Zaandam"), StationRef("ASD", "Amsterdam Centraal", "Amsterdam C."), "To work", FavouriteColorId.Blue)
    private val home = Favourite(
        "home", StationRef("ASD", "Amsterdam Centraal", "Amsterdam C."), StationRef("ZD", "Zaandam"), "", FavouriteColorId.Orange,
        OnTopRule(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), LocalTime(16, 0), LocalTime(20, 30)),
    )
    private val airport = Favourite("airport", StationRef("ZD", "Zaandam"), StationRef("SHL", "Schiphol Airport"), "Airport", FavouriteColorId.Green)

    @Test
    fun aFreshInstallHasNoFavourites() = runTest {
        assertEquals(emptyList(), withRepository { it.favourites.value })
    }

    @Test
    fun favouritesSurviveARestartInTheirOrder() = runTest {
        withRepository { repo ->
            repo.add(listOf(work, home))
            repo.add(listOf(airport))
            repo.reorder(listOf("airport", "work", "home"))
            repo.update(work.copy(name = "Office", color = FavouriteColorId.Ink))
            repo.awaitWritten()
        }
        val restored = withRepository { it.favourites.value }
        assertEquals(listOf(airport, work.copy(name = "Office", color = FavouriteColorId.Ink), home), restored)
    }

    @Test
    fun aDeleteAndItsUndoAreStoredToo() = runTest {
        withRepository { repo ->
            repo.add(listOf(work, home, airport))
            val removed = repo.delete("home")!!
            repo.awaitWritten()
            assertEquals(1, removed.index)
        }
        assertEquals(listOf("work", "airport"), withRepository { it.favourites.value.map(Favourite::id) })
        withRepository { repo ->
            repo.restore(RemovedFavourite(home, 1))
            repo.awaitWritten()
        }
        assertEquals(listOf("work", "home", "airport"), withRepository { it.favourites.value.map(Favourite::id) })
    }

    @Test
    fun theFileIsPlainJsonTheWidgetsCanRead() = runTest {
        withRepository { repo ->
            repo.add(listOf(home))
            repo.awaitWritten()
        }
        val text = SystemFileSystem.source(file).buffered().use { it.readString() }
        assertTrue("\"version\":1" in text, text)
        assertTrue("\"color\":\"orange\"" in text, text)
        assertTrue("\"days\":[\"MONDAY\",\"FRIDAY\"]" in text, text)
        assertTrue("\"start\":\"16:00\",\"end\":\"20:30\"" in text, text)
        assertTrue("\"shortName\":\"Amsterdam C.\"" in text, text)
    }

    @Test
    fun anUnreadableFileStartsAnEmptyListInsteadOfCrashing() = runTest {
        SystemFileSystem.createDirectories(dir)
        SystemFileSystem.sink(file).buffered().use { it.writeString("{not json") }
        assertEquals(emptyList(), withRepository { it.favourites.value })
    }

    @Test
    fun anEntryFromANewerAppIsSkippedNotFatal() = runTest {
        SystemFileSystem.createDirectories(dir)
        val json = """{"version":1,"favourites":[
            {"id":"a","from":{"code":"ZD","name":"Zaandam"},"to":{"code":"ASD","name":"Amsterdam Centraal"},"color":"purple"},
            {"id":"b","from":{"code":"ZD","name":"Zaandam"},"to":{"code":"SHL","name":"Schiphol Airport"},"color":"green","pinned":true}
        ]}"""
        SystemFileSystem.sink(file).buffered().use { it.writeString(json) }
        assertEquals(listOf("b"), withRepository { it.favourites.value.map(Favourite::id) })
    }

    @Test
    fun listOperations() {
        val list = listOf(work, home, airport)
        // Adding an id that's already there doesn't duplicate it.
        assertEquals(list, FavouriteListOps.add(list, listOf(work.copy(name = "Twin"))))
        // Unknown ids are ignored; ones left out keep their place at the end.
        assertEquals(listOf(airport, work, home), FavouriteListOps.reorder(list, listOf("airport", "nope", "work")))
        val (afterDelete, removed) = FavouriteListOps.delete(list, "airport")
        assertEquals(RemovedFavourite(airport, 2), removed)
        // Undo after the list got shorter still puts it back, at the end.
        assertEquals(listOf(airport), FavouriteListOps.restore(emptyList(), removed!!))
        assertEquals(list, FavouriteListOps.restore(afterDelete, removed))
        assertEquals(list, FavouriteListOps.restore(list, removed))
    }

    @Test
    fun newIdsAreShortAndDistinct() {
        val ids = List(200) { newFavouriteId() }
        assertEquals(200, ids.toSet().size)
        assertTrue(ids.all { it.length == 12 && it.all { c -> c.isLetterOrDigit() && !c.isUpperCase() } })
    }
}
