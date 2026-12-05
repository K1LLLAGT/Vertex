package com.vertex.terminal.engine.emulator.internal.dispatch

import com.vertex.terminal.engine.emulator.api.TerminalModes
import com.vertex.terminal.engine.emulator.internal.screen.ScrollRegion

internal class CsiHandler(private val state: TerminalState) {

    internal fun dispatch(
        params: IntArray,
        paramCount: Int,
        intermediates: IntArray,
        intermediateCount: Int,
        finalByte: Int,
    ) {
        val isPrivate = intermediateCount > 0 && intermediates[0] == '?'.code
        val gt = intermediateCount > 0 && intermediates[0] == '>'.code

        when (finalByte) {
            'A'.code -> cursorUp(paramOrDefault(params, paramCount, 0, 1))
            'B'.code -> cursorDown(paramOrDefault(params, paramCount, 0, 1))
            'C'.code -> cursorForward(paramOrDefault(params, paramCount, 0, 1))
            'D'.code -> cursorBack(paramOrDefault(params, paramCount, 0, 1))
            'E'.code -> cursorNextLine(paramOrDefault(params, paramCount, 0, 1))
            'F'.code -> cursorPrevLine(paramOrDefault(params, paramCount, 0, 1))
            'G'.code, '`'.code -> cursorColumnAbsolute(paramOrDefault(params, paramCount, 0, 1))
            'H'.code, 'f'.code -> cursorPosition(
                paramOrDefault(params, paramCount, 0, 1),
                paramOrDefault(params, paramCount, 1, 1),
            )
            'I'.code -> cursorForwardTab(paramOrDefault(params, paramCount, 0, 1))
            'J'.code -> eraseInDisplay(paramOrDefault(params, paramCount, 0, 0))
            'K'.code -> eraseInLine(paramOrDefault(params, paramCount, 0, 0))
            'L'.code -> insertLines(paramOrDefault(params, paramCount, 0, 1))
            'M'.code -> deleteLines(paramOrDefault(params, paramCount, 0, 1))
            'P'.code -> deleteChars(paramOrDefault(params, paramCount, 0, 1))
            '@'.code -> insertChars(paramOrDefault(params, paramCount, 0, 1))
            'S'.code -> scrollUp(paramOrDefault(params, paramCount, 0, 1))
            'T'.code -> scrollDown(paramOrDefault(params, paramCount, 0, 1))
            'X'.code -> eraseChars(paramOrDefault(params, paramCount, 0, 1))
            'Z'.code -> cursorBackwardTab(paramOrDefault(params, paramCount, 0, 1))
            'c'.code -> {
                if (gt) state.queueResponse("\u001B[>65;6301;0c".toByteArray(Charsets.US_ASCII))
                else state.queueResponse("\u001B[?62;1;22c".toByteArray(Charsets.US_ASCII))
            }
            'd'.code -> verticalPositionAbsolute(paramOrDefault(params, paramCount, 0, 1))
            'g'.code -> tabClear(paramOrDefault(params, paramCount, 0, 0))
            'h'.code -> setModes(params, paramCount, isPrivate, enable = true)
            'l'.code -> setModes(params, paramCount, isPrivate, enable = false)
            'm'.code -> state.sgr.apply(params, paramCount)
            'n'.code -> deviceStatusReport(paramOrDefault(params, paramCount, 0, 0), isPrivate)
            'r'.code -> setScrollRegion(
                paramOrDefault(params, paramCount, 0, 1),
                paramOrDefault(params, paramCount, 1, state.rows()),
            )
            's'.code -> {
                if (state.modes.leftRightMarginMode) {
                    setLeftRightMargin(
                        paramOrDefault(params, paramCount, 0, 1),
                        paramOrDefault(params, paramCount, 1, state.cols()),
                    )
                } else {
                    saveCursor()
                }
            }
            'u'.code -> restoreCursor()
        }
    }

    private fun paramOrDefault(params: IntArray, count: Int, index: Int, default: Int): Int {
        if (index >= count) return default
        val v = params[index]
        return if (v == 0 && default != 0 && index == 0 && isZeroParamMeaningful()) 0 else if (v == 0) default else v
    }

    private fun isZeroParamMeaningful(): Boolean = false

    private fun cursorUp(n: Int) {
        state.cursorRow = (state.cursorRow - n).coerceAtLeast(topBoundary())
    }

    private fun cursorDown(n: Int) {
        state.cursorRow = (state.cursorRow + n).coerceAtMost(bottomBoundary())
    }

    private fun cursorForward(n: Int) {
        state.cursorCol = (state.cursorCol + n).coerceAtMost(state.cols() - 1)
    }

    private fun cursorBack(n: Int) {
        state.cursorCol = (state.cursorCol - n).coerceAtLeast(0)
    }

