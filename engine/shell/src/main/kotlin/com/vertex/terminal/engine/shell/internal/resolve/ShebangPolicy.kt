package com.vertex.terminal.engine.shell.internal.resolve

import java.io.File
import java.io.IOException

internal object ShebangPolicy {

    fun isScript(path: String): Boolean {
        val file = File(path)
        if (!file.isFile) return false
        return try {
            file.inputStream().use { input ->
                val b0 = input.read()
                val b1 = input.read()
                b0 == '#'.code && b1 == '!'.code
            }
        } catch (_: IOException) {
            false
        }
    }
}
