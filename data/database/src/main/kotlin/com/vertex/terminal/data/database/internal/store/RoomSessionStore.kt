package com.vertex.terminal.data.database.internal.store

import androidx.room.withTransaction
import com.vertex.terminal.core.api.id.ProfileId
import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.core.api.time.Clock
import com.vertex.terminal.data.database.api.model.SessionRecord
import com.vertex.terminal.data.database.api.model.SessionState
import com.vertex.terminal.data.database.api.store.SessionStore
import com.vertex.terminal.data.database.internal.VertexDatabase
import com.vertex.terminal.data.database.internal.entity.SessionEntity
import com.vertex.terminal.data.database.internal.toRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class RoomSessionStore(
    private val database: VertexDatabase,
    private val clock: Clock,
) : SessionStore {

    private val dao = database.sessionDao()

    override fun observeSessions(): Flow<List<SessionRecord>> =
        dao.observeAll().map { sessions -> sessions.map { it.toRecord() } }

    override suspend fun get(id: SessionId): SessionRecord? = dao.getById(id.value)?.toRecord()

    override suspend fun create(
        id: SessionId,
        profileId: ProfileId?,
        title: String,
        workingDirectory: String?,
    ): SessionRecord = database.withTransaction {
        require(dao.getById(id.value) == null) { "Session $id already exists" }
        val now = clock.nowEpochMillis()
        val entity = SessionEntity(
            id = id.value,
            profileId = profileId?.value,
            title = title,
            workingDirectory = workingDirectory,
            state = SessionState.STARTING.name,
            exitCode = null,
            sortOrder = dao.maxSortOrder() + 1,
            createdAt = now,
            lastActiveAt = now,
        )
        dao.insert(entity)
        entity.toRecord()
    }

    override suspend fun updateTitle(id: SessionId, title: String): Boolean =
        dao.updateTitle(id.value, title, clock.nowEpochMillis()) > 0

    override suspend fun updateWorkingDirectory(id: SessionId, workingDirectory: String?): Boolean =
        dao.updateWorkingDirectory(id.value, workingDirectory, clock.nowEpochMillis()) > 0

    override suspend fun updateState(id: SessionId, state: SessionState, exitCode: Int?): Boolean {
        require(exitCode == null || state == SessionState.EXITED) {
            "An exit code is recorded only for EXITED sessions, not $state"
        }
        return dao.updateState(id.value, state.name, exitCode, clock.nowEpochMillis()) > 0
    }

    override suspend fun move(id: SessionId, targetIndex: Int): Boolean = database.withTransaction {
        val ordered = dao.getAllOrdered()
        val current = ordered.indexOfFirst { it.id == id.value }
        if (current < 0) return@withTransaction false
        val reordered = ordered.toMutableList()
        val moved = reordered.removeAt(current)
        reordered.add(targetIndex.coerceIn(0, reordered.size), moved)
        reordered.forEachIndexed { index, session ->
            if (session.sortOrder != index) dao.updateSortOrder(session.id, index)
        }
        true
    }

    override suspend fun delete(id: SessionId): Boolean = dao.deleteById(id.value) > 0

    override suspend fun markInterruptedSessionsKilled(): Int = dao.markLiveSessions(
        killedState = SessionState.KILLED.name,
        liveStates = listOf(SessionState.STARTING.name, SessionState.RUNNING.name),
        now = clock.nowEpochMillis(),
    )
}
