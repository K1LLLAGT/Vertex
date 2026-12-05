package com.vertex.terminal.engine.shell

import android.content.Context
import android.content.ContextWrapper
import com.vertex.terminal.engine.shell.api.ShellProfile
import com.vertex.terminal.engine.shell.internal.env.EnvironmentBuilder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EnvironmentBuilderTest {

    private val context: Context = ContextWrapper(null)

    private fun buildEnv(
        profile: ShellProfile = DEFAULT_PROFILE,
        extraEnv: Map<String, String> = emptyMap(),
    ): Map<String, String> {
        val list = EnvironmentBuilder(context).build(profile, extraEnv)
        val map = LinkedHashMap<String, String>()
        for (entry in list) {
            val idx = entry.indexOf('=')
            map[entry.substring(0, idx)] = entry.substring(idx + 1)
        }
        return map
    }

    @Test
    fun `env includes PREFIX, HOME, TERM and LANG`() {
        val env = buildEnv()
        assertEquals("/data/data/com.vertex.terminal/files/usr", env["PREFIX"])
        assertEquals("/data/data/com.vertex.terminal/files/home", env["HOME"])
        assertEquals("xterm-256color", env["TERM"])
        assertEquals("en_US.UTF-8", env["LANG"])
    }

    @Test
    fun `SHELL matches profile shellPath`() {
        val profile = DEFAULT_PROFILE.copy(shellPath = "/custom/bin/bash")
        val env = buildEnv(profile)
        assertEquals("/custom/bin/bash", env["SHELL"])
    }

    @Test
    fun `profile envOverrides take precedence over defaults`() {
        val profile = DEFAULT_PROFILE.copy(envOverrides = mapOf("TERM" to "dumb"))
        val env = buildEnv(profile)
        assertEquals("dumb", env["TERM"])
    }

    @Test
    fun `extraEnv takes precedence over profile envOverrides`() {
        val profile = DEFAULT_PROFILE.copy(envOverrides = mapOf("TERM" to "dumb"))
        val env = buildEnv(profile, extraEnv = mapOf("TERM" to "linux"))
        assertEquals("linux", env["TERM"])
    }

    @Test
    fun `output has no duplicate keys`() {
        val profile = DEFAULT_PROFILE.copy(envOverrides = mapOf("TERM" to "dumb", "FOO" to "a"))
        val raw = EnvironmentBuilder(context).build(profile, extraEnv = mapOf("FOO" to "b"))
        val keys = raw.map { it.substringBefore('=') }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun `COLORTERM, PATH and SHELL are present`() {
        val env = buildEnv()
        assertEquals("truecolor", env["COLORTERM"])
        assertNotNull(env["PATH"])
        assertTrue(env["PATH"]!!.contains("/data/data/com.vertex.terminal/files/usr/bin"))
        assertEquals("/data/data/com.vertex.terminal/files/usr/bin/bash", env["SHELL"])
    }

    private companion object {
        val DEFAULT_PROFILE = ShellProfile(
            id = 0L,
            name = "default",
            shellPath = "/data/data/com.vertex.terminal/files/usr/bin/bash",
            args = emptyList(),
            envOverrides = emptyMap(),
            workingDirectory = "",
            isDefault = true,
        )
    }
}
