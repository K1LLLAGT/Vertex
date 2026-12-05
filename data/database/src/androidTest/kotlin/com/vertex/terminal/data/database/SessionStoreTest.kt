package com.vertex.terminal.data.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.core.api.result.valueOrNull
import com.vertex.terminal.data.database.api.model.ProfileDraft
import com.vertex.terminal.data.database.api.model.SessionState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class SessionStoreTest {

    @get:Rule
    val database = InMemoryDatabaseRule()

    private val store get() = database.access.sessions

    @Test
    fun newSessionsStartInStartingStateAndAppendToTheList() = runTest {
        val first = store.create(SessionId.random(), null, "one", null)
        val second = store.create(SessionId.random(), null, "two", "/home")

        assertEquals(SessionState.STARTING, first.state)
        assertEquals(listOf(0, 1), listOf(first.sortOrder, second.sortOrder))
        assertEquals(listOf("one", "two"), store.observeSessions().first().map { it.title })
    }

    @Test
    fun duplicateIdIsRejected() = runTest {
        val id = SessionId.random()
        store.create(id, null, "one", null)
        assertFailsWith<IllegalArgumentException> { store.create(id, null, "again", null) }
    }

    @Test
    fun updatesChangeFieldsAndReportMissingSessions() = runTest {
        val id = SessionId.random()
        store.create(id, null, "shell", null)

        assertTrue(store.updateTitle(id, "vim"))
        assertTrue(store.updateWorkingDirectory(id, "/tmp"))
        assertTrue(store.updateState(id, SessionState.EXITED, 3))
        assertFalse(store.updateTitle(SessionId.random(), "missing"))

        val session = store.get(id)!!
        assertEquals("vim", session.title)
        assertEquals("/tmp", session.workingDirectory)
        assertEquals(SessionState.EXITED, session.state)
        assertEquals(3, session.exitCode)
    }

    @Test
    fun exitCodeIsAllowedOnlyForExitedSessions() = runTest {
        val id = SessionId.random()
        store.create(id, null, "shell", null)
        assertFailsWith<IllegalArgumentException> { store.updateState(id, SessionState.KILLED, 9) }
    }

    @Test
    fun moveReordersTheList() = runTest {
        val ids = List(3) { SessionId.random() }
        ids.forEachIndexed { index, id -> store.create(id, null, "s$index", null) }

        assertTrue(store.move(ids[2], 0))

        assertEquals(listOf("s2", "s0", "s1"), store.observeSessions().first().map { it.title })
        assertEquals(listOf(0, 1, 2), store.observeSessions().first().map { it.sortOrder })
    }

    @Test
    fun interruptedSessionsAreMarkedKilledAtStartup() = runTest {
        val running = SessionId.random()
        val exited = SessionId.random()
        store.create(running, null, "running", null)
        store.updateState(running, SessionState.RUNNING, null)
        store.create(exited, null, "exited", null)
        store.updateState(exited, SessionState.EXITED, 0)

        assertEquals(1, store.markInterruptedSessionsKilled())
        assertEquals(SessionState.KILLED, store.get(running)!!.state)
        assertEquals(SessionState.EXITED, store.get(exited)!!.state)
    }

    @Test
    fun deletingAProfileKeepsItsSessionsWithoutProfile() = runTest {
        val profile = database.access.profiles.create(
            ProfileDraft("Main", null, null, loginShell = true, environment = emptyList()),
        ).valueOrNull()!!
        val id = SessionId.random()
        store.create(id, profile.id, "shell", null)

        database.access.profiles.delete(profile.id)

        assertNull(store.get(id)!!.profileId)
    }
}
