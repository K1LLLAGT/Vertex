package com.vertex.terminal.engine.pty.api

public data class LaunchSpec(
    public val execPath: String,
    public val argv: List<String>,
    public val envp: List<String>,
    public val cwd: String,
    public val windowSize: WindowSize,
)
