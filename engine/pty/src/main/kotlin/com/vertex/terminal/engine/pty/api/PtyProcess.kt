package com.vertex.terminal.engine.pty.api

import android.os.ParcelFileDescriptor

public interface PtyProcess {
    public val pid: Long
    public val masterFd: ParcelFileDescriptor
    public fun setWindowSize(size: WindowSize)
    public fun sendSignal(signal: Int)
    public fun waitForExit(): ExitStatus
    public fun close()
}
