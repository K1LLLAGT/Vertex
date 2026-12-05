package com.vertex.terminal.engine.pty.internal

import android.os.ParcelFileDescriptor
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import android.util.MutableInt
import com.vertex.terminal.engine.pty.api.ExitStatus
import com.vertex.terminal.engine.pty.api.PtyProcess
import com.vertex.terminal.engine.pty.api.WindowSize
import java.io.FileDescriptor
import java.lang.reflect.Field

internal class PtyProcessImpl(
    override val pid: Long,
    override val masterFd: ParcelFileDescriptor,
    internal val pidFd: Int,
) : PtyProcess {

    @Volatile
    private var closed: Boolean = false

    override fun setWindowSize(size: WindowSize) {
        NativePty.nativeSetWindowSize(masterFd.fd, size.rows, size.cols)
    }

    override fun sendSignal(signal: Int) {
        if (pidFd >= 0) {
            NativePty.nativeSendSignal(pidFd, signal)
        } else {
            android.os.Process.sendSignal(pid.toInt(), signal)
        }
    }

    override fun waitForExit(): ExitStatus {
        if (pidFd >= 0) {
            val fd = intToFileDescriptor(pidFd)
            val pollfd = StructPollfd().apply {
                this.fd = fd
                this.events = OsConstants.POLLIN.toShort()
                this.revents = 0
            }
            try {
                Os.poll(arrayOf(pollfd), -1)
            } catch (_: ErrnoException) {
                return ExitStatus.Unknown
            }
        }
        return waitForExitViaWaitpid()
    }

    private fun waitForExitViaWaitpid(): ExitStatus {
        val status = MutableInt(0)
        return try {
            Os.waitpid(pid.toInt(), status, 0)
            decodeWaitStatus(status.value)
        } catch (_: ErrnoException) {
            ExitStatus.Unknown
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        try {
            masterFd.close()
        } catch (_: Throwable) {
            // Swallow close-time errors to keep cleanup idempotent.
        }
        if (pidFd >= 0) {
            try {
                Os.close(intToFileDescriptor(pidFd))
            } catch (_: ErrnoException) {
                // Already closed or invalid; nothing more to do.
            }
        }
    }

    internal companion object {
        internal fun decodeWaitStatus(status: Int): ExitStatus = when {
            OsConstants.WIFEXITED(status) -> ExitStatus.Code(OsConstants.WEXITSTATUS(status))
            OsConstants.WIFSIGNALED(status) -> ExitStatus.Signalled
            else -> ExitStatus.Unknown
        }

        private val fdSetter: Field = FileDescriptor::class.java.getDeclaredField("descriptor")
            .apply { isAccessible = true }

        internal fun intToFileDescriptor(fd: Int): FileDescriptor {
            val f = FileDescriptor()
            fdSetter.setInt(f, fd)
            return f
        }
    }
}
