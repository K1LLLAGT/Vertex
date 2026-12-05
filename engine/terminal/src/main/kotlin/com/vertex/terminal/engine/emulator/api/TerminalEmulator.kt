package com.vertex.terminal.engine.emulator.api

public interface TerminalEmulator {
    public val snapshot: TerminalSnapshot
    public val styleResolver: StyleResolver
    public val cols: Int
    public val rows: Int

    public fun resize(cols: Int, rows: Int)
    public fun processInput(data: ByteArray, offset: Int = 0, length: Int = data.size)
    public fun sendEventListener(listener: (TerminalEvent) -> Unit)
    public fun scrollbackRow(lineFromTop: Int): RowSnapshot?
    public fun close()
}
