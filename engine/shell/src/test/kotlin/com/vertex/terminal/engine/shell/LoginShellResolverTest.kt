package com.vertex.terminal.engine.shell

import com.vertex.terminal.engine.shell.internal.resolve.LoginShellResolver
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class LoginShellResolverTest {

    @Test
    fun `resolve falls back to system sh when no candidate exists`(@TempDir tmp: Path) {
        val emptyPrefix = tmp.resolve("usr").toFile()
        emptyPrefix.mkdirs()
        val resolver = LoginShellResolver(prefix = emptyPrefix.absolutePath)
        assertEquals("/system/bin/sh", resolver.resolve())
    }

    @Test
    fun `isExecutable returns false for a nonexistent path`(@TempDir tmp: Path) {
        val resolver = LoginShellResolver(prefix = tmp.toAbsolutePath().toString())
        assertFalse(resolver.isExecutable(tmp.resolve("bin/does-not-exist").toString()))
    }
}
