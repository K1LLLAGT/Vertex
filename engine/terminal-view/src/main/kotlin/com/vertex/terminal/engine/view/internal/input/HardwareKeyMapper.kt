package com.vertex.terminal.engine.view.internal.input

import android.view.KeyEvent
import com.vertex.terminal.engine.emulator.api.TerminalModes
import com.vertex.terminal.engine.emulator.api.input.KeyEncoder
import com.vertex.terminal.engine.emulator.api.input.KeyPressed
import com.vertex.terminal.engine.emulator.api.input.KeyboardProtocol

internal object HardwareKeyMapper {

    internal fun map(event: KeyEvent, modes: TerminalModes, protocol: KeyboardProtocol): ByteArray? {
        val pressed = translate(event) ?: return null
        return KeyEncoder.encode(pressed, modes, protocol)
    }

    private fun translate(event: KeyEvent): KeyPressed? {
        val code = when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> KeyEncoder.KEY_ARROW_UP
            KeyEvent.KEYCODE_DPAD_DOWN -> KeyEncoder.KEY_ARROW_DOWN
            KeyEvent.KEYCODE_DPAD_LEFT -> KeyEncoder.KEY_ARROW_LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> KeyEncoder.KEY_ARROW_RIGHT
            KeyEvent.KEYCODE_MOVE_HOME -> KeyEncoder.KEY_HOME
            KeyEvent.KEYCODE_MOVE_END -> KeyEncoder.KEY_END
            KeyEvent.KEYCODE_INSERT -> KeyEncoder.KEY_INSERT
            KeyEvent.KEYCODE_FORWARD_DEL -> KeyEncoder.KEY_DELETE
            KeyEvent.KEYCODE_PAGE_UP -> KeyEncoder.KEY_PAGE_UP
            KeyEvent.KEYCODE_PAGE_DOWN -> KeyEncoder.KEY_PAGE_DOWN
            KeyEvent.KEYCODE_F1 -> KeyEncoder.KEY_F1
            KeyEvent.KEYCODE_F2 -> KeyEncoder.KEY_F2
            KeyEvent.KEYCODE_F3 -> KeyEncoder.KEY_F3
            KeyEvent.KEYCODE_F4 -> KeyEncoder.KEY_F4
            KeyEvent.KEYCODE_F5 -> KeyEncoder.KEY_F5
            KeyEvent.KEYCODE_F6 -> KeyEncoder.KEY_F6
            KeyEvent.KEYCODE_F7 -> KeyEncoder.KEY_F7
            KeyEvent.KEYCODE_F8 -> KeyEncoder.KEY_F8
            KeyEvent.KEYCODE_F9 -> KeyEncoder.KEY_F9
            KeyEvent.KEYCODE_F10 -> KeyEncoder.KEY_F10
            KeyEvent.KEYCODE_F11 -> KeyEncoder.KEY_F11
            KeyEvent.KEYCODE_F12 -> KeyEncoder.KEY_F12
            KeyEvent.KEYCODE_DEL -> KeyEncoder.KEY_BACKSPACE
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> KeyEncoder.KEY_ENTER
            KeyEvent.KEYCODE_TAB -> KeyEncoder.KEY_TAB
            KeyEvent.KEYCODE_ESCAPE -> KeyEncoder.KEY_ESCAPE
            KeyEvent.KEYCODE_SPACE -> KeyEncoder.KEY_SPACE
            KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT,
            KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_CTRL_RIGHT,
            KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.KEYCODE_ALT_RIGHT,
            KeyEvent.KEYCODE_META_LEFT, KeyEvent.KEYCODE_META_RIGHT,
            KeyEvent.KEYCODE_CAPS_LOCK, KeyEvent.KEYCODE_NUM_LOCK,
            KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_MUTE -> return null
            else -> KeyEncoder.KEY_UNKNOWN
        }
        return KeyPressed(
            keyCode = code,
            unicodeChar = event.unicodeChar and 0x7FFFFFFF,
            shift = event.isShiftPressed,
            ctrl = event.isCtrlPressed,
            alt = event.isAltPressed,
            meta = event.isMetaPressed,
        )
    }
}
