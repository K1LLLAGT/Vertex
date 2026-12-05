package com.vertex.terminal.engine.pty.api

import com.vertex.terminal.core.api.result.Outcome

public interface PtySpawner {
    public fun spawn(spec: LaunchSpec): Outcome<PtyProcess, SpawnError>
}
