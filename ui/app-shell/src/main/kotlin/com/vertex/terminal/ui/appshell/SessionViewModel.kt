package com.vertex.terminal.ui.appshell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.platform.services.api.SessionInfo
import com.vertex.terminal.platform.services.api.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@HiltViewModel
public class SessionViewModel @Inject constructor(
    private val sessionManager: SessionManager,
) : ViewModel() {

    public val sessions: StateFlow<List<SessionInfo>> = sessionManager
        .getSessions()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val _activeSessionId = MutableStateFlow<SessionId?>(null)
    public val activeSessionId: StateFlow<SessionId?> = _activeSessionId.asStateFlow()

    // Guards against the auto-create firing more than once if the sessions StateFlow
    // emits empty multiple times before the first session is committed.
    private val initialSessionCreated = AtomicBoolean(false)

    init {
        // Keep activeSessionId pointing to a valid session, and auto-create the first session.
        sessions.onEach { list ->
            val current = _activeSessionId.value
            when {
                list.isEmpty() -> {
                    _activeSessionId.value = null
                    if (initialSessionCreated.compareAndSet(false, true)) {
                        createSession()
                    }
                }
                list.none { it.id == current } -> {
                    _activeSessionId.value = list.first().id
                }
            }
        }.launchIn(viewModelScope)
    }

    public fun selectSession(id: SessionId) {
        _activeSessionId.value = id
    }

    public fun createSession() {
        viewModelScope.launch {
            val result = sessionManager.createSession()
            result.onSuccess { newId ->
                _activeSessionId.value = newId
            }
        }
    }

    public fun closeSession(id: SessionId) {
        viewModelScope.launch {
            sessionManager.closeSession(id)
        }
    }
}
