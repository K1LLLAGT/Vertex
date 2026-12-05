package com.vertex.terminal.engine.emulator.api

public data class CellStyle(
    public val fg: Int,
    public val bg: Int,
    public val underlineColor: Int,
    public val attrs: Int,
) {
    public companion object {
        public const val COLOR_DEFAULT: Int = -1
        public const val TRUECOLOR_FLAG: Int = 1 shl 24

        public const val ATTR_BOLD: Int = 1
        public const val ATTR_FAINT: Int = 2
        public const val ATTR_ITALIC: Int = 4
        public const val ATTR_UNDERLINE: Int = 8
        public const val ATTR_BLINK: Int = 16
        public const val ATTR_INVERSE: Int = 32
        public const val ATTR_INVISIBLE: Int = 64
        public const val ATTR_STRIKETHROUGH: Int = 128
        public const val ATTR_OVERLINE: Int = 256
        public const val ATTR_DOUBLE_UNDERLINE: Int = 512
        public const val ATTR_CURLY_UNDERLINE: Int = 1024

        public val DEFAULT: CellStyle = CellStyle(COLOR_DEFAULT, COLOR_DEFAULT, COLOR_DEFAULT, 0)
    }
}

public interface StyleResolver {
    public fun resolve(styleId: Int): CellStyle
}
