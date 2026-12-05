package com.vertex.terminal.platform.services.internal

import com.vertex.terminal.core.api.dispatch.DispatcherProvider
import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.core.api.result.Outcome
import com.vertex.terminal.core.api.result.outcomeFailure
import com.vertex.terminal.core.api.result.outcomeSuccess
import com.vertex.terminal.core.api.time.Clock
import com.vertex.terminal.data.database.api.ProfileDao
import com.vertex.terminal.data.database.api.SessionDao
import com.vertex.terminal.data.database.internal.entity.SessionEntity
import com.vertex.terminal.data.database.internal.entity.ShellProfileEntity
import com.vertex.terminal.engine.pty.api.ExitStatus
import com.vertex.terminal.engine.pty.api.ProcessLifecycle
import com.vertex.terminal.engine.pty.api.PtyProcess
import com.vertex.terminal.engine.pty.api.WindowSize
import com.vertex.terminal.engine.shell.api.LaunchRequest
import com.vertex.terminal.engine.shell.api.ShellLauncher
import com.vertex.terminal.engine.shell.api.ShellProfile
import com.vertex.terminal.platform.services.api.SessionError
import com.vertex.terminal.platform.services.api.SessionInfo
import com.vertex.terminal.platform.services.api.SessionManager
import com.vertex.terminal.platform.services.api.SessionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class SessionManagerImpl @Inject constructor(
    private val processLifecycle: ProcessLifecycle,
    private val shellLauncher: ShellLauncher,
    private val dispatchers: DispatcherProvider,
    private val sessionDao: SessionDao,
    private val profileDao: ProfileDao,
    private val clock: Clock,
) : SessionManager {

    private val activeSessions: ConcurrentHashMap<SessionId, ActiveSession> = ConcurrentHashMap()

    private val sessionsFlow: MutableStateFlow<Map<SessionId, ActiveSession>> =
        MutableStateFlow(emptyMap())

    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + dispatchers.io)

    override suspend fun createSession(profileId: Long?): Outcome<SessionId, SessionError> =
        withContext(dispatchers.io) {
            val profileEntity = if (profileId != null) {
                profileDao.getById(profileId) ?: profileDao.getDefault()
            } else {
                profileDao.getDefault()
            }

            val profile = profileEntity?.toShellProfile() ?: defaultShellProfile()

            val request = LaunchRequest(
                profile = profile,
                windowSize = WindowSize(rows = 24, cols = 80),
            )

            when (val spawnResult = shellLauncher.launch(request)) {
                is Outcome.Failure -> outcomeFailure(SessionError.SpawnFailed(spawnResult.error))
                is Outcome.Success -> {
                    val process = spawnResult.value
                    val now = clock.nowMillis()

                    val entity = SessionEntity(
                        profileId = profileEntity?.id ?: 0L,
                        title = profile.name,
                        createdAtMs = now,
                        lastActiveAtMs = now,
                        isActive = true,
                        workingDirectory = profile.workingDirectory,
                        pid = process.pid.toInt(),
                        exitCode = null,
                        scrollbackLines = 0,
                    )
                    val rowId = sessionDao.insert(entity)
                    val sessionId = SessionId(rowId)

                    val active = ActiveSession(
                        id = sessionId,
                        process = process,
                        title = profile.name,
                        createdAt = now,
                        state = SessionState.Running,
                    )
                    activeSessions[sessionId] = active
                    sessionsFlow.update { it + (sessionId to active) }

                    processLifecycle.register(process) { exitStatus ->
                        onProcessExit(sessionId, exitStatus)
                    }

                    outcomeSuccess(sessionId)
                }
            }
        }

    override fun getSessions(): Flow<List<SessionInfo>> =
        sessionsFlow.map { map ->
            map.values
                .sortedByDescending { it.createdAt }
                .map { it.toSessionInfo() }
        }

    override fun getSession(id: SessionId): Flow<SessionInfo?> =
        sessionsFlow.map { map -> map[id]?.toSessionInfo() }

    override suspend fun closeSession(id: SessionId): Outcome<Unit, SessionError> =
        withContext(dispatchers.io) {
            val active = activeSessions[id]
                ?: return@withContext outcomeFailure(SessionError.NotFound(id))

            if (active.state is SessionState.Closing) {
                return@withContext outcomeFailure(SessionError.AlreadyClosing)
            }

            val closing = active.copy(state = SessionState.Closing)
            activeSessions[id] = closing
            sessionsFlow.update { it + (id to closing) }

            active.process.sendSignal(SIGHUP)
            outcomeSuccess(Unit)
        }

    override suspend fun closeAllSessions() {
        val ids = activeSessions.keys.toList()
        for (id in ids) {
            closeSession(id)
        }
    }

    override fun getProcess(id: SessionId): PtyProcess? = activeSessions[id]?.process

    private fun onProcessExit(id: SessionId, exitStatus: ExitStatus) {
        val active = activeSessions.remove(id) ?: return
        sessionsFlow.update { map -> map - id }

        scope.launch {
            val exitCode = when (exitStatus) {
                is ExitStatus.Code -> exitStatus.code
                is ExitStatus.Signalled -> SIGNAL_EXIT_CODE
                is ExitStatus.Unknown -> UNKNOWN_EXIT_CODE
            }
            sessionDao.markInactive(
                id = id.value,
                exitCode = exitCode,
                lastActiveAtMs = clock.nowMillis(),
            )
        }

        active.process.close()
        processLifecycle.unregister(active.process.pid)
    }

    private fun ShellProfileEntity.toShellProfile(): ShellProfile {
        val argsList = buildList {
            val arr = JSONArray(args)
            for (i in 0 until arr.length()) add(arr.getString(i))
        }
        val envMap = buildMap {
            val obj = JSONObject(envOverrides)
            for (key in obj.keys()) put(key, obj.getString(key))
        }
        return ShellProfile(
            id = id,
            name = name,
            shellPath = shellPath,
            args = argsList,
            envOverrides = envMap,
            workingDirectory = workingDirectory,
            isDefault = isDefault,
        )
    }

    private fun defaultShellProfile(): ShellProfile = ShellProfile(
        id = 0L,
        name = "shell",
        shellPath = "/system/bin/sh",
        args = emptyList(),
        envOverrides = emptyMap(),
        workingDirectory = "/data/data/com.vertex.terminal",
        isDefault = true,
    )

    private fun ActiveSession.toSessionInfo(): SessionInfo = SessionInfo(
        id = id,
        pid = process.pid,
        title = title,
        state = state,
        createdAt = createdAt,
    )

    private companion object {
        private const val SIGHUP: Int = 1
        private const val SIGNAL_EXIT_CODE: Int = 128 + SIGHUP
        private const val UNKNOWN_EXIT_CODE: Int = -1
    }
}
