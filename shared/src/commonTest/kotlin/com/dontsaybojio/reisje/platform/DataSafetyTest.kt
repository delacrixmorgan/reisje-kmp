package com.dontsaybojio.reisje.platform

import com.dontsaybojio.reisje.data.InMemoryFavouritesRepository
import com.dontsaybojio.reisje.data.SampleFavourites
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class DataSafetyTest {
    private var asked = 0

    private fun TestScope.keep(favourites: InMemoryFavouritesRepository, installed: Boolean) {
        backgroundScope.launch { keepDataOf(favourites, installed) { asked++ } }
        runCurrent()
    }

    @Test
    fun asksWhenARouteIsAdded() = runTest {
        val favourites = InMemoryFavouritesRepository(emptyList())
        keep(favourites, installed = false)
        assertEquals(0, asked, "Nothing to keep yet")

        favourites.add(SampleFavourites.take(1))
        runCurrent()
        assertEquals(1, asked)

        favourites.delete(SampleFavourites.first().id)
        runCurrent()
        assertEquals(1, asked, "A deleted route is no reason to ask")
    }

    @Test
    fun aTabDoesntAskAgainOnEveryVisit() = runTest {
        keep(InMemoryFavouritesRepository(SampleFavourites), installed = false)
        assertEquals(0, asked)
    }

    @Test
    fun anInstalledSiteAsksAtTheStart() = runTest {
        keep(InMemoryFavouritesRepository(SampleFavourites), installed = true)
        assertEquals(1, asked)
    }
}
