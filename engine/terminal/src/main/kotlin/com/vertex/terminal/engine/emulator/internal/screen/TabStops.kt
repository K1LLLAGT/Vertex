package com.vertex.terminal.engine.emulator.internal.screen

internal class TabStops(cols: Int) {

    private var stops: BooleanArray = BooleanArray(cols)

    init {
        reset(cols)
    }

    internal fun nextTab(col: Int): Int {
        val limit = stops.size - 1
        var c = col + 1
        while (c <= limit) {
            if (stops[c]) return c
            c++
        }
        return limit.coerceAtLeast(0)
    }

    internal fun prevTab(col: Int): Int {
        var c = col - 1
        while (c > 0) {
            if (stops[c]) return c
            c--
        }
        return 0
    }

    internal fun setTabStop(col: Int) {
        if (col in stops.indices) stops[col] = true
    }

    internal fun clearTabStop(col: Int) {
        if (col in stops.indices) stops[col] = false
    }

    internal fun clearAllTabStops() {
        for (i in stops.indices) stops[i] = false
    }

    internal fun reset(cols: Int) {
        stops = BooleanArray(cols)
        var c = 8
        while (c < cols) {
            stops[c] = true
            c += 8
        }
    }
}
