package com.dontsaybojio.reisje.data

import kotlinx.browser.localStorage
import kotlinx.io.IOException

/**
 * The browser's `localStorage`, under names that start with [directory]: other pages on the same
 * address share the same storage. An entry is always replaced whole, so no reader sees half of one.
 *
 * The browser can block it (all cookies refused). Then there's nothing to read and nothing can be
 * written, and the app works from memory.
 */
internal class LocalStorageFileStore(directory: String) : FileStore {
    private val prefix = "$directory/"

    override suspend fun read(name: String): String? = orIfBlocked(null) { localStorage.getItem(prefix + name) }

    /** Throws an [IOException] when the storage is full (about 5 MB) or blocked. */
    override suspend fun write(name: String, text: String) = browserErrorsAsIo { localStorage.setItem(prefix + name, text) }

    override suspend fun delete(name: String) = browserErrorsAsIo { localStorage.removeItem(prefix + name) }

    override suspend fun names(): List<String> = orIfBlocked(emptyList()) {
        (0 until localStorage.length)
            .mapNotNull { localStorage.key(it) }
            .filter { it.startsWith(prefix) }
            .map { it.removePrefix(prefix) }
    }

    private inline fun <T> orIfBlocked(nothing: T, read: () -> T): T =
        try {
            browserErrorsAsIo(read)
        } catch (_: IOException) {
            nothing
        }
}
