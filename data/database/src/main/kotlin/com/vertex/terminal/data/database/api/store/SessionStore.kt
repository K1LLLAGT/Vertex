package com.vertex.terminal.data.database.api.store

import com.vertex.terminal.core.api.id.ProfileId
import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.data.database.api.model.SessionRecord
import com.vertex.terminal.data.database.api.model.SessionState
import kotlinx.coroutines.flow.Flow

/** Persistent session descriptors (docs/architecture/04-pty-architecture.md §7). */
public interface SessionStore {

    /** All sessions in list order, updated on every change. */
    public fun observeSessions(): Flow<List<SessionRecord>>

    /** The session with [id], or `null` if it does not exist. */
    public suspend fun get(id: SessionId): SessionRecord?

    /**
     * Records a new session in state [SessionState.STARTING], placed after all existing sessions.
     *
     * @throws IllegalArgumentException if a session with [id] already exists.
     */
    public suspend fun create(
        id: SessionId,
        profileId: ProfileId?,
        title: String,
        workingDirectory: String?,
    ): SessionRecord

    /** Updates the title. Returns `false` if the session does not exist. */
    public suspend fun updateTitle(id: SessionId, title: String): Boolean

    /** Updates the last known working directory. Returns `false` if the session does not exist. */
    public suspend fun updateWorkingDirectory(id: SessionId, workingDirectory: String?): Boolean

    /**
     * Records a state change. [exitCode] is stored only for [SessionState.EXITED] and must be
     * `null` otherwise. Returns `false` if the session does not exist.
     */
    public suspend fun updateState(id: SessionId, state: SessionState, exitCode: Int?): Boolean

    /**
     * Moves the session with [id] to [targetIndex] in the list, shifting the others.
     * Returns `false` if the session does not exist.
     */
    public suspend fun move(id: SessionId, targetIndex: Int): Boolean

    /** Deletes the descriptor. Returns `false` if the session does not exist. */
    public suspend fun delete(id: SessionId): Boolean

    /**
     * Marks every session still recorded as starting or running as [SessionState.KILLED].
     * Called once at process start: such sessions belonged to a process that has died.
     *
     * @return the number of sessions marked.
     */
    public suspend fun markInterruptedSessionsKilled(): Int
}
