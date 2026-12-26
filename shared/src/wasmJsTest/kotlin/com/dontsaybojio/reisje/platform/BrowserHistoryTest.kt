package com.dontsaybojio.reisje.platform

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.Snapshot
import com.dontsaybojio.reisje.Screen
import com.dontsaybojio.reisje.openableScreens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class BrowserHistoryTest {

    /** Behaves like `window.history`: a push drops what was ahead, and a move takes a moment. */
    private class FakeEntries(vararg states: String?) : HistoryEntries {
        val list = states.toMutableList()
        var index = list.lastIndex
        override val state get() = list[index]
        override val moves: Flow<Unit> get() = userMoves
        private val userMoves = MutableSharedFlow<Unit>(extraBufferCapacity = 8)

        override fun push(state: String) {
            while (list.lastIndex > index) list.removeAt(list.lastIndex)
            list += state
            index++
        }

        override fun replace(state: String) {
            list[index] = state
        }

        override suspend fun go(delta: Int) {
            delay(10)
            if (index + delta in list.indices) index += delta
        }

        /** The browser's own buttons. */
        fun user(delta: Int) {
            index += delta
            userMoves.tryEmit(Unit)
        }

        val screens get() = list.map { decodeScreens(it) }
    }

    private val home = listOf(Screen.Home)
    private val route = home + Screen.Route("work")
    private val edit = route + Screen.EditFavourite("work")

    private var firstLaunch = false
    private val favourites = mutableSetOf("work", "home")

    private class App(val entries: FakeEntries, val stack: MutableList<Screen>, private val scope: TestScope) {
        fun wait(milliseconds: Long) = scope.advanceTimeBy(milliseconds)

        /** Something changed the stack, or the user pressed a browser button. */
        fun does(change: App.() -> Unit) {
            change()
            Snapshot.sendApplyNotifications()
            // Longer than any move takes. `advanceUntilIdle` doesn't wait for the background scope.
            scope.advanceTimeBy(1.seconds)
        }
    }

    private fun TestScope.app(entries: FakeEntries = FakeEntries(null), start: List<Screen> = home): App {
        val openable = { screens: List<Screen> -> openableScreens(screens, firstLaunch, favourites) }
        val stack = mutableStateListOf<Screen>().apply { addAll(decodeScreens(entries.state)?.let(openable) ?: start) }
        backgroundScope.launch { BrowserHistory(entries, stack, openable).follow() }
        return App(entries, stack, this).apply { does {} }
    }

    @Test
    fun backAndForwardFollowTheScreens() = runTest {
        val app = app()
        app.does { stack.add(Screen.Route("work")) }
        app.does { stack.add(Screen.EditFavourite("work")) }
        assertEquals(listOf(home, route, edit), app.entries.screens)

        app.does { entries.user(-1) }
        assertEquals(route, app.stack.toList())
        app.does { entries.user(-1) }
        assertEquals(home, app.stack.toList())
        app.does { entries.user(+1) }
        assertEquals(route, app.stack.toList())
        // From the menu on the browser's Back button.
        app.does { entries.user(+1) }
        app.does { entries.user(-2) }
        assertEquals(home, app.stack.toList())
        assertEquals(listOf(home, route, edit), app.entries.screens, "looking around changes nothing")
    }

    @Test
    fun theAppsOwnBackArrowIsAStepBack() = runTest {
        val app = app()
        app.does { stack.add(Screen.Settings) }
        app.does { stack.removeAt(stack.lastIndex) }
        assertEquals(0, app.entries.index)
        app.does { stack.add(Screen.Route("work")) }
        assertEquals(listOf(home, route), app.entries.screens, "Settings isn't in between")
    }

    @Test
    fun reverseTakesTheRoutesPlace() = runTest {
        val app = app()
        app.does { stack.add(Screen.Route("work")) }
        app.does { stack[1] = Screen.Route("home") }
        assertEquals(listOf(home, home + Screen.Route("home")), app.entries.screens)
        assertEquals(1, app.entries.index)
    }

    @Test
    fun firstLaunchCannotBeReturnedTo() = runTest {
        firstLaunch = true
        val app = app(FakeEntries("another site", null), start = listOf(Screen.Welcome))
        app.does { stack.add(Screen.NearestStation) }
        app.does { entries.user(-1) }
        assertEquals(listOf<Screen>(Screen.Welcome), app.stack.toList())
        app.does { entries.user(+1) }
        app.does {
            firstLaunch = false
            stack.add(Screen.Home)
            while (stack.size > 1) stack.removeAt(0)
        }
        assertEquals(1, app.entries.index, "Back leaves the site now")
        assertEquals(home, app.entries.screens[1])

        app.does { entries.user(+1) }
        assertEquals(home, app.stack.toList())
        assertEquals(1, app.entries.index)
    }

    @Test
    fun aDeletedRouteDoesNotOpenAgain() = runTest {
        val app = app()
        app.does { stack.add(Screen.Route("work")) }
        app.does { stack.add(Screen.EditFavourite("work")) }
        app.does {
            favourites -= "work"
            stack.removeAll { it != Screen.Home }
        }
        assertEquals(0, app.entries.index)
        app.does { entries.user(+2) }
        assertEquals(home, app.stack.toList())
        assertEquals(0, app.entries.index)
    }

    @Test
    fun aRouteDeletedInAnotherTabIsSkippedOnTheWayBack() = runTest {
        val app = app()
        app.does { stack.add(Screen.Route("work")) }
        app.does { stack.add(Screen.EditFavourite("work")) }
        favourites -= "work"
        app.does { entries.user(-1) }
        assertEquals(home, app.stack.toList())
        assertEquals(0, app.entries.index)
    }

    @Test
    fun aReloadStaysOnTheSameScreen() = runTest {
        val entries = FakeEntries("another site", encodeScreens(home), encodeScreens(route))
        val app = app(entries)
        assertEquals(route, app.stack.toList())
        assertEquals(2, entries.index)
        app.does { stack.removeAt(stack.lastIndex) }
        assertEquals(1, entries.index)
    }

    @Test
    fun aReloadOfADeletedRouteOpensHome() = runTest {
        favourites.clear()
        val entries = FakeEntries("another site", encodeScreens(home), encodeScreens(route))
        val app = app(entries)
        assertEquals(home, app.stack.toList())
        assertEquals(1, entries.index)
    }

    @Test
    fun anEntryTheAppDidNotMakeKeepsTheScreen() = runTest {
        val app = app()
        app.does { stack.add(Screen.Route("work")) }
        // Someone typed a # behind the address.
        app.does {
            entries.list += null
            entries.user(+1)
        }
        assertEquals(route, app.stack.toList())
        app.does { stack.removeAt(stack.lastIndex) }
        assertEquals(home, app.stack.toList())
        assertEquals(home, app.entries.screens[app.entries.index])
    }

    @Test
    fun twoQuickChangesBothArrive() = runTest {
        val app = app()
        app.does { stack.add(Screen.Route("work")) }
        app.does {
            stack.removeAt(stack.lastIndex)
            Snapshot.sendApplyNotifications()
            wait(5)
            // The browser is still on its way back.
            stack.add(Screen.Settings)
        }
        assertEquals(listOf(home, home + Screen.Settings), app.entries.screens)
        assertEquals(1, app.entries.index)
    }

    @Test
    fun theRealHistoryMovesAndRemembers() = runTest {
        // Real time: the browser takes a moment to move.
        withContext(Dispatchers.Default) {
            WindowHistory.replace("one")
            WindowHistory.push("two")
            WindowHistory.push("three")
            WindowHistory.go(-2)
            assertEquals("one", WindowHistory.state)
            WindowHistory.go(+1)
            assertEquals("two", WindowHistory.state)
        }
    }

    @Test
    fun anUnknownStateIsNotOurs() {
        for (state in listOf(null, "", "[]", "{}", "\"text\"", "[{\"type\":\"gone\"}]")) assertNull(decodeScreens(state), "$state")
    }
}
