package com.dontsaybojio.reisje.data

import androidx.datastore.core.Storage
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.OkioStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import okio.FileSystem
import okio.Path.Companion.toPath

internal actual fun <T> platformStorage(directory: String, name: String, serializer: OkioSerializer<T>): Storage<T> =
    OkioStorage(FileSystem.SYSTEM, serializer) { "${directory.trimEnd('/')}/$name".toPath() }

internal actual fun platformFileStore(directory: String): FileStore = DirectoryFileStore(directory)

internal actual fun platformStorageChanges(directory: String, name: String): Flow<Unit> = emptyFlow()
