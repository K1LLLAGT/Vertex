package com.vertex.terminal.engine.emulator.api.input

import com.vertex.terminal.engine.emulator.api.TerminalModes

public data class KeyPressed(
    public val keyCode: Int,
    public val unicodeChar: Int,
    public val shift: Boolean,
    public val ctrl: Boolean,
    public val alt: Boolean,
    public val meta: Boolean,
)

public object KeyEncoder {

    public const val KEY_UNKNOWN: Int = 0
    public const val KEY_ARROW_UP: Int = 1
    public const val KEY_ARROW_DOWN: Int = 2
    public const val KEY_ARROW_LEFT: Int = 3
    public const val KEY_ARROW_RIGHT: Int = 4
    public const val KEY_HOME: Int = 5
    public const val KEY_END: Int = 6
    public const val KEY_INSERT: Int = 7
    public const val KEY_DELETE: Int = 8
    public const val KEY_PAGE_UP: Int = 9
    public const val KEY_PAGE_DOWN: Int = 10
    public const val KEY_F1: Int = 11
    public const val KEY_F2: Int = 12
    public const val KEY_F3: Int = 13
    public const val KEY_F4: Int = 14
    public const val KEY_F5: Int = 15
    public const val KEY_F6: Int = 16
    public const val KEY_F7: Int = 17
    public const val KEY_F8: Int = 18
    public const val KEY_F9: Int = 19
    public const val KEY_F10: Int = 20
    public const val KEY_F11: Int = 21
    public const val KEY_F12: Int = 22
    public const val KEY_BACKSPACE: Int = 23
    public const val KEY_ENTER: Int = 24
    public const val KEY_TAB: Int = 25
    public const val KEY_ESCAPE: Int = 26
    public const val KEY_SPACE: Int = 27

    public fun encode(event: KeyPressed, modes: TerminalModes, protocol: KeyboardProtocol): ByteArray? {
        val modifier = modifierParam(event)
        return when (protocol) {
            KeyboardProtocol.KITTY_BASE, KeyboardProtocol.KITTY_FULL -> encodeKitty(event, modes, modifier)
            KeyboardProtocol.LEGACY -> encodeLegacy(event, modes, modifier)
        }
    }

    private fun encodeLegacy(event: KeyPressed, modes: TerminalModes, modifier: Int): ByteArray? {
        return when (event.keyCode) {
            KEY_ARROW_UP -> arrow(modes, modifier, 'A')
            KEY_ARROW_DOWN -> arrow(modes, modifier, 'B')
            KEY_ARROW_RIGHT -> arrow(modes, modifier, 'C')
            KEY_ARROW_LEFT -> arrow(modes, modifier, 'D')
            KEY_HOME -> csiMod(modifier, 'H', fallbackSS3 = true, modes = modes)
            KEY_END -> csiMod(modifier, 'F', fallbackSS3 = true, modes = modes)
            KEY_INSERT -> tilde(2, modifier)
            KEY_DELETE -> tilde(3, modifier)
            KEY_PAGE_UP -> tilde(5, modifier)
            KEY_PAGE_DOWN -> tilde(6, modifier)
            KEY_F1 -> functionKey(1, modifier)
            KEY_F2 -> functionKey(2, modifier)
            KEY_F3 -> functionKey(3, modifier)
            KEY_F4 -> functionKey(4, modifier)
            KEY_F5 -> tilde(15, modifier)
            KEY_F6 -> tilde(17, modifier)
            KEY_F7 -> tilde(18, modifier)
            KEY_F8 -> tilde(19, modifier)
            KEY_F9 -> tilde(20, modifier)
            KEY_F10 -> tilde(21, modifier)
            KEY_F11 -> tilde(23, modifier)
            KEY_F12 -> tilde(24, modifier)
            KEY_BACKSPACE -> if (event.alt) byteArrayOf(0x1B, 0x7F) else byteArrayOf(0x7F)
            KEY_ENTER -> byteArrayOf(0x0D)
            KEY_TAB -> if (event.shift) byteArrayOf(0x1B, '['.code.toByte(), 'Z'.code.toByte()) else byteArrayOf(0x09)
            KEY_ESCAPE -> byteArrayOf(0x1B)
            KEY_SPACE -> if (event.ctrl) byteArrayOf(0x00) else null
            else -> encodePrintable(event)
        }
    }

