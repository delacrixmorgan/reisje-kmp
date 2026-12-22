package com.dontsaybojio.reisje.data

/** Small text files by name: the station list and departure caches. */
interface FileStore {
    suspend fun read(name: String): String?

    /** Replaces the file atomically, so a reader (the app or a widget) never sees half a file. */
    suspend fun write(name: String, text: String)

    suspend fun delete(name: String)

    /** The names of all files here. */
    suspend fun names(): List<String>
}
