package com.vertex.terminal.data.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vertex.terminal.data.database.api.SessionDao
import com.vertex.terminal.data.database.api.VertexDatabase
import com.vertex.terminal.data.database.internal.entity.SessionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Unit tests for [SessionDao] using an in-memory [VertexDatabase].
 *
 * Flow assertions use [kotlinx.coroutines.flow.Flow.first] to collect the first
 * emission, which is sufficient to verify one-shot query correctness without
 * requiring the Turbine library.
 *
 * All tests run on the JVM using Room's in-memory SQLite driver with
 * [androidx.room.Room.inMemoryDatabaseBuilder].
 */
class SessionDaoTest {

    private lateinit var database: VertexDatabase
    private lateinit var sessionDao: SessionDao

    @BeforeEach
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            VertexDatabase::class.java,
        )
            .allowMainThreadQueries()
            .build()

        sessionDao = database.sessionDao()
    }

    @AfterEach
    fun tearDown() {
        database.close()
    }

    // -------------------------------------------------------------------------
    // Insert / GetById
    // -------------------------------------------------------------------------

    @Test
    fun `insert returns generated row id`() = runTest {
        val id = sessionDao.insert(buildSession())
        assertTrue(id > 0)
    }

    @Test
    fun `getById returns inserted session`() = runTest {
        val id = sessionDao.insert(buildSession(title = "bash"))
        val retrieved = sessionDao.getById(id)
        assertNotNull(retrieved)
        assertEquals("bash", retrieved!!.title)
        assertEquals(id, retrieved.id)
    }

    @Test
    fun `getById returns null for unknown id`() = runTest {
        assertNull(sessionDao.getById(99_999L))
    }

    // -------------------------------------------------------------------------
    // Update
    // -------------------------------------------------------------------------

    @Test
    fun `update changes persisted fields`() = runTest {
        val id = sessionDao.insert(buildSession(title = "original"))
        val original = sessionDao.getById(id)!!
        sessionDao.update(original.copy(title = "updated"))

        val updated = sessionDao.getById(id)
        assertEquals("updated", updated!!.title)
    }

    // -------------------------------------------------------------------------
    // Delete
    // -------------------------------------------------------------------------

    @Test
    fun `deleteById removes the session`() = runTest {
        val id = sessionDao.insert(buildSession())
        val deleted = sessionDao.deleteById(id)
        assertEquals(1, deleted)
        assertNull(sessionDao.getById(id))
    }

    @Test
    fun `deleteById returns 0 for unknown id`() = runTest {
        assertEquals(0, sessionDao.deleteById(99_999L))
    }

    @Test
    fun `delete entity removes the session`() = runTest {
        val id = sessionDao.insert(buildSession())
        val entity = sessionDao.getById(id)!!
        sessionDao.delete(entity)
        assertNull(sessionDao.getById(id))
    }

    // -------------------------------------------------------------------------
    // updateLastActive
    // -------------------------------------------------------------------------

    @Test
    fun `updateLastActive changes only the lastActiveAtMs field`() = runTest {
        val id = sessionDao.insert(buildSession(lastActiveAtMs = 1_000L))
        sessionDao.updateLastActive(id, 9_000L)
        val entity = sessionDao.getById(id)!!
        assertEquals(9_000L, entity.lastActiveAtMs)
        assertEquals("test-session", entity.title) // unchanged
    }

    // -------------------------------------------------------------------------
    // markInactive
    // -------------------------------------------------------------------------

    @Test
    fun `markInactive sets isActive false and records exit code`() = runTest {
        val id = sessionDao.insert(buildSession(isActive = true, pid = 1234))
        sessionDao.markInactive(id = id, exitCode = 0, lastActiveAtMs = 5_000L)
        val entity = sessionDao.getById(id)!!
        assertEquals(false, entity.isActive)
        assertEquals(-1, entity.pid)
        assertEquals(0, entity.exitCode)
        assertEquals(5_000L, entity.lastActiveAtMs)
    }

    // -------------------------------------------------------------------------
    // Flow: flowAll
    // -------------------------------------------------------------------------

    @Test
    fun `flowAll emits empty list initially`() = runTest {
        val initial = sessionDao.flowAll().first()
        assertTrue(initial.isEmpty())
    }

    @Test
    fun `flowAll returns all inserted sessions`() = runTest {
        val id = sessionDao.insert(buildSession(title = "zsh"))
        val items = sessionDao.flowAll().first()
        assertEquals(1, items.size)
        assertEquals(id, items.first().id)
        assertEquals("zsh", items.first().title)
    }

    @Test
    fun `flowAll returns empty after all sessions deleted`() = runTest {
        val id = sessionDao.insert(buildSession())
        sessionDao.deleteById(id)
        val items = sessionDao.flowAll().first()
        assertTrue(items.isEmpty())
    }

    @Test
    fun `flowAll orders by lastActiveAtMs descending`() = runTest {
        sessionDao.insert(buildSession(title = "first", lastActiveAtMs = 100L))
        sessionDao.insert(buildSession(title = "second", lastActiveAtMs = 300L))
        sessionDao.insert(buildSession(title = "third", lastActiveAtMs = 200L))

        val items = sessionDao.flowAll().first()
        assertEquals(listOf("second", "third", "first"), items.map { it.title })
    }

    // -------------------------------------------------------------------------
    // Flow: flowActive
    // -------------------------------------------------------------------------

    @Test
    fun `flowActive only includes active sessions`() = runTest {
        sessionDao.insert(buildSession(title = "active1", isActive = true))
        sessionDao.insert(buildSession(title = "inactive", isActive = false))
        sessionDao.insert(buildSession(title = "active2", isActive = true))

        val active = sessionDao.flowActive().first()
        assertEquals(2, active.size)
        assertTrue(active.all { it.isActive })
    }

    // -------------------------------------------------------------------------
    // deleteInactiveOlderThan
    // -------------------------------------------------------------------------

    @Test
    fun `deleteInactiveOlderThan only removes old inactive sessions`() = runTest {
        sessionDao.insert(buildSession(isActive = false, lastActiveAtMs = 100L)) // old, inactive
        sessionDao.insert(buildSession(isActive = false, lastActiveAtMs = 900L)) // new, inactive
        sessionDao.insert(buildSession(isActive = true, lastActiveAtMs = 50L))   // old but active

        val deleted = sessionDao.deleteInactiveOlderThan(500L)
        assertEquals(1, deleted)

        val remaining = sessionDao.flowAll().first()
        assertEquals(2, remaining.size)
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun buildSession(
        profileId: Long = 1L,
        title: String = "test-session",
        createdAtMs: Long = 1_000L,
        lastActiveAtMs: Long = 2_000L,
        isActive: Boolean = true,
        workingDirectory: String = "/data/data/com.vertex.terminal/files/home",
        pid: Int = 42,
        exitCode: Int? = null,
        scrollbackLines: Int = 10_000,
    ): SessionEntity = SessionEntity(
        profileId = profileId,
        title = title,
        createdAtMs = createdAtMs,
        lastActiveAtMs = lastActiveAtMs,
        isActive = isActive,
        workingDirectory = workingDirectory,
        pid = pid,
        exitCode = exitCode,
        scrollbackLines = scrollbackLines,
    )
}
