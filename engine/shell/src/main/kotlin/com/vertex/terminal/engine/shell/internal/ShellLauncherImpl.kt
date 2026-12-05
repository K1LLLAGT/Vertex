package com.vertex.terminal.engine.shell.internal

import android.content.Context
import com.vertex.terminal.core.api.result.Outcome
import com.vertex.terminal.engine.pty.api.LaunchSpec
import com.vertex.terminal.engine.pty.api.PtyProcess
import com.vertex.terminal.engine.pty.api.PtySpawner
import com.vertex.terminal.engine.pty.api.SpawnError
import com.vertex.terminal.engine.shell.api.LaunchRequest
import com.vertex.terminal.engine.shell.api.ShellLauncher
import com.vertex.terminal.engine.shell.internal.env.EnvironmentBuilder
import com.vertex.terminal.engine.shell.internal.resolve.LoginShellResolver
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class ShellLauncherImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val spawner: PtySpawner,
) : ShellLauncher {

    override fun launch(request: LaunchRequest): Outcome<PtyProcess, SpawnError> {
        val profile = request.profile
        val shellPath = if (File(profile.shellPath).canExecute()) {
            profile.shellPath
        } else {
            LoginShellResolver().resolve()
        }
        val argv = buildList {
            add(shellPath)
            addAll(profile.args)
        }
        val cwd = profile.workingDirectory.ifBlank { EnvironmentBuilder.HOME }
        val env = EnvironmentBuilder(context).build(profile, request.extraEnv)
        val spec = LaunchSpec(
            execPath = shellPath,
            argv = argv,
            envp = env,
            cwd = cwd,
            windowSize = request.windowSize,
        )
        return spawner.spawn(spec)
    }
}
