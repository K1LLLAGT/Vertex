package com.vertex.terminal.engine.pty.api

public sealed class ExitStatus {
    public data class Code(public val code: Int) : ExitStatus()
    public data object Signalled : ExitStatus()
    public data object Unknown : ExitStatus()
}
