package com.vertex.terminal.engine.emulator.internal.screen

import com.vertex.terminal.engine.emulator.api.CellStyle
import com.vertex.terminal.engine.emulator.api.StyleResolver

internal class StyleTable : StyleResolver {

    private data class StyleRecord(
        val fg: Int,
        val bg: Int,
        val underlineColor: Int,
        val attrs: Int,
    )

    private val forward: HashMap<StyleRecord, Int> = HashMap()
    private val reverse: ArrayList<StyleRecord> = ArrayList()

    init {
        val default = StyleRecord(COLOR_DEFAULT, COLOR_DEFAULT, COLOR_DEFAULT, 0)
        forward[default] = 0
        reverse.add(default)
    }

    internal fun intern(fg: Int, bg: Int, underlineColor: Int, attrs: Int): Int {
        val record = StyleRecord(fg, bg, underlineColor, attrs)
        forward[record]?.let { return it }
        val id = reverse.size
        forward[record] = id
        reverse.add(record)
        return id
    }

    internal fun fg(styleId: Int): Int = reverse[styleId.coerceIn(0, reverse.lastIndex)].fg
    internal fun bg(styleId: Int): Int = reverse[styleId.coerceIn(0, reverse.lastIndex)].bg
    internal fun underlineColor(styleId: Int): Int = reverse[styleId.coerceIn(0, reverse.lastIndex)].underlineColor
    internal fun attrs(styleId: Int): Int = reverse[styleId.coerceIn(0, reverse.lastIndex)].attrs

    override fun resolve(styleId: Int): CellStyle {
        val r = reverse[styleId.coerceIn(0, reverse.lastIndex)]
        return CellStyle(r.fg, r.bg, r.underlineColor, r.attrs)
    }

    internal companion object {
        internal const val COLOR_DEFAULT: Int = -1
    }
}
