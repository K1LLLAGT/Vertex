package com.vertex.terminal.engine.emulator.internal.dispatch

import com.vertex.terminal.engine.emulator.api.TerminalEvent
import java.util.Base64

internal class OscHandler(private val state: TerminalState) {

    private val buffer: StringBuilder = StringBuilder(256)

    internal fun start() {
        buffer.setLength(0)
    }

    internal fun put(c: Int) {
        if (buffer.length < MAX_OSC_LENGTH) {
            buffer.appendCodePoint(c)
        }
    }

    internal fun end() {
        if (buffer.isEmpty()) return
        val raw = buffer.toString()
        val semi = raw.indexOf(';')
        if (semi < 0) return
        val cmdStr = raw.substring(0, semi)
        val payload = raw.substring(semi + 1)
        val cmd = cmdStr.toIntOrNull() ?: return
        dispatch(cmd, payload)
    }

    private fun dispatch(cmd: Int, payload: String) {
        when (cmd) {
            0, 2 -> state.emit(TerminalEvent.TitleChanged(payload))
            1 -> state.emit(TerminalEvent.IconNameChanged(payload))
            4 -> parsePaletteColor(payload)
            7 -> state.emit(TerminalEvent.CwdChanged(payload))
            8 -> parseHyperlink(payload)
            10 -> parseColor(payload)?.let { state.emit(TerminalEvent.ForegroundColorChanged(it)) }
            11 -> parseColor(payload)?.let { state.emit(TerminalEvent.BackgroundColorChanged(it)) }
            12 -> parseColor(payload)?.let { state.emit(TerminalEvent.ForegroundColorChanged(it)) }
            52 -> parseClipboard(payload)
            133 -> parsePromptMark(payload)
        }
    }

    private fun parsePaletteColor(payload: String) {
        val semi = payload.indexOf(';')
        if (semi < 0) return
        val index = payload.substring(0, semi).toIntOrNull() ?: return
        val color = parseColor(payload.substring(semi + 1)) ?: return
        state.emit(TerminalEvent.ColorChanged(index, color))
    }

    private fun parseColor(spec: String): Int? {
        if (spec.startsWith("#") && spec.length == 7) {
            val r = spec.substring(1, 3).toIntOrNull(16) ?: return null
            val g = spec.substring(3, 5).toIntOrNull(16) ?: return null
            val b = spec.substring(5, 7).toIntOrNull(16) ?: return null
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        if (spec.startsWith("rgb:")) {
            val parts = spec.substring(4).split('/')
            if (parts.size != 3) return null
            val r = parts[0].take(2).toIntOrNull(16) ?: return null
            val g = parts[1].take(2).toIntOrNull(16) ?: return null
            val b = parts[2].take(2).toIntOrNull(16) ?: return null
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        return null
    }

    private fun parseHyperlink(payload: String) {
        val firstSemi = payload.indexOf(';')
        if (firstSemi < 0) return
        val params = payload.substring(0, firstSemi)
        val uri = payload.substring(firstSemi + 1)
        val id = params.split(':').firstOrNull { it.startsWith("id=") }?.substring(3).orEmpty()
        if (uri.isEmpty()) {
            state.currentHyperlinkUri = null
            state.currentHyperlinkId = ""
        } else {
            state.currentHyperlinkUri = uri
            state.currentHyperlinkId = id
            state.emit(TerminalEvent.HyperlinkActivated(uri, id))
        }
    }

    private fun parseClipboard(payload: String) {
        val semi = payload.indexOf(';')
        if (semi < 0) return
        val data = payload.substring(semi + 1)
        if (data == "?") return
        val decoded = try {
            String(Base64.getDecoder().decode(data), Charsets.UTF_8)
        } catch (_: IllegalArgumentException) {
            return
        }
        state.emit(TerminalEvent.ClipboardWriteRequested(decoded))
    }

    private fun parsePromptMark(payload: String) {
        if (payload.startsWith("A")) {
            state.emit(TerminalEvent.PromptMarkAdded(state.cursorRow))
        }
    }

    private companion object {
        private const val MAX_OSC_LENGTH: Int = 8192
    }
}
