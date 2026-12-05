package com.vertex.terminal.ui.appshell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.vertex.terminal.ui.theme.VertexTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun AppShell(
    modifier: Modifier = Modifier,
    viewModel: SessionViewModel = hiltViewModel(),
) {
    val sessions by viewModel.sessions.collectAsState()
    val activeSessionId by viewModel.activeSessionId.collectAsState()

    Scaffold(
        modifier = modifier,
        containerColor = VertexTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Vertex",
                            style = VertexTheme.typography.labelLarge,
                            color = VertexTheme.colorScheme.primary,
                        )
                        val count = sessions.size
                        val label = if (count == 1) "1 session" else "$count sessions"
                        Text(
                            text = label,
                            style = VertexTheme.typography.labelSmall,
                            color = VertexTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = VertexTheme.colorScheme.surface,
                    titleContentColor = VertexTheme.colorScheme.primary,
                ),
            )
        },
        bottomBar = {
            SessionTabBar(
                sessions = sessions,
                activeSessionId = activeSessionId,
                onSelectSession = viewModel::selectSession,
                onCloseSession = viewModel::closeSession,
                onCreateSession = viewModel::createSession,
            )
        },
    ) { innerPadding ->
        val sessionId = activeSessionId
        if (sessionId != null) {
            TerminalScreen(
                sessionId = sessionId,
                sessionManager = viewModel.sessionManager,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No sessions — tap + to begin",
                    style = VertexTheme.typography.bodyMedium,
                    color = VertexTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.wrapContentSize(),
                )
            }
        }
    }
}
