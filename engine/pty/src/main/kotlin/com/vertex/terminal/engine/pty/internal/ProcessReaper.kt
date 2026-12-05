package com.vertex.terminal.engine.pty.internal

import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import com.vertex.terminal.engine.pty.api.ExitStatus
import com.vertex.terminal.engine.pty.api.ProcessLifecycle
import com.vertex.terminal.engine.pty.api.PtyProcess
import java.io.FileDescriptor
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class ProcessReaper @Inject constructor() : ProcessLifecycle {

    private data class Entry(
        val process: PtyProcessImpl,
        val onExit: (ExitStatus) -> Unit,
    )

    private val entries: MutableMap<Long, Entry> = ConcurrentHashMap()
    private val running: AtomicBoolean = AtomicBoolean(false)
    private val lock: Any = Any()

    @Volatile
    private var thread: Thread? = null

    @Volatile
    private var wakeReadFd: FileDescriptor? = null

    @Volatile
    private var wakeWriteFd: FileDescriptor? = null

    override fun register(process: PtyProcess, onExit: (ExitStatus) -> Unit) {
        val impl = process as PtyProcessImpl
        entries[impl.pid] = Entry(impl, onExit)
        wake()
    }

    override fun unregister(pid: Long) {
        entries.remove(pid)
        wake()
    }

    override fun start() {
        synchronized(lock) {
            if (!running.compareAndSet(false, true)) return
            val pipe = Os.pipe2(OsConstants.O_CLOEXEC or OsConstants.O_NONBLOCK)
            wakeReadFd = pipe[0]
            wakeWriteFd = pipe[1]
            val t = Thread(::run, "VertexProcessReaper").apply { isDaemon = true }
            thread = t
            t.start()
        }
    }

    override fun stop() {
        synchronized(lock) {
            if (!running.compareAndSet(true, false)) return
            wake()
            thread?.interrupt()
            thread = null
            try {
                wakeReadFd?.let { Os.close(it) }
            } catch (_: ErrnoException) {
                // Nothing to do if already closed.
            }
            try {
                wakeWriteFd?.let { Os.close(it) }
            } catch (_: ErrnoException) {
                // Nothing to do if already closed.
            }
            wakeReadFd = null
            wakeWriteFd = null
        }
    }

    private fun wake() {
        val wfd = wakeWriteFd ?: return
        try {
            Os.write(wfd, byteArrayOf(1), 0, 1)
        } catch (_: ErrnoException) {
            // Pipe may be full (EAGAIN) — any pending wakeup already pending is fine.
        }
    }

    private fun drainWake(readFd: FileDescriptor) {
        val buf = ByteArray(64)
        while (true) {
            try {
                val n = Os.read(readFd, buf, 0, buf.size)
                if (n < buf.size) return
            } catch (_: ErrnoException) {
                return
            }
        }
    }

    private fun run() {
        val readFd = wakeReadFd ?: return
        while (running.get()) {
            val snapshot = entries.values.toList()
            val pollable = snapshot.filter { it.process.pidFd >= 0 }

            val fds = ArrayList<StructPollfd>(pollable.size + 1)
            fds += StructPollfd().apply {
                this.fd = readFd
                this.events = OsConstants.POLLIN.toShort()
                this.revents = 0
            }
            for (e in pollable) {
                fds += StructPollfd().apply {
                    this.fd = PtyProcessImpl.intToFileDescriptor(e.process.pidFd)
                    this.events = OsConstants.POLLIN.toShort()
                    this.revents = 0
                }
            }

            val pollArray = fds.toTypedArray()
            val timeout = if (snapshot.any { it.process.pidFd < 0 }) 5000 else -1

            try {
                Os.poll(pollArray, timeout)
            } catch (_: ErrnoException) {
                if (!running.get()) break
                continue
            }

            if ((pollArray[0].revents.toInt() and OsConstants.POLLIN) != 0) {
                drainWake(readFd)
            }

            for (i in pollable.indices) {
                val slot = pollArray[i + 1]
                if ((slot.revents.toInt() and OsConstants.POLLIN) == 0 &&
                    (slot.revents.toInt() and OsConstants.POLLHUP) == 0
                ) continue
                val entry = pollable[i]
                val status = entry.process.waitForExit()
                if (entries.remove(entry.process.pid) != null) {
                    runCallback(entry, status)
                }
            }

            for (entry in snapshot) {
                if (entry.process.pidFd < 0) {
                    val status = reapNonBlocking(entry) ?: continue
                    if (entries.remove(entry.process.pid) != null) {
                        runCallback(entry, status)
                    }
                }
            }
        }
    }

    private fun reapNonBlocking(entry: Entry): ExitStatus? {
        val status = android.util.MutableInt(0)
        return try {
            val pid = Os.waitpid(entry.process.pid.toInt(), status, OsConstants.WNOHANG)
            if (pid == 0) null else PtyProcessImpl.decodeWaitStatus(status.value)
        } catch (_: ErrnoException) {
            ExitStatus.Unknown
        }
    }

    private fun runCallback(entry: Entry, status: ExitStatus) {
        try {
            entry.onExit(status)
        } catch (_: Throwable) {
            // Callback errors must not kill the reaper thread.
        }
    }
}
