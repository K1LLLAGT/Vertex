package com.vertex.terminal.platform.integration.internal

import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.engine.emulator.api.TerminalEmulator
import com.vertex.terminal.engine.emulator.api.TerminalEmulatorFactory
import com.vertex.terminal.engine.pty.api.PtyProcess
import com.vertex.terminal.engine.pty.api.WindowSize
import com.vertex.terminal.platform.integration.api.TerminalSessionHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

internal class TerminalSessionImpl(
    override val sessionId: SessionId,
    private val process: PtyProcess,
    private val scope: CoroutineScope,
) : TerminalSessionHandle {

    override val emulator: TerminalEmulator = TerminalEmulatorFactory.create(
        cols = 80,
        rows = 24,
        scrollbackLines = 10_000,
        responseSink = { bytes -> write(bytes) },
    )

    private val inputStream = FileInputStream(process.masterFd.fileDescriptor)
    private val outputStream = FileOutputStream(process.masterFd.fileDescriptor)

    init {
        scope.launch(Dispatchers.IO) {
            val buffer = ByteArray(8192)
            try {
                while (true) {
                    val n = inputStream.read(buffer)
                    if (n < 0) break
                    emulator.processInput(buffer, 0, n)
                }
            } catch (_: IOException) {
                // PTY closed — normal terminal exit
            }
        }
    }

    override fun write(data: ByteArray) {
        scope.launch(Dispatchers.IO) {
            try {
                outputStream.write(data)
            } catch (_: IOException) {
                // PTY closed
            }
        }
    }

    override fun resize(cols: Int, rows: Int) {
        emulator.resize(cols, rows)
        process.setWindowSize(WindowSize(rows = rows, cols = cols))
    }

    override fun close() {
        scope.cancel()
        emulator.close()
        process.masterFd.close()
        process.close()
    }
}
