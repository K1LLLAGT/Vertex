package com.vertex.terminal.engine.emulator

import com.vertex.terminal.engine.emulator.internal.screen.StyleTable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

internal class StyleTableTest {

    @Test
    fun default_style_has_id_zero() {
        val table = StyleTable()
        val id = table.intern(-1, -1, -1, 0)
        assertEquals(0, id)
    }

    @Test
    fun intern_same_returns_same_id() {
        val table = StyleTable()
        val a = table.intern(1, 2, 3, 4)
        val b = table.intern(1, 2, 3, 4)
        assertEquals(a, b)
    }

    @Test
    fun different_styles_different_ids() {
        val table = StyleTable()
        val a = table.intern(1, 2, 3, 4)
        val b = table.intern(1, 2, 3, 5)
        assertNotEquals(a, b)
    }

    @Test
    fun reverse_lookup_returns_components() {
        val table = StyleTable()
        val id = table.intern(10, 20, 30, 40)
        assertEquals(10, table.fg(id))
        assertEquals(20, table.bg(id))
        assertEquals(30, table.underlineColor(id))
        assertEquals(40, table.attrs(id))
    }
}