    private fun cursorNextLine(n: Int) {
        state.cursorRow = (state.cursorRow + n).coerceAtMost(bottomBoundary())
        state.cursorCol = 0
    }

    private fun cursorPrevLine(n: Int) {
        state.cursorRow = (state.cursorRow - n).coerceAtLeast(topBoundary())
        state.cursorCol = 0
    }

    private fun cursorColumnAbsolute(col: Int) {
        state.cursorCol = (col - 1).coerceIn(0, state.cols() - 1)
    }

    private fun cursorPosition(row: Int, col: Int) {
        val originRow = if (state.modes.originMode) state.scrollRegion.top else 0
        val originCol = if (state.modes.originMode) state.scrollRegion.left else 0
        state.cursorRow = (originRow + row - 1).coerceIn(topBoundary(), bottomBoundary())
        state.cursorCol = (originCol + col - 1).coerceIn(0, state.cols() - 1)
    }

    private fun cursorForwardTab(n: Int) {
        var col = state.cursorCol
        repeat(n) { col = state.tabStops.nextTab(col) }
        state.cursorCol = col.coerceAtMost(state.cols() - 1)
    }

    private fun cursorBackwardTab(n: Int) {
        var col = state.cursorCol
        repeat(n) { col = state.tabStops.prevTab(col) }
        state.cursorCol = col.coerceAtLeast(0)
    }

    private fun eraseInDisplay(mode: Int) {
        val screen = state.currentScreen()
        val styleId = state.currentStyleId()
        when (mode) {
            0 -> {
                screen.eraseLine(state.cursorRow, state.cursorCol, screen.cols - 1, styleId)
                if (state.cursorRow + 1 <= screen.rows - 1) {
                    screen.eraseScreen(state.cursorRow + 1, screen.rows - 1, styleId)
                }
            }
            1 -> {
                if (state.cursorRow - 1 >= 0) screen.eraseScreen(0, state.cursorRow - 1, styleId)
                screen.eraseLine(state.cursorRow, 0, state.cursorCol, styleId)
            }
            2 -> screen.eraseScreen(0, screen.rows - 1, styleId)
            3 -> {
                screen.eraseScreen(0, screen.rows - 1, styleId)
                state.scrollback.clear()
            }
        }
    }

    private fun eraseInLine(mode: Int) {
        val screen = state.currentScreen()
        val styleId = state.currentStyleId()
        when (mode) {
            0 -> screen.eraseLine(state.cursorRow, state.cursorCol, screen.cols - 1, styleId)
            1 -> screen.eraseLine(state.cursorRow, 0, state.cursorCol, styleId)
            2 -> screen.eraseLine(state.cursorRow, 0, screen.cols - 1, styleId)
        }
    }

    private fun insertLines(n: Int) {
        val screen = state.currentScreen()
        if (state.cursorRow < state.scrollRegion.top || state.cursorRow > state.scrollRegion.bottom) return
        screen.insertLines(state.cursorRow, n, state.currentStyleId(), state.scrollRegion.bottom)
    }

    private fun deleteLines(n: Int) {
        val screen = state.currentScreen()
        if (state.cursorRow < state.scrollRegion.top || state.cursorRow > state.scrollRegion.bottom) return
        screen.deleteLines(state.cursorRow, n, state.currentStyleId(), state.scrollRegion.bottom)
    }

    private fun deleteChars(n: Int) {
        state.currentScreen().deleteChars(state.cursorRow, state.cursorCol, n, state.currentStyleId())
    }

    private fun insertChars(n: Int) {
        state.currentScreen().insertChars(state.cursorRow, state.cursorCol, n, state.currentStyleId())
    }

    private fun scrollUp(n: Int) {
        val screen = state.currentScreen()
        val onEvict: ((LongArray, Boolean) -> Unit)? = if (!state.modes.altScreenActive) { row, wrapped ->
            state.scrollback.push(row, screen.cols, wrapped)
        } else null
        screen.scrollUp(state.scrollRegion.top, state.scrollRegion.bottom, n, state.currentStyleId(), onEvict)
    }

    private fun scrollDown(n: Int) {
        state.currentScreen().scrollDown(state.scrollRegion.top, state.scrollRegion.bottom, n, state.currentStyleId())
    }

    private fun eraseChars(n: Int) {
        state.currentScreen().eraseChars(state.cursorRow, state.cursorCol, n, state.currentStyleId())
    }

    private fun verticalPositionAbsolute(row: Int) {
        state.cursorRow = (row - 1).coerceIn(0, state.rows() - 1)
    }

    private fun tabClear(mode: Int) {
        when (mode) {
            0 -> state.tabStops.clearTabStop(state.cursorCol)
            3 -> state.tabStops.clearAllTabStops()
        }
    }

