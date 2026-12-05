package com.vertex.terminal.data.settings.api

public data class TerminalSettings(
    public val fontSize: Float = 14f,
    public val scrollbackLines: Int = 10_000,
    public val bellEnabled: Boolean = true,
    public val cursorBlink: Boolean = true,
)
