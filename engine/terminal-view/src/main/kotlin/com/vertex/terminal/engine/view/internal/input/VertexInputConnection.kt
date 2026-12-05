package com.vertex.terminal.engine.view.internal.input

import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.BaseInputConnection
import com.vertex.terminal.engine.emulator.api.TerminalModes
import com.vertex.terminal.engine.emulator.api.input.KeyboardProtocol

internal class VertexInputConnection(
    view: View,
    private val onCommit: (ByteArray) -> Unit,
    private val modesProvider: () -> TerminalModes,
    private val protocolProvider: () -> KeyboardProtocol,
) : BaseInputConnection(view, false) {

    override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
        if (text.isNullOrEmpty()) return true
        onCommit(text.toString().toByteArray(Charsets.UTF_8))
        return true
    }

    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
        val payload = ByteArray(beforeLength) { 0x7F }
        if (payload.isNotEmpty()) onCommit(payload)
        return true
    }

    override fun sendKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return true
        val bytes = HardwareKeyMapper.map(event, modesProvider(), protocolProvider())
        if (bytes != null) onCommit(bytes)
        return true
    }

    override fun performEditorAction(actionCode: Int): Boolean {
        onCommit(byteArrayOf(0x0D))
        return true
    }
}
