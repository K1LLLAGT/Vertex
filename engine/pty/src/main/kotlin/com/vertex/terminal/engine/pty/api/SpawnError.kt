package com.vertex.terminal.engine.pty.api

import com.vertex.terminal.core.api.result.VertexError

public sealed class SpawnError(
    override val message: String,
    override val cause: Throwable? = null,
) : VertexError(message, cause) {

    public data class NotFound(public val path: String) :
        SpawnError(message = "Executable not found: $path")

    public data class PermissionDenied(public val path: String) :
        SpawnError(message = "Permission denied: $path")

    public data class ExecFormatError(public val path: String) :
        SpawnError(message = "Exec format error: $path")

    public data class General(override val message: String) :
        SpawnError(message)
}
