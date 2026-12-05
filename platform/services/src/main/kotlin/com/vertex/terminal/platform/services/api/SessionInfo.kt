package com.vertex.terminal.platform.services.api

import com.vertex.terminal.core.api.id.SessionId

public data class SessionInfo(
    public val id: SessionId,
    public val pid: Long,
    public val title: String,
    public val state: SessionState,
    public val createdAt: Long,
)
