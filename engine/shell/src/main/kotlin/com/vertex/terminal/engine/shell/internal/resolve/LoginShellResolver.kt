package com.vertex.terminal.engine.shell.internal.resolve

import com.vertex.terminal.engine.shell.internal.env.EnvironmentBuilder
import java.io.File

internal class LoginShellResolver(private val prefix: String = EnvironmentBuilder.PREFIX) {

    fun resolve(): String {
        for (candidate in PRIORITY) {
            val path = "$prefix/bin/$candidate"
            if (isExecutable(path)) return path
        }
        return FALLBACK
    }

    fun isExecutable(path: String): Boolean {
        val file = File(path)
        return file.exists() && file.canExecute()
    }

    internal companion object {
        internal const val FALLBACK: String = "/system/bin/sh"
        private val PRIORITY: List<String> = listOf("bash", "zsh", "fish", "sh")
    }
}
