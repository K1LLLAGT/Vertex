package com.vertex.terminal.platform.services.api

import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.core.api.result.Outcome
import com.vertex.terminal.engine.pty.api.PtyProcess
import kotlinx.coroutines.flow.Flow

/**
 * Manages the lifecycle of terminal sessions: creating, observing, and closing PTY-backed shells.
 *
 * All fallible operations return [Outcome] with a typed [SessionError] on failure.
 * Reactive session state is exposed as [Flow] backed by both in-memory state and
 * the persistent Room database.
 */
public interface SessionManager {

    /**
     * Creates a new terminal session, optionally using the shell profile identified by [profileId].
     * If [profileId] is null the default profile is used.
     *
     * @return [Outcome.Success] containing the new [SessionId], or [Outcome.Failure] with a
     * [SessionError.SpawnFailed] if the shell process could not be started.
     */
    public suspend fun createSession(profileId: Long? = null): Outcome<SessionId, SessionError>

    /**
     * Returns a [Flow] of all sessions (active and recently exited), ordered by creation time
     * descending. The flow re-emits whenever any session's state changes.
     */
    public fun getSessions(): Flow<List<SessionInfo>>

    /**
     * Returns a [Flow] of the session with the given [id], or emits `null` if the session
     * does not exist. The flow re-emits on every state change.
     */
    public fun getSession(id: SessionId): Flow<SessionInfo?>

    /**
     * Closes the session identified by [id] by sending SIGHUP to its process.
     *
     * @return [Outcome.Success] if the signal was delivered, or [Outcome.Failure] with:
     * - [SessionError.NotFound] if no session with [id] exists
     * - [SessionError.AlreadyClosing] if the session is already in the [SessionState.Closing] state
     */
    public suspend fun closeSession(id: SessionId): Outcome<Unit, SessionError>

    /**
     * Closes all currently active sessions by sending SIGHUP to each process.
     * Returns after signalling all sessions; does not wait for processes to exit.
     */
    public suspend fun closeAllSessions()

    /**
     * Returns the [PtyProcess] backing the session identified by [id], or `null` if the session
     * does not exist or has already exited.
     */
    public fun getProcess(id: SessionId): PtyProcess?
}
