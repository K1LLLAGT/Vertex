package com.vertex.terminal.engine.pty

import com.vertex.terminal.engine.pty.api.SpawnError
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpawnErrorTest {

    @Test
    fun `NotFound carries the path and renders it in message`() {
        val err = SpawnError.NotFound(path = "/no/such/bin")
        assertEquals("/no/such/bin", err.path)
        assertTrue(err.message.contains("/no/such/bin"))
    }

    @Test
    fun `PermissionDenied carries the path`() {
        val err = SpawnError.PermissionDenied(path = "/restricted/bin")
        assertEquals("/restricted/bin", err.path)
        assertTrue(err.message.contains("/restricted/bin"))
    }

    @Test
    fun `ExecFormatError carries the path`() {
        val err = SpawnError.ExecFormatError(path = "/tmp/weird")
        assertEquals("/tmp/weird", err.path)
        assertTrue(err.message.contains("/tmp/weird"))
    }

    @Test
    fun `General exposes the raw message`() {
        val err = SpawnError.General(message = "boom")
        assertEquals("boom", err.message)
    }

    @Test
    fun `sealed subtypes can be exhaustively matched`() {
        val variants: List<SpawnError> = listOf(
            SpawnError.NotFound("/a"),
            SpawnError.PermissionDenied("/b"),
            SpawnError.ExecFormatError("/c"),
            SpawnError.General("d"),
        )
        for (v in variants) {
            val label: String = when (v) {
                is SpawnError.NotFound -> "nf"
                is SpawnError.PermissionDenied -> "pd"
                is SpawnError.ExecFormatError -> "ef"
                is SpawnError.General -> "gen"
            }
            assertTrue(label.isNotEmpty())
        }
    }
}
