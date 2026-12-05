package com.vertex.terminal.platform.services.api

import com.vertex.terminal.engine.pty.api.ExitStatus

public sealed class SessionState {
    public data object Running : SessionState()
    public data class Exited(public val exitStatus: ExitStatus) : SessionState()
    public data object Closing : SessionState()
}
