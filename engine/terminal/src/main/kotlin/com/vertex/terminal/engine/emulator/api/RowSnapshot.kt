package com.vertex.terminal.engine.emulator.api

public class RowSnapshot(
    public val cells: LongArray,
    public val wrapped: Boolean,
) {
    public fun cellCodePoint(col: Int): Int {
        val cell = cells[col]
        return (cell and 0x1FFFFFL).toInt()
    }

    public fun cellStyleId(col: Int): Int {
        val cell = cells[col]
        return ((cell ushr 23) and 0xFFFFFFFFL).toInt()
    }

    public fun cellWidthFlag(col: Int): Int {
        val cell = cells[col]
        return ((cell ushr 21) and 0x3L).toInt()
    }
}
