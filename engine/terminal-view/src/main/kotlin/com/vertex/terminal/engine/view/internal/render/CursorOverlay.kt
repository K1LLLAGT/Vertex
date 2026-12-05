package com.vertex.terminal.engine.view.internal.render

import android.graphics.Canvas
import android.graphics.Paint

internal object CursorOverlay {

    internal enum class Style { BLOCK, BAR, UNDERLINE }

    internal var style: Style = Style.BLOCK
    internal var blinking: Boolean = true

    private val paint: Paint = Paint(Paint.ANTI_ALIAS_FLAG)

    internal fun draw(
        canvas: Canvas,
        col: Int,
        row: Int,
        cellWidth: Float,
        cellHeight: Float,
        color: Int,
        visible: Boolean,
    ) {
        if (!visible) return
        paint.color = color
        paint.style = Paint.Style.FILL
        val x = col * cellWidth
        val y = row * cellHeight
        when (style) {
            Style.BLOCK -> canvas.drawRect(x, y, x + cellWidth, y + cellHeight, paint)
            Style.BAR -> canvas.drawRect(x, y, x + 2f, y + cellHeight, paint)
            Style.UNDERLINE -> canvas.drawRect(x, y + cellHeight - 2f, x + cellWidth, y + cellHeight, paint)
        }
    }
}
