package com.vertex.terminal.engine.emulator

import com.vertex.terminal.engine.emulator.internal.screen.Cell
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

internal class CellTest {

    @Test
    fun pack_unpack_null() {
        val cell = Cell.pack(0, Cell.WIDTH_NORMAL, 0)
        assertEquals(0, Cell.codePoint(cell))
        assertEquals(Cell.WIDTH_NORMAL, Cell.widthFlag(cell))
        assertEquals(0, Cell.styleId(cell))
    }

    @Test
    fun pack_unpack_ascii() {
        val cell = Cell.pack('A'.code, Cell.WIDTH_NORMAL, 42)
        assertEquals('A'.code, Cell.codePoint(cell))
        assertEquals(42, Cell.styleId(cell))
    }

    @Test
    fun pack_unpack_bmp_max() {
        val cell = Cell.pack(0xFFFF, Cell.WIDTH_WIDE_LEFT, 1)
        assertEquals(0xFFFF, Cell.codePoint(cell))
        assertEquals(Cell.WIDTH_WIDE_LEFT, Cell.widthFlag(cell))
    }

    @Test
    fun pack_unpack_supplementary_max() {
        val cell = Cell.pack(0x10FFFF, Cell.WIDTH_WIDE_LEFT, 7)
        assertEquals(0x10FFFF, Cell.codePoint(cell))
    }

    @Test
    fun pack_unpack_wide_continuation() {
        val cell = Cell.pack(0, Cell.WIDTH_WIDE_RIGHT, 3)
        assertEquals(Cell.WIDTH_WIDE_RIGHT, Cell.widthFlag(cell))
    }

    @Test
    fun style_id_max_round_trip() {
        val cell = Cell.pack('x'.code, Cell.WIDTH_NORMAL, 0x7FFFFFFF)
        assertEquals(0x7FFFFFFF, Cell.styleId(cell))
    }

    @Test
    fun dirty_flag_distinct_from_payload() {
        val cell = Cell.pack('x'.code, Cell.WIDTH_NORMAL, 10)
        val dirty = Cell.markDirty(cell)
        assertTrue(Cell.isDirty(dirty))
        assertFalse(Cell.isDirty(cell))
        assertEquals(Cell.codePoint(cell), Cell.codePoint(dirty))
        assertNotEquals(cell, dirty)
    }

    @Test
    fun blank_is_space() {
        assertEquals(0x20, Cell.codePoint(Cell.BLANK))
    }
}
