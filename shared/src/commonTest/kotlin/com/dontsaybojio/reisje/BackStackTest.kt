package com.dontsaybojio.reisje

import androidx.navigation3.runtime.NavBackStack
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

/** The back stack is saved when Android recreates the activity: every screen has to come back as it was. */
class BackStackTest {

    private fun saveAndRestore(vararg screens: Screen): List<Screen> {
        val saved = Json.encodeToString(BackStackSerializer, NavBackStack(*screens))
        return Json.decodeFromString(BackStackSerializer, saved).toList()
    }

    @Test
    fun aRouteOpenedFromHomeComesBackWithItsArguments() {
        val stack = arrayOf(Screen.Home, Screen.Route("work", reversed = true), Screen.EditFavourite("work"))
        assertEquals(stack.toList(), saveAndRestore(*stack))
    }

    @Test
    fun everyScreenCanBeSaved() {
        val all = arrayOf(
            Screen.Welcome, Screen.NearestStation, Screen.Home, Screen.Route("a"), Screen.NewFavourite,
            Screen.AddWidget("a", justSaved = true), Screen.EditFavourites, Screen.EditFavourite("a"),
            Screen.Settings, Screen.Glossary, Screen.Methodology, Screen.StyleGuide,
            Screen.Debug, Screen.Trips, Screen.Data, Screen.NavDepth(3), Screen.Gallery, Screen.GalleryHome, Screen.GalleryRoute,
        )
        assertEquals(all.toList(), saveAndRestore(*all))
    }

    // Stacks from the browser's history (web)

    private fun openable(vararg screens: Screen, firstLaunch: Boolean = false) = openableScreens(screens.toList(), firstLaunch, setOf("work"))

    @Test
    fun aStackThatIsStillGoodOpensWhole() {
        val stack = arrayOf(Screen.Home, Screen.Route("work"), Screen.EditFavourite("work"))
        assertEquals(stack.toList(), openable(*stack))
        assertEquals(listOf(Screen.Welcome, Screen.NearestStation), openable(Screen.Welcome, Screen.NearestStation, firstLaunch = true))
    }

    @Test
    fun aDeletedRouteTakesWhatIsOnTopWithIt() {
        assertEquals(listOf<Screen>(Screen.Home), openable(Screen.Home, Screen.Route("gone"), Screen.EditFavourite("gone")))
        assertEquals(listOf(Screen.Home, Screen.EditFavourites), openable(Screen.Home, Screen.EditFavourites, Screen.EditFavourite("gone")))
    }

    @Test
    fun firstLaunchAndTheRestDoNotMix() {
        assertEquals(listOf<Screen>(Screen.Home), openable(Screen.Welcome, Screen.NearestStation))
        assertEquals(listOf<Screen>(Screen.Welcome), openable(Screen.Home, Screen.Settings, firstLaunch = true))
        assertEquals(listOf<Screen>(Screen.Home), openable())
    }
}
