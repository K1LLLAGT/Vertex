package com.vertex.terminal.platform.services.api

import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.core.api.result.VertexError
import com.vertex.terminal.engine.pty.api.SpawnError

public sealed class SessionError(
    override val message: String,
    override val cause: Throwable? = null,
) : VertexError(message, cause) {

    public data class SpawnFailed(public val spawnError: SpawnError) :
        SessionError(message = "Session spawn failed: ${spawnError.message}")

    public data class NotFound(public val id: SessionId) :
        SessionError(message = "Session not found: $id")

    public data object AlreadyClosing :
        SessionError(message = "Session is already closing")
}
