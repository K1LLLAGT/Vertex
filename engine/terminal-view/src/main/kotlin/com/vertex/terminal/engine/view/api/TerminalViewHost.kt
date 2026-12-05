package com.vertex.terminal.engine.view.api

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.vertex.terminal.engine.emulator.api.TerminalEmulator
import com.vertex.terminal.engine.emulator.api.TerminalEvent

@Composable
public fun TerminalViewHost(
    emulator: TerminalEmulator,
    font: TerminalFont,
    onSendData: (ByteArray) -> Unit,
    onEvent: (TerminalEvent) -> Unit,
    modifier: Modifier = Modifier,
    colors: TerminalColors = TerminalColors.DEFAULT,
    onResized: (cols: Int, rows: Int) -> Unit = { _, _ -> },
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            TerminalView(context).apply {
                this.colors = colors
                this.font = font
                this.emulator = emulator
                this.onSendData = onSendData
                this.onEventReceived = onEvent
                this.onResized = onResized
            }
        },
        update = { view ->
            view.colors = colors
            view.font = font
            view.emulator = emulator
            view.onSendData = onSendData
            view.onEventReceived = onEvent
            view.onResized = onResized
        },
    )
}
