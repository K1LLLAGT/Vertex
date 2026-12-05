package com.vertex.terminal.data.database.api.model

import com.vertex.terminal.core.api.id.ProfileId
import com.vertex.terminal.core.api.id.SessionId

/**
 * The persisted description of a terminal session. Running processes cannot survive the app
 * process, so this is what lets the user reopen a session with the same profile and directory
 * (docs/architecture/02-module-architecture.md §3).
 *
 * @property profileId profile the session was opened with, or `null` if that profile was deleted.
 * @property title last title set by the shell (OSC 0/2) or the user.
 * @property workingDirectory last known working directory (OSC 7), or `null` if never reported.
 * @property sortOrder position in the session list, ascending.
 * @property exitCode exit status once [state] is [SessionState.EXITED].
 */
public data class SessionRecord(
    public val id: SessionId,
    public val profileId: ProfileId?,
    public val title: String,
    public val workingDirectory: String?,
    public val state: SessionState,
    public val exitCode: Int?,
    public val sortOrder: Int,
    public val createdAtEpochMillis: Long,
    public val lastActiveAtEpochMillis: Long,
)

/** Lifecycle state of a session, as last recorded (docs/architecture/04-pty-architecture.md §7). */
public enum class SessionState {
    STARTING,
    RUNNING,
    EXITED,
    KILLED,
    FAILED,
}
