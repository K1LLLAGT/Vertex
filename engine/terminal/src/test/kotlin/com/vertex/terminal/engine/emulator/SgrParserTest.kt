package com.vertex.terminal.engine.emulator

import com.vertex.terminal.engine.emulator.internal.dispatch.SgrParser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

internal class SgrParserTest {

    private fun apply(sgr: SgrParser, vararg params: Int) {
        sgr.apply(params, params.size)
    }

    @Test
    fun empty_params_resets() {
        val sgr = SgrParser()
        apply(sgr, 1)
        sgr.apply(IntArray(0), 0)
        assertEquals(0, sgr.attrs)
    }

    @Test
    fun zero_resets() {
        val sgr = SgrParser()
        apply(sgr, 1, 4)
        apply(sgr, 0)
        assertEquals(0, sgr.attrs)
        assertEquals(SgrParser.COLOR_DEFAULT, sgr.fg)
        assertEquals(SgrParser.COLOR_DEFAULT, sgr.bg)
    }

    @Test
    fun bold_sets_bit() {
        val sgr = SgrParser()
        apply(sgr, 1)
        assertTrue(sgr.attrs and SgrParser.BOLD != 0)
    }

    @Test
    fun fg_basic_colors() {
        val sgr = SgrParser()
        apply(sgr, 31)
        assertEquals(1, sgr.fg)
    }

    @Test
    fun fg_bright_colors() {
        val sgr = SgrParser()
        apply(sgr, 95)
        assertEquals(13, sgr.fg)
    }

    @Test
    fun fg_truecolor() {
        val sgr = SgrParser()
        apply(sgr, 38, 2, 10, 20, 30)
        val expected = SgrParser.TRUECOLOR_FLAG or (10 shl 16) or (20 shl 8) or 30
        assertEquals(expected, sgr.fg)
    }

    @Test
    fun fg_256_color() {
        val sgr = SgrParser()
        apply(sgr, 38, 5, 123)
        assertEquals(123, sgr.fg)
    }

    @Test
    fun bg_truecolor() {
        val sgr = SgrParser()
        apply(sgr, 48, 2, 255, 128, 64)
        val expected = SgrParser.TRUECOLOR_FLAG or (255 shl 16) or (128 shl 8) or 64
        assertEquals(expected, sgr.bg)
    }

    @Test
    fun combined_attrs_and_colors() {
        val sgr = SgrParser()
        apply(sgr, 1, 4, 31, 42)
        assertTrue(sgr.attrs and SgrParser.BOLD != 0)
        assertTrue(sgr.attrs and SgrParser.UNDERLINE != 0)
        assertEquals(1, sgr.fg)
        assertEquals(2, sgr.bg)
    }

    @Test
    fun not_bold_clears_bold_and_faint() {
        val sgr = SgrParser()
        apply(sgr, 1, 2)
        apply(sgr, 22)
        assertEquals(0, sgr.attrs and (SgrParser.BOLD or SgrParser.FAINT))
    }

    @Test
    fun underline_color_truecolor() {
        val sgr = SgrParser()
        apply(sgr, 58, 2, 1, 2, 3)
        val expected = SgrParser.TRUECOLOR_FLAG or (1 shl 16) or (2 shl 8) or 3
        assertEquals(expected, sgr.underlineColor)
    }

    @Test
    fun overline_toggle() {
        val sgr = SgrParser()
        apply(sgr, 53)
        assertTrue(sgr.attrs and SgrParser.OVERLINE != 0)
        apply(sgr, 55)
        assertEquals(0, sgr.attrs and SgrParser.OVERLINE)
    }
}
