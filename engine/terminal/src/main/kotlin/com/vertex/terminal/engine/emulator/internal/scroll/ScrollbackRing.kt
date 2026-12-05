package com.vertex.terminal.engine.emulator.internal.scroll

import com.vertex.terminal.engine.emulator.api.RowSnapshot
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal class ScrollbackRing(internal val maxLines: Int) {

    private val capacityBytes: Int = estimateCapacityBytes(maxLines)
    private val buffer: ByteBuffer = ByteBuffer.allocateDirect(capacityBytes).order(ByteOrder.LITTLE_ENDIAN)

    private val offsets: IntArray = IntArray(maxLines)
    private val lengths: IntArray = IntArray(maxLines)
    private var head: Int = 0
    private var size: Int = 0
    private var writePos: Int = 0

    internal val lineCount: Int get() = size

    internal fun push(row: LongArray, cols: Int, wrapped: Boolean) {
        val lineBytes = 4 + 2 + 1 + cols * 8
        if (lineBytes > capacityBytes) return

        if (writePos + lineBytes > capacityBytes) {
            writePos = 0
        }

        while (size > 0 && wouldOverwriteOldest(writePos, lineBytes)) {
            evictOldest()
        }

        if (size == maxLines) evictOldest()

        buffer.position(writePos)
        buffer.putInt(lineBytes)
        buffer.putShort(cols.toShort())
        buffer.put(if (wrapped) 1.toByte() else 0.toByte())
        for (i in 0 until cols) buffer.putLong(row[i])

        val slot = (head + size) % maxLines
        offsets[slot] = writePos
        lengths[slot] = lineBytes
        writePos += lineBytes
        size++
    }

    private fun wouldOverwriteOldest(start: Int, length: Int): Boolean {
        if (size == 0) return false
        val end = start + length
        val oldStart = offsets[head]
        val oldEnd = oldStart + lengths[head]
        return start < oldEnd && end > oldStart
    }

    private fun evictOldest() {
        if (size == 0) return
        head = (head + 1) % maxLines
        size--
    }

    internal fun get(index: Int): RowSnapshot? {
        if (index < 0 || index >= size) return null
        val slot = (head + index) % maxLines
        val start = offsets[slot]
        buffer.position(start)
        buffer.int
        val cols = buffer.short.toInt() and 0xFFFF
        val wrapped = buffer.get().toInt() != 0
        val cells = LongArray(cols)
        for (i in 0 until cols) cells[i] = buffer.long
        return RowSnapshot(cells, wrapped)
    }

    internal fun clear() {
        head = 0
        size = 0
        writePos = 0
    }

    private companion object {
        private fun estimateCapacityBytes(maxLines: Int): Int {
            val avgCols = 160
            val perLine = 4 + 2 + 1 + avgCols * 8
            val target = maxLines.toLong() * perLine
            val minCap = 64 * 1024
            val maxCap = 64 * 1024 * 1024
            return target.coerceIn(minCap.toLong(), maxCap.toLong()).toInt()
        }
    }
}
