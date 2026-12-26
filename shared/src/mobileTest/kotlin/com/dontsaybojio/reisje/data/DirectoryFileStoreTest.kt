package com.dontsaybojio.reisje.data

import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DirectoryFileStoreTest {

    @Test
    fun listsWhatItWroteAndNothingAfterADelete() = runTest {
        val dir = Path(SystemTemporaryDirectory, "reisje-test-${Random.nextLong()}")
        val store = DirectoryFileStore(dir.toString())
        assertEquals(emptyList(), store.names(), "the folder doesn't exist yet")
        store.write("a.json", "1")
        store.write("a.json", "2")
        store.write("b.json", "3")
        assertEquals(listOf("a.json", "b.json"), store.names().sorted())
        store.delete("a.json")
        assertEquals(listOf("b.json"), store.names())
        assertNull(store.read("a.json"))
        store.delete("b.json")
        SystemFileSystem.delete(dir)
    }
}
