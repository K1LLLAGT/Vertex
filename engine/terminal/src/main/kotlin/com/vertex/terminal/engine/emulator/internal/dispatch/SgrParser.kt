package com.vertex.terminal.engine.emulator.internal.dispatch

internal class SgrParser {

    internal var fg: Int = COLOR_DEFAULT
    internal var bg: Int = COLOR_DEFAULT
    internal var underlineColor: Int = COLOR_DEFAULT
    internal var attrs: Int = 0

    internal fun reset() {
        fg = COLOR_DEFAULT
        bg = COLOR_DEFAULT
        underlineColor = COLOR_DEFAULT
        attrs = 0
    }

    internal fun apply(params: IntArray, count: Int) {
        if (count == 0) {
            reset()
            return
        }
        var i = 0
        while (i < count) {
            val p = params[i]
            when (p) {
                0 -> reset()
                1 -> attrs = attrs or BOLD
                2 -> attrs = attrs or FAINT
                3 -> attrs = attrs or ITALIC
                4 -> attrs = attrs or UNDERLINE
                5 -> attrs = attrs or BLINK
                7 -> attrs = attrs or INVERSE
                8 -> attrs = attrs or INVISIBLE
                9 -> attrs = attrs or STRIKETHROUGH
                21 -> attrs = attrs or DOUBLE_UNDERLINE
                22 -> attrs = attrs and (BOLD or FAINT).inv()
                23 -> attrs = attrs and ITALIC.inv()
                24 -> attrs = attrs and (UNDERLINE or DOUBLE_UNDERLINE or CURLY_UNDERLINE).inv()
                25 -> attrs = attrs and BLINK.inv()
                27 -> attrs = attrs and INVERSE.inv()
                28 -> attrs = attrs and INVISIBLE.inv()
                29 -> attrs = attrs and STRIKETHROUGH.inv()
                in 30..37 -> fg = p - 30
                38 -> {
                    val consumed = parseExtended(params, i, count) { color -> fg = color }
                    i += consumed
                    i++
                    continue
                }
                39 -> fg = COLOR_DEFAULT
                in 40..47 -> bg = p - 40
                48 -> {
                    val consumed = parseExtended(params, i, count) { color -> bg = color }
                    i += consumed
                    i++
                    continue
                }
                49 -> bg = COLOR_DEFAULT
                53 -> attrs = attrs or OVERLINE
                55 -> attrs = attrs and OVERLINE.inv()
                58 -> {
                    val consumed = parseExtended(params, i, count) { color -> underlineColor = color }
                    i += consumed
                    i++
                    continue
                }
                59 -> underlineColor = COLOR_DEFAULT
                in 90..97 -> fg = p - 90 + 8
                in 100..107 -> bg = p - 100 + 8
                else -> {}
            }
            i++
        }
    }

    private inline fun parseExtended(params: IntArray, start: Int, count: Int, set: (Int) -> Unit): Int {
        if (start + 1 >= count) return 0
        return when (params[start + 1]) {
            2 -> {
                if (start + 4 >= count) {
                    count - start - 1
                } else {
                    val r = params[start + 2] and 0xFF
                    val g = params[start + 3] and 0xFF
                    val b = params[start + 4] and 0xFF
                    set(TRUECOLOR_FLAG or (r shl 16) or (g shl 8) or b)
                    4
                }
            }
            5 -> {
                if (start + 2 >= count) {
                    count - start - 1
                } else {
                    set(params[start + 2] and 0xFF)
                    2
                }
            }
            else -> count - start - 1
        }
    }

    internal companion object {
        internal const val COLOR_DEFAULT: Int = -1
        internal const val TRUECOLOR_FLAG: Int = 1 shl 24

        internal const val BOLD: Int = 1
        internal const val FAINT: Int = 2
        internal const val ITALIC: Int = 4
        internal const val UNDERLINE: Int = 8
        internal const val BLINK: Int = 16
        internal const val INVERSE: Int = 32
        internal const val INVISIBLE: Int = 64
        internal const val STRIKETHROUGH: Int = 128
        internal const val OVERLINE: Int = 256
        internal const val DOUBLE_UNDERLINE: Int = 512
        internal const val CURLY_UNDERLINE: Int = 1024
    }
}
