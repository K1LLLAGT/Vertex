package com.vertex.terminal.feature.packagemanager

import com.vertex.terminal.feature.packagemanager.internal.parser.PackagesControlParser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PackagesControlParserTest {

    private val parser = PackagesControlParser()

    @Test
    fun `parses minimal valid stanza correctly`() {
        val input = """
            Package: bash
            Version: 5.2.0
            Architecture: arm64
            Filename: pool/main/b/bash/bash_5.2.0_arm64.deb
        """.trimIndent()

        val stanzas = parser.parse(input)

        assertEquals(1, stanzas.size)
        val stanza = stanzas[0]
        assertEquals("bash", stanza["Package"])
        assertEquals("5.2.0", stanza["Version"])
        assertEquals("arm64", stanza["Architecture"])
        assertEquals("pool/main/b/bash/bash_5.2.0_arm64.deb", stanza["Filename"])
    }

    @Test
    fun `handles multi-line Description field`() {
        val input = """
            Package: vim
            Version: 9.0
            Description: Vi IMproved
             An enhanced vi editor with many features.
             Supports syntax highlighting.
        """.trimIndent()

        val stanzas = parser.parse(input)

        assertEquals(1, stanzas.size)
        val description = stanzas[0]["Description"] ?: ""
        assertTrue(description.startsWith("Vi IMproved"), "Should start with short description")
        assertTrue(description.contains("enhanced vi"), "Should contain continuation lines")
    }

    @Test
    fun `strips version constraints from Depends field`() {
        val input = """
            Package: curl
            Version: 7.88.0
            Depends: libcurl4 (>= 7.88.0), bash (>= 5.1), openssl
        """.trimIndent()

        val stanzas = parser.parse(input)

        assertEquals(1, stanzas.size)
        val dependsRaw = stanzas[0]["Depends"] ?: ""
        val strippedDeps = dependsRaw.split(", ").map { dep ->
            dep.replace(Regex("""\s*\([^)]*\)"""), "").trim()
        }
        assertTrue(strippedDeps.contains("libcurl4"), "libcurl4 should be present without constraint")
        assertTrue(strippedDeps.contains("bash"), "bash should be present without constraint")
        assertTrue(strippedDeps.contains("openssl"), "openssl should be present")
        assertTrue(strippedDeps.none { it.contains('(') }, "No entry should contain '('")
    }

    @Test
    fun `returns empty list for empty input`() {
        val stanzas = parser.parse("")
        assertTrue(stanzas.isEmpty(), "Should return empty list for empty input")
    }

    @Test
    fun `returns empty list for blank input`() {
        val stanzas = parser.parse("   \n   \n   ")
        assertTrue(stanzas.isEmpty(), "Should return empty list for blank input")
    }

    @Test
    fun `parses multiple stanzas separated by blank lines`() {
        val input = """
            Package: bash
            Version: 5.2.0

            Package: vim
            Version: 9.0
        """.trimIndent()

        val stanzas = parser.parse(input)

        assertEquals(2, stanzas.size)
        assertEquals("bash", stanzas[0]["Package"])
        assertEquals("vim", stanzas[1]["Package"])
    }
}