    private fun setModes(params: IntArray, count: Int, isPrivate: Boolean, enable: Boolean) {
        for (i in 0 until count) {
            applyMode(params[i], isPrivate, enable)
        }
    }

    private fun applyMode(param: Int, isPrivate: Boolean, enable: Boolean) {
        val m = state.modes
        state.modes = if (isPrivate) {
            when (param) {
                1 -> m.copy(applicationCursorKeys = enable)
                6 -> m.copy(originMode = enable).also { resetCursorOnOrigin(it) }
                7 -> m.copy(autoWrap = enable)
                25 -> m.copy(cursorVisible = enable)
                47 -> switchAltScreen(enable, saveCursor = false)
                69 -> m.copy(leftRightMarginMode = enable)
                1000 -> m.copy(mouseNormal = enable)
                1002 -> m.copy(mouseButton = enable)
                1003 -> m.copy(mouseAnyEvent = enable)
                1004 -> m.copy(focusEvents = enable)
                1006 -> m.copy(mouseSgr = enable)
                1047 -> switchAltScreen(enable, saveCursor = false)
                1048 -> {
                    if (enable) saveCursor() else restoreCursor()
                    m
                }
                1049 -> switchAltScreen(enable, saveCursor = true)
                2004 -> m.copy(bracketedPaste = enable)
                2026 -> m.copy(synchronizedOutput = enable)
                else -> m
            }
        } else {
            when (param) {
                4 -> m.copy(insertMode = enable)
                else -> m
            }
        }
    }

    private fun resetCursorOnOrigin(modes: TerminalModes) {
        if (modes.originMode) {
            state.cursorRow = state.scrollRegion.top
            state.cursorCol = state.scrollRegion.left
        } else {
            state.cursorRow = 0
            state.cursorCol = 0
        }
    }

    private fun switchAltScreen(enable: Boolean, saveCursor: Boolean): TerminalModes {
        val m = state.modes
        if (enable == m.altScreenActive) return m
        if (enable) {
            if (saveCursor) saveCursor()
            val styleId = state.currentStyleId()
            state.altScreen.eraseScreen(0, state.altScreen.rows - 1, styleId)
            state.cursorRow = 0
            state.cursorCol = 0
        } else {
            if (saveCursor) restoreCursor()
        }
        return m.copy(altScreenActive = enable, altScreenSaveCursor = saveCursor)
    }

    private fun deviceStatusReport(mode: Int, isPrivate: Boolean) {
        when (mode) {
            5 -> state.queueResponse("\u001B[0n".toByteArray(Charsets.US_ASCII))
            6 -> {
                val row = state.cursorRow + 1
                val col = state.cursorCol + 1
                val payload = if (isPrivate) "\u001B[?$row;${col}R" else "\u001B[$row;${col}R"
                state.queueResponse(payload.toByteArray(Charsets.US_ASCII))
            }
        }
    }

    private fun setScrollRegion(top: Int, bottom: Int) {
        val t = (top - 1).coerceAtLeast(0)
        val b = (bottom - 1).coerceAtMost(state.rows() - 1)
        if (t < b) {
            state.scrollRegion = ScrollRegion(t, b, state.scrollRegion.left, state.scrollRegion.right)
            cursorPosition(1, 1)
        }
    }

    private fun setLeftRightMargin(left: Int, right: Int) {
        val l = (left - 1).coerceAtLeast(0)
        val r = (right - 1).coerceAtMost(state.cols() - 1)
        if (l < r) {
            state.scrollRegion = ScrollRegion(state.scrollRegion.top, state.scrollRegion.bottom, l, r)
            cursorPosition(1, 1)
        }
    }

    internal fun saveCursor() {
        state.savedCursorRow = state.cursorRow
        state.savedCursorCol = state.cursorCol
        state.savedSgrFg = state.sgr.fg
        state.savedSgrBg = state.sgr.bg
        state.savedSgrUnderline = state.sgr.underlineColor
        state.savedSgrAttrs = state.sgr.attrs
    }

    internal fun restoreCursor() {
        state.cursorRow = state.savedCursorRow.coerceIn(0, state.rows() - 1)
        state.cursorCol = state.savedCursorCol.coerceIn(0, state.cols() - 1)
        state.sgr.fg = state.savedSgrFg
        state.sgr.bg = state.savedSgrBg
        state.sgr.underlineColor = state.savedSgrUnderline
        state.sgr.attrs = state.savedSgrAttrs
    }

    private fun topBoundary(): Int = if (state.modes.originMode) state.scrollRegion.top else 0
    private fun bottomBoundary(): Int = if (state.modes.originMode) state.scrollRegion.bottom else state.rows() - 1
}
