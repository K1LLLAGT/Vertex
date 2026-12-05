package com.vertex.terminal.ui.appshell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.platform.integration.ui.TerminalScreenContent
import com.vertex.terminal.platform.services.api.SessionManager
import com.vertex.terminal.platform.services.api.SessionState

@Composable
public fun TerminalScreen(
    sessionId: SessionId,
    sessionManager: SessionManager,
    modifier: Modifier = Modifier,
) {
    val session by sessionManager.getSession(sessionId).collectAsStateWithLifecycle(initialValue = null)
    val process = sessionManager.getProcess(sessionId)

    if (process != null && session?.state is SessionState.Running) {
        TerminalScreenContent(
            sessionId = sessionId,
            process = process,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF0D0D0D)),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = Color(0xFF1DB954))
        }
    }
}
