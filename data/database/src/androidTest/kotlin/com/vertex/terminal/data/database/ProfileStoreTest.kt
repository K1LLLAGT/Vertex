package com.vertex.terminal.data.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vertex.terminal.core.api.id.ProfileId
import com.vertex.terminal.core.api.result.Outcome
import com.vertex.terminal.core.api.result.errorOrNull
import com.vertex.terminal.core.api.result.valueOrNull
import com.vertex.terminal.data.database.api.model.EnvironmentVariable
import com.vertex.terminal.data.database.api.model.ProfileDraft
import com.vertex.terminal.data.database.api.store.ProfileError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class ProfileStoreTest {

    @get:Rule
    val database = InMemoryDatabaseRule()

    private val store get() = database.access.profiles

    private fun draft(name: String, vararg environment: Pair<String, String>) = ProfileDraft(
        name = name,
        shellPath = "/data/data/com.vertex.terminal/files/usr/bin/bash",
        workingDirectory = null,
        loginShell = true,
        environment = environment.map { (key, value) -> EnvironmentVariable(key, value) },
    )

    @Test
    fun firstProfileBecomesDefaultAndKeepsEnvironmentOrder() = runTest {
        val created = store.create(draft("  Main  ", "EDITOR" to "vim", "A" to "1")).valueOrNull()!!

        assertEquals("Main", created.name)
        assertTrue(created.isDefault)
        assertEquals(listOf("EDITOR", "A"), created.environment.map { it.name })
        assertEquals(created, store.getDefault())
    }

    @Test
    fun secondProfileIsNotDefault() = runTest {
        store.create(draft("Main"))
        val second = store.create(draft("Work")).valueOrNull()!!
        assertFalse(second.isDefault)
    }

    @Test
    fun duplicateNameIsRefusedCaseInsensitively() = runTest {
        store.create(draft("Main"))
        assertEquals(ProfileError.NameInUse("MAIN"), store.create(draft("MAIN")).errorOrNull())
    }

    @Test
    fun invalidInputIsRefused() = runTest {
        assertEquals(ProfileError.NameBlank, store.create(draft("   ")).errorOrNull())
        assertEquals(ProfileError.NameTooLong, store.create(draft("x".repeat(65))).errorOrNull())
        assertEquals(
            ProfileError.PathNotAbsolute("relative/dir"),
            store.create(draft("A").copy(workingDirectory = "relative/dir")).errorOrNull(),
        )
        assertEquals(ProfileError.InvalidVariableName("1BAD"), store.create(draft("B", "1BAD" to "x")).errorOrNull())
        assertEquals(
            ProfileError.InvalidVariableName("DUP"),
            store.create(draft("C", "DUP" to "1", "DUP" to "2")).errorOrNull(),
        )
        assertEquals(
            ProfileError.InvalidVariableValue("NUL"),
            store.create(draft("D", "NUL" to "a\u0000b")).errorOrNull(),
        )
        assertTrue(store.observeProfiles().first().isEmpty())
    }

    @Test
    fun updateReplacesFieldsAndEnvironmentButKeepsDefaultAndCreationTime() = runTest {
        val created = store.create(draft("Main", "OLD" to "1")).valueOrNull()!!
        database.clock.advanceBy(1_000)

        val updated = store.update(created.id, draft("Renamed", "NEW" to "2")).valueOrNull()!!

        assertEquals("Renamed", updated.name)
        assertEquals(listOf(EnvironmentVariable("NEW", "2")), updated.environment)
        assertTrue(updated.isDefault)
        assertEquals(created.createdAtEpochMillis, updated.createdAtEpochMillis)
        assertEquals(created.updatedAtEpochMillis + 1_000, updated.updatedAtEpochMillis)
    }

    @Test
    fun updateMayKeepItsOwnNameButNotTakeAnother() = runTest {
        val main = store.create(draft("Main")).valueOrNull()!!
        store.create(draft("Work"))

        assertIs<Outcome.Success<*>>(store.update(main.id, draft("main")))
        assertEquals(ProfileError.NameInUse("Work"), store.update(main.id, draft("Work")).errorOrNull())
        assertEquals(ProfileError.NotFound, store.update(ProfileId.random(), draft("X")).errorOrNull())
    }

    @Test
    fun setDefaultMovesTheFlag() = runTest {
        store.create(draft("Main"))
        val work = store.create(draft("Work")).valueOrNull()!!

        store.setDefault(work.id)

        val profiles = store.observeProfiles().first()
        assertEquals(listOf("Work"), profiles.filter { it.isDefault }.map { it.name })
    }

    @Test
    fun deletingDefaultPromotesOldestRemainingProfile() = runTest {
        val main = store.create(draft("Main")).valueOrNull()!!
        database.clock.advanceBy(10)
        val older = store.create(draft("Older")).valueOrNull()!!
        database.clock.advanceBy(10)
        store.create(draft("Newer"))

        store.delete(main.id)

        assertEquals(older.id, store.getDefault()?.id)
    }

    @Test
    fun deletingLastProfileLeavesNoDefault() = runTest {
        val main = store.create(draft("Main", "A" to "1")).valueOrNull()!!
        store.delete(main.id)
        assertNull(store.getDefault())
        assertEquals(ProfileError.NotFound, store.delete(main.id).errorOrNull())
    }
}
