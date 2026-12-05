package com.vertex.terminal.platform.services.internal

import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.engine.pty.api.PtyProcess
import com.vertex.terminal.platform.services.api.SessionState

internal data class ActiveSession(
    val id: SessionId,
    val process: PtyProcess,
    val title: String,
    val createdAt: Long,
    val state: SessionState,
)
