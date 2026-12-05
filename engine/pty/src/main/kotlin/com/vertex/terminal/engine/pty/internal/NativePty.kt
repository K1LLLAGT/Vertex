package com.vertex.terminal.engine.pty.internal

internal object NativePty {
    init {
        System.loadLibrary("vertex-pty")
    }

    external fun nativeSpawn(
        execPath: String,
        argv: Array<String>,
        envp: Array<String>,
        cwd: String,
        rows: Int,
        cols: Int,
        outPidFd: IntArray,
        outMasterFd: IntArray,
    ): Long

    external fun nativeSetWindowSize(masterFd: Int, rows: Int, cols: Int)

    external fun nativeSendSignal(pidFd: Int, signal: Int)
}
