package com.vertex.terminal.ui.appshell

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.platform.services.api.SessionInfo
import com.vertex.terminal.ui.theme.VertexTheme

@Composable
public fun SessionTabBar(
    sessions: List<SessionInfo>,
    activeSessionId: SessionId?,
    onSelectSession: (SessionId) -> Unit,
    onCloseSession: (SessionId) -> Unit,
    onCreateSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedIndex = sessions.indexOfFirst { it.id == activeSessionId }.coerceAtLeast(0)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (sessions.isNotEmpty()) {
            ScrollableTabRow(
                selectedTabIndex = selectedIndex,
                modifier = Modifier.weight(1f),
                containerColor = VertexTheme.colorScheme.surface,
                contentColor = VertexTheme.colorScheme.primary,
                edgePadding = 0.dp,
            ) {
                sessions.forEachIndexed { index, session ->
                    Tab(
                        selected = index == selectedIndex,
                        onClick = { onSelectSession(session.id) },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val label = session.title.take(8).ifBlank { "${index + 1}" }
                                Text(
                                    text = label,
                                    style = VertexTheme.typography.labelMedium,
                                )
                                IconButton(
                                    onClick = { onCloseSession(session.id) },
                                    modifier = Modifier.size(24.dp).padding(start = 4.dp),
                                ) {
                                    Text(
                                        text = "×",
                                        style = VertexTheme.typography.labelLarge,
                                        color = VertexTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }

        IconButton(onClick = onCreateSession) {
            Text(
                text = "+",
                style = VertexTheme.typography.labelLarge,
                color = VertexTheme.colorScheme.primary,
            )
        }
    }
}
