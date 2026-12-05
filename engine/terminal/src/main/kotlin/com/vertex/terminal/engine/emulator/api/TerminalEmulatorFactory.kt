package com.vertex.terminal.engine.emulator.api

import com.vertex.terminal.engine.emulator.internal.TerminalEmulatorImpl

public object TerminalEmulatorFactory {

    public fun create(
        cols: Int,
        rows: Int,
        scrollbackLines: Int = 10_000,
        responseSink: ((ByteArray) -> Unit)? = null,
    ): TerminalEmulator = TerminalEmulatorImpl(cols, rows, scrollbackLines, responseSink)
}
