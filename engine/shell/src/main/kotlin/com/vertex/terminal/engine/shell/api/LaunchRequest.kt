package com.vertex.terminal.engine.shell.api

import com.vertex.terminal.engine.pty.api.WindowSize

public data class LaunchRequest(
    public val profile: ShellProfile,
    public val windowSize: WindowSize,
    public val extraEnv: Map<String, String> = emptyMap(),
)
