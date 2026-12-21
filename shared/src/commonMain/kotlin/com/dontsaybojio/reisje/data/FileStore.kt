package com.dontsaybojio.reisje.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString

/** Small text files by name: the station list and departure caches. */
interface FileStore {
    suspend fun read(name: String): String?

    /** Replaces the file atomically, so a reader (the app or a widget) never sees half a file. */
    suspend fun write(name: String, text: String)

    suspend fun delete(name: String)
}

/**
 * Files in [directory]: app storage on Android, the App Group container on iOS
 * (so the WidgetKit extension can read the same caches in phase 6).
 */
class DirectoryFileStore(
    directory: String,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : FileStore {
    private val dir = Path(directory)

    override suspend fun read(name: String): String? = withContext(io) {
        val path = Path(dir, name)
        if (!SystemFileSystem.exists(path)) return@withContext null
        runCatching { SystemFileSystem.source(path).buffered().use { it.readString() } }.getOrNull()
    }

    override suspend fun write(name: String, text: String) = withContext(io) {
        SystemFileSystem.createDirectories(dir)
        val tmp = Path(dir, "$name.tmp")
        SystemFileSystem.sink(tmp).buffered().use { it.writeString(text) }
        SystemFileSystem.atomicMove(tmp, Path(dir, name))
    }

    override suspend fun delete(name: String) = withContext(io) {
        SystemFileSystem.delete(Path(dir, name), mustExist = false)
    }
}
