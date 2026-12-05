package com.vertex.terminal.engine.emulator.api

public class TerminalSnapshot(
    public val cols: Int,
    public val rows: Int,
    public val cursor: CursorState,
    public val scrollbackLines: Int,
    public val rowSnapshots: Array<RowSnapshot>,
    public val modes: TerminalModes,
    public val selectionStart: Int,
    public val selectionEnd: Int,
    public val styleResolver: StyleResolver,
)
