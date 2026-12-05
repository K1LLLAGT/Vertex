package com.vertex.terminal.engine.view.api

public data class TerminalColors(
    val foreground: Int,
    val background: Int,
    val cursor: Int,
    val selectionBackground: Int,
    val palette: IntArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TerminalColors) return false
        return foreground == other.foreground &&
            background == other.background &&
            cursor == other.cursor &&
            selectionBackground == other.selectionBackground &&
            palette.contentEquals(other.palette)
    }

    override fun hashCode(): Int {
        var result = foreground
        result = 31 * result + background
        result = 31 * result + cursor
        result = 31 * result + selectionBackground
        result = 31 * result + palette.contentHashCode()
        return result
    }

    public companion object {
        public val DEFAULT: TerminalColors = TerminalColors(
            foreground = 0xFFE6E6E6.toInt(),
            background = 0xFF000000.toInt(),
            cursor = 0xFFE6E6E6.toInt(),
            selectionBackground = 0x80FFFFFF.toInt(),
            palette = buildDefaultPalette(),
        )

        private fun buildDefaultPalette(): IntArray {
            val p = IntArray(256)
            p[0] = argb(0, 0, 0)
            p[1] = argb(205, 0, 0)
            p[2] = argb(0, 205, 0)
            p[3] = argb(205, 205, 0)
            p[4] = argb(0, 0, 238)
            p[5] = argb(205, 0, 205)
            p[6] = argb(0, 205, 205)
            p[7] = argb(229, 229, 229)
            p[8] = argb(127, 127, 127)
            p[9] = argb(255, 0, 0)
            p[10] = argb(0, 255, 0)
            p[11] = argb(255, 255, 0)
            p[12] = argb(92, 92, 255)
            p[13] = argb(255, 0, 255)
            p[14] = argb(0, 255, 255)
            p[15] = argb(255, 255, 255)

            val levels = intArrayOf(0, 95, 135, 175, 215, 255)
            var idx = 16
            for (r in 0..5) {
                for (g in 0..5) {
                    for (b in 0..5) {
                        p[idx++] = argb(levels[r], levels[g], levels[b])
                    }
                }
            }

            for (i in 0..23) {
                val level = 8 + i * 10
                p[232 + i] = argb(level, level, level)
            }
            return p
        }

        private fun argb(r: Int, g: Int, b: Int): Int = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
