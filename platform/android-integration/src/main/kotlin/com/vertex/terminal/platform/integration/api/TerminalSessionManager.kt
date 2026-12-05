package com.vertex.terminal.platform.integration.api

import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.engine.pty.api.PtyProcess

public interface TerminalSessionManager {
    public fun getOrCreate(sessionId: SessionId, process: PtyProcess): TerminalSessionHandle
    public fun get(sessionId: SessionId): TerminalSessionHandle?
    public fun release(sessionId: SessionId)
}
