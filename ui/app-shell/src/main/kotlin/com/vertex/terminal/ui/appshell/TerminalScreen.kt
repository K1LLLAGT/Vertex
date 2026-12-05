package com.vertex.terminal.ui.appshell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.ui.theme.VertexTheme

@Composable
public fun TerminalScreen(
    sessionId: SessionId,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VertexTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Session $sessionId — renderer wires in Phase 8",
            style = VertexTheme.typography.bodyMedium,
            color = VertexTheme.colorScheme.onBackground,
            modifier = Modifier.wrapContentSize(),
        )
    }
}
