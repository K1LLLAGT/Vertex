package com.vertex.terminal.engine.shell.internal.env

import android.content.Context
import com.vertex.terminal.engine.shell.api.ShellProfile

internal class EnvironmentBuilder(private val context: Context) {

    fun build(profile: ShellProfile, extraEnv: Map<String, String>): List<String> {
        val env = LinkedHashMap<String, String>()

        env["PREFIX"] = PREFIX
        env["HOME"] = HOME
        env["TMPDIR"] = "$PREFIX/tmp"
        env["PATH"] = "$PREFIX/bin:/usr/bin:/bin"
        env["LANG"] = "en_US.UTF-8"
        env["TERM"] = "xterm-256color"
        env["COLORTERM"] = "truecolor"
        env["SHELL"] = profile.shellPath
        env["LD_PRELOAD"] = "$PREFIX/lib/libvertex-exec.so"
        env["PS1"] = "vertex@android:\\w\\$ "
        env["TERMUX_VERSION"] = "0.118.1"
        env["TERMUX_APK_RELEASE"] = "F-DROID"
        env["TERMUX__PACKAGE_MANAGER"] = "apt"
        env["TERMUX__PACKAGE_VARIANT"] = "apt"
        env["VERTEX_VERSION"] = "1.0.0"

        val passthrough = System.getenv()
        for (key in ANDROID_PASSTHROUGH_KEYS) {
            val value = passthrough[key]
            if (!value.isNullOrEmpty()) env[key] = value
        }

        for ((k, v) in profile.envOverrides) env[k] = v
        for ((k, v) in extraEnv) env[k] = v

        // The context reference is retained so the application's packageName/data dir
        // can be consulted later without changing the API surface.
        @Suppress("UNUSED_VARIABLE")
        val ctx = context

        return env.map { (k, v) -> "$k=$v" }
    }

    internal companion object {
        internal const val PREFIX: String = "/data/data/com.vertex.terminal/files/usr"
        internal const val HOME: String = "/data/data/com.vertex.terminal/files/home"

        private val ANDROID_PASSTHROUGH_KEYS: List<String> = listOf(
            "ANDROID_DATA",
            "ANDROID_ROOT",
            "ANDROID_RUNTIME_ROOT",
            "ANDROID_TZDATA_ROOT",
            "BOOTCLASSPATH",
            "DEX2OATBOOTCLASSPATH",
        )
    }
}
