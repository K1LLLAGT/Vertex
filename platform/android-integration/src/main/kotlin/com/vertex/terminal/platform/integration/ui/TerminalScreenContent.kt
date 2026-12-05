package com.vertex.terminal.platform.integration.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.engine.emulator.api.TerminalEvent
import com.vertex.terminal.engine.pty.api.PtyProcess
import com.vertex.terminal.engine.view.api.TerminalFont
import com.vertex.terminal.engine.view.api.TerminalViewHost

@Composable
public fun TerminalScreenContent(
    sessionId: SessionId,
    process: PtyProcess,
    modifier: Modifier = Modifier,
) {
    val viewModel: TerminalSessionViewModel = hiltViewModel(
        key = "TerminalSession_${sessionId.value}",
    )
    val context = LocalContext.current

    LaunchedEffect(sessionId, process) {
        viewModel.connect(sessionId, process)
    }

    val handle by viewModel.handle.collectAsStateWithLifecycle()
    val font = remember(context) { TerminalFont.createDefault(context) }

    if (handle != null) {
        TerminalViewHost(
            emulator = handle!!.emulator,
            font = font,
            onSendData = { bytes -> handle!!.write(bytes) },
            onEvent = { event ->
                when (event) {
                    is TerminalEvent.ClipboardWriteRequested -> {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        clipboard.setPrimaryClip(ClipData.newPlainText("terminal", event.data))
                    }
                    else -> {}
                }
            },
            onResized = { cols, rows -> handle!!.resize(cols, rows) },
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF0D0D0D)),
        )
    }
}
