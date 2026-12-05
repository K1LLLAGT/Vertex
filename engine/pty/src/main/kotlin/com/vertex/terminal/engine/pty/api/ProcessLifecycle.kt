package com.vertex.terminal.engine.pty.api

/**
 * Manages the lifecycle of watched PTY processes — start/stop the watcher thread,
 * register new processes for exit notification, and unregister by PID.
 */
public interface ProcessLifecycle {
    public fun start()
    public fun stop()
    public fun register(process: PtyProcess, onExit: (ExitStatus) -> Unit)
    public fun unregister(pid: Long)
}
