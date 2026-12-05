package com.vertex.terminal.engine.pty

import com.vertex.terminal.engine.pty.api.LaunchSpec
import com.vertex.terminal.engine.pty.api.WindowSize
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class LaunchSpecTest {

    @Test
    fun `LaunchSpec stores all fields verbatim`() {
        val size = WindowSize(rows = 40, cols = 100)
        val spec = LaunchSpec(
            execPath = "/system/bin/sh",
            argv = listOf("/system/bin/sh", "-l"),
            envp = listOf("PATH=/usr/bin", "HOME=/home/x"),
            cwd = "/home/x",
            windowSize = size,
        )
        assertEquals("/system/bin/sh", spec.execPath)
        assertEquals(listOf("/system/bin/sh", "-l"), spec.argv)
        assertEquals(listOf("PATH=/usr/bin", "HOME=/home/x"), spec.envp)
        assertEquals("/home/x", spec.cwd)
        assertEquals(size, spec.windowSize)
    }

    @Test
    fun `WindowSize rejects zero rows`() {
        assertThrows(IllegalArgumentException::class.java) { WindowSize(rows = 0, cols = 80) }
    }

    @Test
    fun `WindowSize rejects zero cols`() {
        assertThrows(IllegalArgumentException::class.java) { WindowSize(rows = 24, cols = 0) }
    }

    @Test
    fun `WindowSize rejects negative dimensions`() {
        assertThrows(IllegalArgumentException::class.java) { WindowSize(rows = -1, cols = 80) }
        assertThrows(IllegalArgumentException::class.java) { WindowSize(rows = 24, cols = -1) }
    }

    @Test
    fun `WindowSize accepts positive dimensions`() {
        val size = WindowSize(rows = 24, cols = 80)
        assertEquals(24, size.rows)
        assertEquals(80, size.cols)
    }
}
