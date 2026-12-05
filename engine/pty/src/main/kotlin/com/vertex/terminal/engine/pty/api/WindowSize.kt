package com.vertex.terminal.engine.pty.api

public data class WindowSize(public val rows: Int, public val cols: Int) {
    init {
        require(rows > 0 && cols > 0) { "rows and cols must be positive (got rows=$rows, cols=$cols)" }
    }
}
