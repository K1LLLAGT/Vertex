package com.vertex.terminal.platform.integration.api

import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.engine.emulator.api.TerminalEmulator

public interface TerminalSessionHandle {
    public val sessionId: SessionId
    public val emulator: TerminalEmulator
    public fun write(data: ByteArray)
    public fun resize(cols: Int, rows: Int)
    public fun close()
}
