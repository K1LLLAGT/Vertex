package com.vertex.terminal.engine.emulator.api

public data class CursorState(
    public val col: Int,
    public val row: Int,
    public val style: Int,
    public val originRelative: Boolean,
)
