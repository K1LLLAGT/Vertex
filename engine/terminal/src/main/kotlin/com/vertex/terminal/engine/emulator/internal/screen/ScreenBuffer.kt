package com.vertex.terminal.engine.emulator.internal.screen

import com.vertex.terminal.engine.emulator.api.RowSnapshot

internal class ScreenBuffer(cols: Int, rows: Int) {

    internal var cols: Int = cols
        private set
    internal var rows: Int = rows
        private set

    private var rowsArray: Array<LongArray> = Array(rows) { blankRow(cols) }
    private var wrappedFlags: BooleanArray = BooleanArray(rows)
    internal var dirtyBits: LongArray = LongArray((rows + 63) / 64)
        private set

    internal fun blankRow(width: Int): LongArray = LongArray(width) { Cell.BLANK }

    internal fun resize(newCols: Int, newRows: Int, fillStyle: Int) {
        val newRowsArray = Array(newRows) { r ->
            if (r < rowsArray.size) {
                val old = rowsArray[r]
                if (newCols == old.size) old else resizeRow(old, newCols, fillStyle)
            } else {
                LongArray(newCols) { Cell.pack(0x20, Cell.WIDTH_NORMAL, fillStyle) }
            }
        }
        val newWrapped = BooleanArray(newRows) { r -> if (r < wrappedFlags.size) wrappedFlags[r] else false }
        rowsArray = newRowsArray
        wrappedFlags = newWrapped
        cols = newCols
        rows = newRows
        dirtyBits = LongArray((newRows + 63) / 64)
        markAllDirty()
    }

    private fun resizeRow(old: LongArray, newCols: Int, fillStyle: Int): LongArray {
        val out = LongArray(newCols)
        val copy = minOf(old.size, newCols)
        for (i in 0 until copy) out[i] = old[i]
        for (i in copy until newCols) out[i] = Cell.pack(0x20, Cell.WIDTH_NORMAL, fillStyle)
        return out
    }

    internal fun getRow(row: Int): LongArray = rowsArray[row]

    internal fun setCell(row: Int, col: Int, cell: Long) {
        if (row !in 0 until rows || col !in 0 until cols) return
        rowsArray[row][col] = cell
        markDirty(row)
    }

    internal fun getCell(row: Int, col: Int): Long {
        if (row !in 0 until rows || col !in 0 until cols) return Cell.BLANK
        return rowsArray[row][col]
    }

    internal fun scrollUp(topRow: Int, bottomRow: Int, count: Int, fillStyle: Int, onEvict: ((LongArray, Boolean) -> Unit)? = null) {
        if (count <= 0) return
        val effectiveCount = count.coerceAtMost(bottomRow - topRow + 1)
        for (i in 0 until effectiveCount) {
            val evicted = rowsArray[topRow + i]
            val wrapped = wrappedFlags[topRow + i]
            onEvict?.invoke(evicted, wrapped)
        }
        for (r in topRow..(bottomRow - effectiveCount)) {
            rowsArray[r] = rowsArray[r + effectiveCount]
            wrappedFlags[r] = wrappedFlags[r + effectiveCount]
        }
        for (r in (bottomRow - effectiveCount + 1)..bottomRow) {
            rowsArray[r] = LongArray(cols) { Cell.pack(0x20, Cell.WIDTH_NORMAL, fillStyle) }
            wrappedFlags[r] = false
        }
        for (r in topRow..bottomRow) markDirty(r)
    }

    internal fun scrollDown(topRow: Int, bottomRow: Int, count: Int, fillStyle: Int) {
        if (count <= 0) return
        val effectiveCount = count.coerceAtMost(bottomRow - topRow + 1)
        for (r in bottomRow downTo (topRow + effectiveCount)) {
            rowsArray[r] = rowsArray[r - effectiveCount]
            wrappedFlags[r] = wrappedFlags[r - effectiveCount]
        }
        for (r in topRow until (topRow + effectiveCount)) {
            rowsArray[r] = LongArray(cols) { Cell.pack(0x20, Cell.WIDTH_NORMAL, fillStyle) }
            wrappedFlags[r] = false
        }
        for (r in topRow..bottomRow) markDirty(r)
    }

    internal fun eraseLine(row: Int, fromCol: Int, toCol: Int, style: Int) {
        if (row !in 0 until rows) return
        val r = rowsArray[row]
        val start = fromCol.coerceAtLeast(0)
        val end = toCol.coerceAtMost(cols - 1)
        val blank = Cell.pack(0x20, Cell.WIDTH_NORMAL, style)
        for (c in start..end) r[c] = blank
        markDirty(row)
    }

    internal fun eraseScreen(fromRow: Int, toRow: Int, style: Int) {
        val blank = Cell.pack(0x20, Cell.WIDTH_NORMAL, style)
        for (r in fromRow..toRow) {
            if (r !in 0 until rows) continue
            val row = rowsArray[r]
            for (c in 0 until cols) row[c] = blank
            wrappedFlags[r] = false
            markDirty(r)
        }
    }

    internal fun insertLines(row: Int, count: Int, style: Int, bottomRow: Int) {
        if (row !in 0 until rows) return
        scrollDown(row, bottomRow, count, style)
    }

    internal fun deleteLines(row: Int, count: Int, style: Int, bottomRow: Int) {
        if (row !in 0 until rows) return
        scrollUp(row, bottomRow, count, style, null)
    }

    internal fun insertChars(row: Int, col: Int, count: Int, style: Int) {
        if (row !in 0 until rows || col !in 0 until cols) return
        val r = rowsArray[row]
        val shift = count.coerceAtMost(cols - col)
        val blank = Cell.pack(0x20, Cell.WIDTH_NORMAL, style)
        for (c in (cols - 1) downTo (col + shift)) r[c] = r[c - shift]
        for (c in col until (col + shift)) r[c] = blank
        markDirty(row)
    }

    internal fun deleteChars(row: Int, col: Int, count: Int, style: Int) {
        if (row !in 0 until rows || col !in 0 until cols) return
        val r = rowsArray[row]
        val shift = count.coerceAtMost(cols - col)
        val blank = Cell.pack(0x20, Cell.WIDTH_NORMAL, style)
        for (c in col until (cols - shift)) r[c] = r[c + shift]
        for (c in (cols - shift) until cols) r[c] = blank
        markDirty(row)
    }

    internal fun eraseChars(row: Int, col: Int, count: Int, style: Int) {
        if (row !in 0 until rows || col !in 0 until cols) return
        val r = rowsArray[row]
        val blank = Cell.pack(0x20, Cell.WIDTH_NORMAL, style)
        val end = (col + count).coerceAtMost(cols)
        for (c in col until end) r[c] = blank
        markDirty(row)
    }

    internal fun isWrapped(row: Int): Boolean = row in 0 until rows && wrappedFlags[row]

    internal fun setWrapped(row: Int, wrapped: Boolean) {
        if (row in 0 until rows) wrappedFlags[row] = wrapped
    }

    internal fun markDirty(row: Int) {
        if (row !in 0 until rows) return
        val bucket = row ushr 6
        val bit = 1L shl (row and 63)
        dirtyBits[bucket] = dirtyBits[bucket] or bit
    }

    internal fun markAllDirty() {
        for (i in dirtyBits.indices) dirtyBits[i] = -1L
    }

    internal fun clearDirty() {
        for (i in dirtyBits.indices) dirtyBits[i] = 0L
    }

    internal fun snapshot(): Array<RowSnapshot> {
        return Array(rows) { r ->
            val src = rowsArray[r]
            RowSnapshot(src.copyOf(), wrappedFlags[r])
        }
    }
}
