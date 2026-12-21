package com.dontsaybojio.reisje.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsRepositoryTest {

    private val dir = Path(SystemTemporaryDirectory, "reisje-settings-${Random.nextLong().toULong()}")
    private val file = Path(dir, DataStoreSettingsRepository.FILE_NAME)

    @AfterTest
    fun cleanUp() {
        listOf(file, Path(dir, "${DataStoreSettingsRepository.FILE_NAME}.tmp")).forEach { SystemFileSystem.delete(it, mustExist = false) }
        SystemFileSystem.delete(dir, mustExist = false)
    }

    private suspend fun <T> withRepository(use: suspend (DataStoreSettingsRepository) -> T): T = withContext(Dispatchers.Default) {
        SystemFileSystem.createDirectories(dir)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val repo = DataStoreSettingsRepository.create(dir.toString(), scope)
        try {
            repo.ready.first { it }
            use(repo)
        } finally {
            scope.coroutineContext.job.cancelAndJoin()
        }
    }

    @Test
    fun aFreshInstallStartsWithTheFirstLaunchToDo() = runTest {
        withRepository { assertFalse(it.settings.value.firstLaunchDone) }
    }

    @Test
    fun firstLaunchDoneSurvivesARestart() = runTest {
        withRepository {
            it.update { s -> s.copy(firstLaunchDone = true) }
            it.awaitWritten()
        }
        assertEquals("""{"version":1,"firstLaunchDone":true}""", SystemFileSystem.source(file).buffered().readString())
        withRepository { assertTrue(it.settings.value.firstLaunchDone) }
    }

    @Test
    fun anUnreadableFileStartsFromTheDefaults() = runTest {
        SystemFileSystem.createDirectories(dir)
        SystemFileSystem.sink(file).buffered().use { it.writeString("not json") }
        withRepository { assertFalse(it.settings.value.firstLaunchDone) }
    }
}
