package com.vertex.terminal.engine.emulator.api.input

public object MouseEncoder {

    public const val MOD_SHIFT: Int = 4
    public const val MOD_META: Int = 8
    public const val MOD_CTRL: Int = 16

    public fun encodeSgr(col: Int, row: Int, button: Int, pressed: Boolean, modifiers: Int): ByteArray {
        val code = button or modifiers
        val action = if (pressed) 'M' else 'm'
        return "\u001B[<$code;${col + 1};${row + 1}$action".toByteArray(Charsets.US_ASCII)
    }
}
