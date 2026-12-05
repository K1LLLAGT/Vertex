package com.vertex.terminal.engine.view.internal.render

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import com.vertex.terminal.engine.emulator.api.CellStyle
import com.vertex.terminal.engine.emulator.api.RowSnapshot
import com.vertex.terminal.engine.emulator.api.StyleResolver
import com.vertex.terminal.engine.emulator.api.TerminalSnapshot
import com.vertex.terminal.engine.view.api.TerminalColors
import com.vertex.terminal.engine.view.api.TerminalFont

// TODO Phase 5+: migrate to RenderNode-based per-row caching once correctness is validated.
internal class RowRenderer(
    private var colors: TerminalColors,
    private var font: TerminalFont,
) {

    private val textPaint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = spToPx(font.sizeSp)
        typeface = font.typefaceNormal
    }
    private val bgPaint: Paint = Paint().apply { style = Paint.Style.FILL }
    private val selectionPaint: Paint = Paint().apply {
        color = colors.selectionBackground
        style = Paint.Style.FILL
    }

    internal fun updateColors(newColors: TerminalColors) {
        colors = newColors
        selectionPaint.color = newColors.selectionBackground
    }

    internal fun updateFont(newFont: TerminalFont) {
        font = newFont
        textPaint.textSize = spToPx(newFont.sizeSp)
        textPaint.typeface = newFont.typefaceNormal
    }

    internal fun textPaint(): Paint = textPaint

    internal fun drawSnapshot(
        canvas: Canvas,
        snapshot: TerminalSnapshot,
        cellWidth: Float,
        cellHeight: Float,
        scrollOffsetRows: Float,
    ) {
        canvas.drawColor(colors.background)

        val reusable = CharArray(2)
        val baselineOffset = cellHeight - textPaint.fontMetrics.descent

        val resolver = snapshot.styleResolver
        for (rowIdx in 0 until snapshot.rows) {
            val row = snapshot.rowSnapshots[rowIdx]
            val yTop = (rowIdx - scrollOffsetRows) * cellHeight
            drawRowBackgrounds(canvas, row, snapshot.cols, yTop, cellWidth, cellHeight, resolver)
            drawRowSelection(canvas, snapshot, rowIdx, yTop, cellWidth, cellHeight)
            drawRowText(canvas, row, snapshot.cols, yTop, cellWidth, cellHeight, baselineOffset, reusable, resolver)
        }

        val cursor = snapshot.cursor
        if (snapshot.modes.cursorVisible &&
            cursor.row in 0 until snapshot.rows &&
            cursor.col in 0 until snapshot.cols
        ) {
            CursorOverlay.draw(
                canvas,
                cursor.col,
                cursor.row,
                cellWidth,
                cellHeight,
                colors.cursor,
                visible = true,
            )
        }
    }

    private fun drawRowBackgrounds(
        canvas: Canvas,
        row: RowSnapshot,
        cols: Int,
        yTop: Float,
        cellWidth: Float,
        cellHeight: Float,
        resolver: StyleResolver,
    ) {
        var col = 0
        while (col < cols) {
            val styleId = row.cellStyleId(col)
            val style = resolver.resolve(styleId)
            val bg = resolveBackground(style)
            if (bg == colors.background) {
                col++
                continue
            }
            var end = col + 1
            while (end < cols && row.cellStyleId(end) == styleId) end++
            bgPaint.color = bg
            canvas.drawRect(col * cellWidth, yTop, end * cellWidth, yTop + cellHeight, bgPaint)
            col = end
        }
    }

    private fun drawRowSelection(
        canvas: Canvas,
        snapshot: TerminalSnapshot,
        rowIdx: Int,
        yTop: Float,
        cellWidth: Float,
        cellHeight: Float,
    ) {
        if (snapshot.selectionStart < 0 || snapshot.selectionEnd < 0) return
        val cols = snapshot.cols
        val lo = minOf(snapshot.selectionStart, snapshot.selectionEnd)
        val hi = maxOf(snapshot.selectionStart, snapshot.selectionEnd)
        val rowStart = rowIdx * cols
        val rowEnd = rowStart + cols - 1
        if (hi < rowStart || lo > rowEnd) return
        val lCol = if (lo >= rowStart) lo - rowStart else 0
        val rCol = if (hi <= rowEnd) hi - rowStart else cols - 1
        canvas.drawRect(lCol * cellWidth, yTop, (rCol + 1) * cellWidth, yTop + cellHeight, selectionPaint)
    }

    private fun drawRowText(
        canvas: Canvas,
        row: RowSnapshot,
        cols: Int,
        yTop: Float,
        cellWidth: Float,
        cellHeight: Float,
        baselineOffset: Float,
        reusable: CharArray,
        resolver: StyleResolver,
    ) {
        for (col in 0 until cols) {
            val widthFlag = row.cellWidthFlag(col)
            if (widthFlag == 2) continue
            val cp = row.cellCodePoint(col)
            if (cp == 0 || cp == 0x20) continue
            val styleId = row.cellStyleId(col)
            val style = resolver.resolve(styleId)
            val fg = resolveForeground(style)
            textPaint.color = fg
            textPaint.typeface = pickTypeface(style.attrs)
            textPaint.isUnderlineText = (style.attrs and CellStyle.ATTR_UNDERLINE) != 0
            textPaint.isStrikeThruText = (style.attrs and CellStyle.ATTR_STRIKETHROUGH) != 0
            val charLen = Character.toChars(cp, reusable, 0)
            canvas.drawText(reusable, 0, charLen, col * cellWidth, yTop + baselineOffset, textPaint)
        }
    }

    private fun pickTypeface(attrs: Int): Typeface {
        val bold = (attrs and CellStyle.ATTR_BOLD) != 0
        val italic = (attrs and CellStyle.ATTR_ITALIC) != 0
        return when {
            bold && italic -> font.typefaceBoldItalic
            bold -> font.typefaceBold
            italic -> font.typefaceItalic
            else -> font.typefaceNormal
        }
    }

    private fun resolveForeground(style: CellStyle): Int {
        val resolved = resolveColor(style.fg, colors.foreground)
        return if ((style.attrs and CellStyle.ATTR_INVERSE) != 0) resolveBackground(style) else resolved
    }

    private fun resolveBackground(style: CellStyle): Int {
        return resolveColor(style.bg, colors.background)
    }

    private fun resolveColor(raw: Int, default: Int): Int {
        if (raw == CellStyle.COLOR_DEFAULT) return default
        if (raw >= CellStyle.TRUECOLOR_FLAG) {
            val rgb = raw and 0xFFFFFF
            return (0xFF shl 24) or rgb
        }
        if (raw in 0..255) return colors.palette[raw]
        return default
    }

    private fun spToPx(sp: Float): Float = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_SP,
        sp,
        android.content.res.Resources.getSystem().displayMetrics,
    )
}
