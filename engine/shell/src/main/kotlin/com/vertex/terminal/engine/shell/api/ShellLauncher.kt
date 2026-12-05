package com.vertex.terminal.engine.shell.api

import com.vertex.terminal.core.api.result.Outcome
import com.vertex.terminal.engine.pty.api.PtyProcess
import com.vertex.terminal.engine.pty.api.SpawnError

public interface ShellLauncher {
    public fun launch(request: LaunchRequest): Outcome<PtyProcess, SpawnError>
}
