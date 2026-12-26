package com.dontsaybojio.reisje.data

import androidx.datastore.core.Storage
import androidx.datastore.core.StorageConnection
import androidx.datastore.core.WriteScope
import androidx.datastore.core.ReadScope
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.WebLocalStorage
import com.dontsaybojio.reisje.platform.wakeUps
import kotlinx.browser.window
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.merge
import org.w3c.dom.StorageEvent
import org.w3c.dom.events.Event

internal actual fun <T> platformStorage(directory: String, name: String, serializer: OkioSerializer<T>): Storage<T> =
    BrowserStorage(WebLocalStorage(serializer, "$directory/$name"))

internal actual fun platformFileStore(directory: String): FileStore = LocalStorageFileStore(directory)

/**
 * The browser tells every other tab about a change. DataStore listens too, but to the version number it
 * writes just before the data, so it can read the old data as if it were new. This waits for the data itself.
 * Coming back to the tab counts as well: a phone may have put it to sleep and dropped the news.
 */
internal actual fun platformStorageChanges(directory: String, name: String): Flow<Unit> = merge(
    callbackFlow {
        // No key: everything was cleared.
        val listener: (Event) -> Unit = { if (it is StorageEvent && (it.key == null || it.key == "$directory/$name")) trySend(Unit) }
        window.addEventListener("storage", listener)
        awaitClose { window.removeEventListener("storage", listener) }
    },
    wakeUps(),
)

/** [storage], but a full or blocked `localStorage` throws an `IOException`, as a file would. */
private class BrowserStorage<T>(private val storage: Storage<T>) : Storage<T> {
    override fun createConnection(): StorageConnection<T> = browserErrorsAsIo { Connection(storage.createConnection()) }

    private class Connection<T>(private val connection: StorageConnection<T>) : StorageConnection<T> by connection {
        override suspend fun <R> readScope(block: suspend ReadScope<T>.(locked: Boolean) -> R): R =
            browserErrorsAsIo { connection.readScope(block) }

        override suspend fun writeScope(block: suspend WriteScope<T>.() -> Unit) =
            browserErrorsAsIo { connection.writeScope(block) }
    }
}
