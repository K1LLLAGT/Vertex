package com.vertex.terminal.engine.view.internal.select

import com.vertex.terminal.engine.emulator.api.TerminalSnapshot

internal class SelectionModel(internal var cols: Int) {

    internal var anchorPos: Int = -1
    internal var activePos: Int = -1

    internal val hasSelection: Boolean get() = anchorPos >= 0 && activePos >= 0

    internal fun start(col: Int, row: Int) {
        val pos = row * cols + col
        anchorPos = pos
        activePos = pos
    }

    internal fun extend(col: Int, row: Int) {
        activePos = row * cols + col
    }

    internal fun clear() {
        anchorPos = -1
        activePos = -1
    }

    internal fun selectedText(snapshot: TerminalSnapshot): String {
        if (!hasSelection) return ""
        val lo = minOf(anchorPos, activePos)
        val hi = maxOf(anchorPos, activePos)
        val sb = StringBuilder()
        val tmp = CharArray(2)
        for (pos in lo..hi) {
            val r = pos / snapshot.cols
            val c = pos % snapshot.cols
            if (r >= snapshot.rows) break
            val row = snapshot.rowSnapshots[r]
            if (row.cellWidthFlag(c) == 2) continue
            val cp = row.cellCodePoint(c)
            if (cp == 0) continue
            val n = Character.toChars(cp, tmp, 0)
            sb.appendRange(tmp, 0, n)
            if (c == snapshot.cols - 1 && pos < hi) sb.append('\n')
        }
        return sb.toString()
    }
}