    private fun encodeKitty(event: KeyPressed, modes: TerminalModes, modifier: Int): ByteArray? {
        val codePoint = when (event.keyCode) {
            KEY_ARROW_UP -> 0xE000 + KEY_ARROW_UP
            KEY_ARROW_DOWN -> 0xE000 + KEY_ARROW_DOWN
            KEY_ARROW_LEFT -> 0xE000 + KEY_ARROW_LEFT
            KEY_ARROW_RIGHT -> 0xE000 + KEY_ARROW_RIGHT
            KEY_F1 -> 0xE014
            KEY_F2 -> 0xE015
            KEY_F3 -> 0xE016
            KEY_F4 -> 0xE017
            KEY_F5 -> 0xE018
            KEY_F6 -> 0xE019
            KEY_F7 -> 0xE01A
            KEY_F8 -> 0xE01B
            KEY_F9 -> 0xE01C
            KEY_F10 -> 0xE01D
            KEY_F11 -> 0xE01E
            KEY_F12 -> 0xE01F
            KEY_BACKSPACE -> 0x7F
            KEY_ENTER -> 0x0D
            KEY_TAB -> 0x09
            KEY_ESCAPE -> 0x1B
            else -> if (event.unicodeChar != 0) event.unicodeChar else return encodeLegacy(event, modes, modifier)
        }
        val sb = StringBuilder()
        sb.append("\u001B[")
        sb.append(codePoint)
        if (modifier > 1) {
            sb.append(';')
            sb.append(modifier)
        }
        sb.append('u')
        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    private fun encodePrintable(event: KeyPressed): ByteArray? {
        if (event.unicodeChar == 0) return null
        if (event.ctrl && event.unicodeChar in 0x40..0x7F) {
            val control = event.unicodeChar and 0x1F
            return if (event.alt) byteArrayOf(0x1B, control.toByte()) else byteArrayOf(control.toByte())
        }
        val codePointStr = String(Character.toChars(event.unicodeChar))
        val payload = codePointStr.toByteArray(Charsets.UTF_8)
        return if (event.alt) byteArrayOf(0x1B) + payload else payload
    }

    private fun arrow(modes: TerminalModes, modifier: Int, letter: Char): ByteArray {
        return if (modifier > 1) {
            "\u001B[1;$modifier$letter".toByteArray(Charsets.US_ASCII)
        } else if (modes.applicationCursorKeys) {
            "\u001BO$letter".toByteArray(Charsets.US_ASCII)
        } else {
            "\u001B[$letter".toByteArray(Charsets.US_ASCII)
        }
    }

    private fun csiMod(modifier: Int, letter: Char, fallbackSS3: Boolean, modes: TerminalModes): ByteArray {
        return if (modifier > 1) {
            "\u001B[1;$modifier$letter".toByteArray(Charsets.US_ASCII)
        } else if (fallbackSS3 && modes.applicationCursorKeys) {
            "\u001BO$letter".toByteArray(Charsets.US_ASCII)
        } else {
            "\u001B[$letter".toByteArray(Charsets.US_ASCII)
        }
    }

    private fun tilde(number: Int, modifier: Int): ByteArray {
        return if (modifier > 1) {
            "\u001B[$number;$modifier~".toByteArray(Charsets.US_ASCII)
        } else {
            "\u001B[$number~".toByteArray(Charsets.US_ASCII)
        }
    }

    private fun functionKey(n: Int, modifier: Int): ByteArray {
        val letter = when (n) {
            1 -> 'P'
            2 -> 'Q'
            3 -> 'R'
            4 -> 'S'
            else -> 'P'
        }
        return if (modifier > 1) {
            "\u001B[1;$modifier$letter".toByteArray(Charsets.US_ASCII)
        } else {
            "\u001BO$letter".toByteArray(Charsets.US_ASCII)
        }
    }

    private fun modifierParam(event: KeyPressed): Int {
        var bits = 0
        if (event.shift) bits = bits or 1
        if (event.alt) bits = bits or 2
        if (event.ctrl) bits = bits or 4
        if (event.meta) bits = bits or 8
        return if (bits == 0) 1 else bits + 1
    }
}
