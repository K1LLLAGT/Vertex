package com.vertex.terminal.data.settings.api

public data class TerminalSettings(
    val fontSize: Float = 14f,
    val scrollbackLines: Int = 10_000,
    val bellEnabled: Boolean = true,
    val cursorBlink: Boolean = true,
)
