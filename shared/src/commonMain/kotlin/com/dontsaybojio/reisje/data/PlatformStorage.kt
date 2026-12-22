package com.dontsaybojio.reisje.data

import androidx.datastore.core.Storage
import androidx.datastore.core.okio.OkioSerializer
import kotlinx.coroutines.flow.Flow

/**
 * Where DataStore keeps [name] in [directory]. Android and iOS: a file, which the iOS widget reads too.
 * Web: an entry in the browser's `localStorage`.
 */
internal expect fun <T> platformStorage(directory: String, name: String, serializer: OkioSerializer<T>): Storage<T>

/** The caches in [directory], kept in the same place as [platformStorage]. */
internal expect fun platformFileStore(directory: String): FileStore

/**
 * Something else may have changed what [platformStorage] holds. Web: the site is open in another tab
 * too. Android and iOS: never, only the app writes there.
 */
internal expect fun platformStorageChanges(directory: String, name: String): Flow<Unit>
