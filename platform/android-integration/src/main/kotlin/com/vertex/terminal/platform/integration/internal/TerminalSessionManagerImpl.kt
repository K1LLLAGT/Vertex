package com.vertex.terminal.platform.integration.internal

import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.engine.pty.api.PtyProcess
import com.vertex.terminal.platform.integration.api.TerminalSessionHandle
import com.vertex.terminal.platform.integration.api.TerminalSessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class TerminalSessionManagerImpl @Inject constructor() : TerminalSessionManager {

    private val sessions = ConcurrentHashMap<SessionId, TerminalSessionImpl>()

    override fun getOrCreate(sessionId: SessionId, process: PtyProcess): TerminalSessionHandle {
        return sessions.getOrPut(sessionId) {
            TerminalSessionImpl(
                sessionId = sessionId,
                process = process,
                scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            )
        }
    }

    override fun get(sessionId: SessionId): TerminalSessionHandle? = sessions[sessionId]

    override fun release(sessionId: SessionId) {
        sessions.remove(sessionId)?.close()
    }
}
