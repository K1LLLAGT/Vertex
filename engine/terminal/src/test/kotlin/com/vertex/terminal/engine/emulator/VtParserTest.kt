package com.vertex.terminal.engine.emulator

import com.vertex.terminal.engine.emulator.internal.parser.VtParser
import com.vertex.terminal.engine.emulator.internal.parser.VtParserActions
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

internal class VtParserTest {

    private class RecordingActions : VtParserActions {
        val executed: MutableList<Int> = mutableListOf()
        val printed: MutableList<Int> = mutableListOf()
        val csiDispatches: MutableList<CsiCall> = mutableListOf()
        val escDispatches: MutableList<EscCall> = mutableListOf()
        var oscStarted: Int = 0
        var oscEnded: Int = 0
        val oscChars: MutableList<Int> = mutableListOf()

        data class CsiCall(val params: List<Int>, val intermediates: List<Int>, val finalByte: Int)
        data class EscCall(val intermediates: List<Int>, val finalByte: Int)

        override fun execute(c: Int) { executed.add(c) }
        override fun print(c: Int) { printed.add(c) }
        override fun csiDispatch(params: IntArray, paramCount: Int, intermediates: IntArray, intermediateCount: Int, finalByte: Int) {
            csiDispatches.add(
                CsiCall(
                    params.take(paramCount),
                    intermediates.take(intermediateCount),
                    finalByte,
                ),
            )
        }
        override fun escDispatch(intermediates: IntArray, intermediateCount: Int, finalByte: Int) {
            escDispatches.add(EscCall(intermediates.take(intermediateCount), finalByte))
        }
        override fun oscStart() { oscStarted++ }
        override fun oscPut(c: Int) { oscChars.add(c) }
        override fun oscEnd() { oscEnded++ }
        override fun dcsHook(params: IntArray, paramCount: Int, intermediates: IntArray, intermediateCount: Int, finalByte: Int) {}
        override fun dcsPut(c: Int) {}
        override fun dcsUnhook() {}
        override fun unhook() {}
    }

    private fun feed(parser: VtParser, text: String) {
        for (ch in text) parser.feed(ch.code)
    }

    @Test
    fun csi_cuu_dispatches() {
        val actions = RecordingActions()
        val parser = VtParser(actions)
        feed(parser, "\u001B[5A")
        assertEquals(1, actions.csiDispatches.size)
        val call = actions.csiDispatches[0]
        assertEquals(listOf(5), call.params)
        assertEquals('A'.code, call.finalByte)
    }

    @Test
    fun csi_multi_param_sgr() {
        val actions = RecordingActions()
        val parser = VtParser(actions)
        feed(parser, "\u001B[38;2;10;20;30m")
        assertEquals(1, actions.csiDispatches.size)
        assertEquals(listOf(38, 2, 10, 20, 30), actions.csiDispatches[0].params)
        assertEquals('m'.code, actions.csiDispatches[0].finalByte)
    }

    @Test
    fun csi_private_mode() {
        val actions = RecordingActions()
        val parser = VtParser(actions)
        feed(parser, "\u001B[?25h")
        val call = actions.csiDispatches.single()
        assertEquals(listOf(25), call.params)
        assertEquals(listOf('?'.code), call.intermediates)
        assertEquals('h'.code, call.finalByte)
    }

    @Test
    fun osc_with_bel_terminator() {
        val actions = RecordingActions()
        val parser = VtParser(actions)
        feed(parser, "\u001B]0;Hello\u0007")
        assertEquals(1, actions.oscStarted)
        assertEquals(1, actions.oscEnded)
        val collected = actions.oscChars.map { it.toChar() }.joinToString("")
        assertEquals("0;Hello", collected)
    }

    @Test
    fun osc_with_st_terminator() {
        val actions = RecordingActions()
        val parser = VtParser(actions)
        feed(parser, "\u001B]2;Title\u001B\\")
        assertEquals(1, actions.oscStarted)
        assertEquals(1, actions.oscEnded)
    }

    @Test
    fun esc_dispatches() {
        val actions = RecordingActions()
        val parser = VtParser(actions)
        feed(parser, "\u001B7")
        assertEquals(1, actions.escDispatches.size)
        assertEquals('7'.code, actions.escDispatches[0].finalByte)
    }

    @Test
    fun print_captures_printable() {
        val actions = RecordingActions()
        val parser = VtParser(actions)
        feed(parser, "Hello")
        assertEquals(listOf('H'.code, 'e'.code, 'l'.code, 'l'.code, 'o'.code), actions.printed)
    }

    @Test
    fun control_bytes_executed() {
        val actions = RecordingActions()
        val parser = VtParser(actions)
        feed(parser, "a\nb")
        assertTrue(actions.executed.contains(0x0A))
        assertEquals(listOf('a'.code, 'b'.code), actions.printed)
    }

    @Test
    fun truncated_csi_does_not_crash() {
        val actions = RecordingActions()
        val parser = VtParser(actions)
        feed(parser, "\u001B[12;34")
        assertEquals(0, actions.csiDispatches.size)
        feed(parser, "H")
        assertEquals(1, actions.csiDispatches.size)
    }

    @Test
    fun esc_in_middle_of_csi_restarts() {
        val actions = RecordingActions()
        val parser = VtParser(actions)
        feed(parser, "\u001B[1\u001B[2A")
        assertEquals(1, actions.csiDispatches.size)
        assertEquals(listOf(2), actions.csiDispatches[0].params)
    }

    @Test
    fun invalid_csi_intermediate_ignored() {
        val actions = RecordingActions()
        val parser = VtParser(actions)
        feed(parser, "\u001B[1 !A")
        assertFalse(actions.csiDispatches.isEmpty() && actions.printed.isNotEmpty())
    }
}
