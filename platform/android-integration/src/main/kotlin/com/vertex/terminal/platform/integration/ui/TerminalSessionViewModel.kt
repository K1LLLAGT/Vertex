package com.vertex.terminal.platform.integration.ui

import androidx.lifecycle.ViewModel
import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.engine.pty.api.PtyProcess
import com.vertex.terminal.platform.integration.api.TerminalSessionHandle
import com.vertex.terminal.platform.integration.api.TerminalSessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
public class TerminalSessionViewModel @Inject constructor(
    private val terminalSessionManager: TerminalSessionManager,
) : ViewModel() {

    private val _handle = MutableStateFlow<TerminalSessionHandle?>(null)
    public val handle: StateFlow<TerminalSessionHandle?> = _handle.asStateFlow()

    public fun connect(sessionId: SessionId, process: PtyProcess) {
        if (_handle.value != null) return
        _handle.value = terminalSessionManager.getOrCreate(sessionId, process)
    }

    override fun onCleared() {
        super.onCleared()
        // Don't release here — session outlives single ViewModel instance
    }
}
