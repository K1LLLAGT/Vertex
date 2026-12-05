package com.vertex.terminal.engine.view.api

import android.content.Context
import android.graphics.Typeface

public data class TerminalFont(
    val typefaceNormal: Typeface,
    val typefaceBold: Typeface,
    val typefaceItalic: Typeface,
    val typefaceBoldItalic: Typeface,
    val sizeSp: Float,
    val lineSpacingMultiplier: Float = 1.0f,
) {
    public companion object {
        public fun createDefault(context: Context): TerminalFont {
            val base = Typeface.MONOSPACE
            return TerminalFont(
                typefaceNormal = base,
                typefaceBold = Typeface.create(base, Typeface.BOLD),
                typefaceItalic = Typeface.create(base, Typeface.ITALIC),
                typefaceBoldItalic = Typeface.create(base, Typeface.BOLD_ITALIC),
                sizeSp = 14f,
                lineSpacingMultiplier = 1.1f,
            )
        }
    }
}
