package com.dontsaybojio.reisje.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.navigation3.runtime.NavBackStack
import com.dontsaybojio.reisje.BackStackSerializer
import com.dontsaybojio.reisje.Screen
import kotlinx.browser.window
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import org.w3c.dom.events.Event
import kotlin.time.Duration.Companion.seconds

internal actual fun screensToRestore(): List<Screen>? = decodeScreens(WindowHistory.state)

@Composable
internal actual fun FollowBrowserHistory(backStack: MutableList<Screen>, openable: (List<Screen>) -> List<Screen>) {
    val currentOpenable by rememberUpdatedState(openable)
    LaunchedEffect(backStack) { BrowserHistory(WindowHistory, backStack) { currentOpenable(it) }.follow() }
}

/** What [BrowserHistory] needs of `window.history`. */
internal interface HistoryEntries {
    /** What the current entry holds. Null when the app didn't write it. */
    val state: String?

    /** Adds an entry after the current one, in place of any that were there. */
    fun push(state: String)
    fun replace(state: String)

    /** Moves by [delta] entries and returns once the browser is there. */
    suspend fun go(delta: Int)

    /** The user went to another entry, with Back, Forward or the history menu. Leaves out the moves [go] makes. */
    val moves: Flow<Unit>
}

/**
 * Keeps the browser's history in step with the app's back stack [stack].
 *
 * There is one entry per screen, and each holds the whole stack up to that screen. So any entry can be
 * opened by itself: by Back and Forward, several steps at once, or after a reload. The address stays the same.
 *
 * The navigation library has a `BrowserInput` for this, but it's internal, and it has no way forward again.
 */
internal class BrowserHistory(
    private val entries: HistoryEntries,
    private val stack: MutableList<Screen>,
    /** The part of an entry's screens that can still be shown: a deleted route can't. Never empty. */
    private val openable: (List<Screen>) -> List<Screen>,
) {
    /** One change at a time: moving to another entry takes the browser a moment. */
    private val lock = Mutex()

    /** The screens in the current entry. */
    private var current: List<Screen> = emptyList()

    suspend fun follow() = coroutineScope {
        lock.withLock { readEntry() }
        launch {
            entries.moves.collect {
                lock.withLock {
                    readEntry()
                    stack.changeTo(openable(current))
                    writeEntries()
                }
            }
        }
        snapshotFlow { stack.toList() }.collect { lock.withLock { writeEntries() } }
    }

    /** An entry that isn't the app's (a new visit, or someone added a `#` to the address) becomes the screen that's open. */
    private fun readEntry() {
        current = decodeScreens(entries.state) ?: stack.toList().also { entries.replace(encodeScreens(it)) }
    }

    /**
     * Makes the entries match the stack. Closed screens are steps back, not new entries, so the
     * browser's Back never returns to a screen that was closed in the app.
     */
    private suspend fun writeEntries() {
        // Again if the stack changed while the browser was moving.
        while (stack.toList() != current) {
            val target = stack.toList()
            val same = target.commonStart(current)
            // The last entry that stays: the last screen both have, or the one that takes another's place.
            val base = if (same == target.size || same == current.size) same - 1 else same
            val steps = base - current.lastIndex
            if (steps != 0) entries.go(steps)
            val baseState = encodeScreens(target.take(base + 1))
            if (entries.state != baseState) entries.replace(baseState)
            for (size in base + 2..target.size) entries.push(encodeScreens(target.take(size)))
            current = target
        }
    }
}

private fun List<Screen>.commonStart(other: List<Screen>): Int = zip(other).takeWhile { (a, b) -> a == b }.size

/** Leaves the screens both have alone, so they keep their state. */
private fun MutableList<Screen>.changeTo(target: List<Screen>) {
    val same = target.commonStart(this)
    while (size > same) removeAt(lastIndex)
    addAll(target.drop(same))
}

internal fun encodeScreens(screens: List<Screen>): String = Json.encodeToString(BackStackSerializer, NavBackStack(*screens.toTypedArray()))

/** Null for anything else, such as an entry from a version with other screens. */
internal fun decodeScreens(state: String?): List<Screen>? =
    state?.let { runCatching { Json.decodeFromString(BackStackSerializer, it).toList() }.getOrNull() }?.takeIf { it.isNotEmpty() }

internal object WindowHistory : HistoryEntries {
    /** While [go] waits for the browser: that move isn't the user's. */
    private var going = false

    override val state: String? get() = (window.history.state as? JsString)?.toString()

    // No address: it stays as it is.
    override fun push(state: String) = window.history.pushState(state.toJsString(), "", null)

    override fun replace(state: String) = window.history.replaceState(state.toJsString(), "", null)

    override suspend fun go(delta: Int) {
        val arrived = CompletableDeferred<Unit>()
        val listener: (Event) -> Unit = { arrived.complete(Unit) }
        going = true
        window.addEventListener("popstate", listener)
        try {
            window.history.go(delta)
            // The browser says nothing when there's no such entry.
            withTimeoutOrNull(MAX_WAIT) { arrived.await() }
        } finally {
            window.removeEventListener("popstate", listener)
            going = false
        }
    }

    override val moves: Flow<Unit> = callbackFlow {
        val listener: (Event) -> Unit = { if (!going) trySend(Unit) }
        window.addEventListener("popstate", listener)
        awaitClose { window.removeEventListener("popstate", listener) }
        // Only the last move counts: it's the entry the browser is on.
    }.buffer(Channel.CONFLATED)

    private val MAX_WAIT = 1.seconds
}
