package com.vertex.terminal.engine.shell.api

public data class ShellProfile(
    public val id: Long,
    public val name: String,
    public val shellPath: String,
    public val args: List<String>,
    public val envOverrides: Map<String, String>,
    public val workingDirectory: String,
    public val isDefault: Boolean,
)
