package com.vertex.terminal.engine.emulator.internal.screen

internal object Cell {

    internal const val WIDTH_NORMAL: Int = 0
    internal const val WIDTH_WIDE_LEFT: Int = 1
    internal const val WIDTH_WIDE_RIGHT: Int = 2
    internal const val WIDTH_COMBINING: Int = 3

    private const val CODE_MASK: Long = 0x1FFFFFL
    private const val WIDTH_MASK: Long = 0x3L
    private const val STYLE_MASK: Long = 0xFFFFFFFFL
    private const val WIDTH_SHIFT: Int = 21
    private const val STYLE_SHIFT: Int = 23
    private const val DIRTY_BIT: Long = 1L shl 55

    internal val BLANK: Long = pack(0x20, WIDTH_NORMAL, 0)

    internal fun pack(codePoint: Int, widthFlag: Int, styleId: Int): Long {
        val cpBits = codePoint.toLong() and CODE_MASK
        val widthBits = (widthFlag.toLong() and WIDTH_MASK) shl WIDTH_SHIFT
        val styleBits = (styleId.toLong() and STYLE_MASK) shl STYLE_SHIFT
        return cpBits or widthBits or styleBits
    }

    internal fun codePoint(cell: Long): Int = (cell and CODE_MASK).toInt()

    internal fun widthFlag(cell: Long): Int = ((cell ushr WIDTH_SHIFT) and WIDTH_MASK).toInt()

    internal fun styleId(cell: Long): Int = ((cell ushr STYLE_SHIFT) and STYLE_MASK).toInt()

    internal fun markDirty(cell: Long): Long = cell or DIRTY_BIT

    internal fun clearDirty(cell: Long): Long = cell and DIRTY_BIT.inv()

    internal fun isDirty(cell: Long): Boolean = (cell and DIRTY_BIT) != 0L
}
