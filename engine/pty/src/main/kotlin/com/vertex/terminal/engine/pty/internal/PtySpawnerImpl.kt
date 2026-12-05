package com.vertex.terminal.engine.pty.internal

import android.os.ParcelFileDescriptor
import com.vertex.terminal.core.api.result.Outcome
import com.vertex.terminal.engine.pty.api.LaunchSpec
import com.vertex.terminal.engine.pty.api.PtyProcess
import com.vertex.terminal.engine.pty.api.PtySpawner
import com.vertex.terminal.engine.pty.api.SpawnError
import java.io.FileNotFoundException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class PtySpawnerImpl @Inject constructor() : PtySpawner {

    override fun spawn(spec: LaunchSpec): Outcome<PtyProcess, SpawnError> {
        val outPidFd = IntArray(1) { -1 }
        val outMasterFd = IntArray(1) { -1 }
        return try {
            val pid = NativePty.nativeSpawn(
                spec.execPath,
                spec.argv.toTypedArray(),
                spec.envp.toTypedArray(),
                spec.cwd,
                spec.windowSize.rows,
                spec.windowSize.cols,
                outPidFd,
                outMasterFd,
            )
            val masterPfd = ParcelFileDescriptor.adoptFd(outMasterFd[0])
            Outcome.Success(PtyProcessImpl(pid, masterPfd, outPidFd[0]))
        } catch (e: FileNotFoundException) {
            Outcome.Failure(SpawnError.NotFound(spec.execPath))
        } catch (e: SecurityException) {
            Outcome.Failure(SpawnError.PermissionDenied(spec.execPath))
        } catch (e: IOException) {
            val msg = e.message.orEmpty()
            when {
                msg.contains("exec format", ignoreCase = true) ->
                    Outcome.Failure(SpawnError.ExecFormatError(spec.execPath))
                else ->
                    Outcome.Failure(SpawnError.General(msg.ifBlank { "unknown spawn failure" }))
            }
        }
    }
}
