package com.vertex.terminal.engine.emulator.internal.parser

internal class Utf8StreamDecoder {

    private var pending: Int = 0
    private var bytesRemaining: Int = 0
    private var minCodePoint: Int = 0

    internal fun decode(bytes: ByteArray, offset: Int, length: Int, onCodePoint: (Int) -> Unit) {
        var i = offset
        val end = offset + length
        while (i < end) {
            val b = bytes[i].toInt() and 0xFF
            i++
            if (bytesRemaining == 0) {
                when {
                    b < 0x80 -> onCodePoint(b)
                    b < 0xC0 -> onCodePoint(0xFFFD)
                    b < 0xE0 -> {
                        pending = b and 0x1F
                        bytesRemaining = 1
                        minCodePoint = 0x80
                    }
                    b < 0xF0 -> {
                        pending = b and 0x0F
                        bytesRemaining = 2
                        minCodePoint = 0x800
                    }
                    b < 0xF8 -> {
                        pending = b and 0x07
                        bytesRemaining = 3
                        minCodePoint = 0x10000
                    }
                    else -> onCodePoint(0xFFFD)
                }
            } else {
                if ((b and 0xC0) != 0x80) {
                    onCodePoint(0xFFFD)
                    pending = 0
                    bytesRemaining = 0
                    minCodePoint = 0
                    i--
                    continue
                }
                pending = (pending shl 6) or (b and 0x3F)
                bytesRemaining--
                if (bytesRemaining == 0) {
                    val cp = pending
                    val ok = cp >= minCodePoint &&
                        cp <= 0x10FFFF &&
                        !(cp in 0xD800..0xDFFF)
                    onCodePoint(if (ok) cp else 0xFFFD)
                    pending = 0
                    minCodePoint = 0
                }
            }
        }
    }

    internal fun reset() {
        pending = 0
        bytesRemaining = 0
        minCodePoint = 0
    }
}
