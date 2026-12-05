package com.vertex.terminal.engine.emulator.internal.dispatch

import com.vertex.terminal.engine.emulator.api.TerminalModes
import com.vertex.terminal.engine.emulator.internal.screen.ScrollRegion
import com.vertex.terminal.engine.emulator.internal.screen.TabStops

internal class EscHandler(private val state: TerminalState, private val csiHandler: CsiHandler) {

    internal fun dispatch(intermediates: IntArray, intermediateCount: Int, finalByte: Int) {
        if (intermediateCount > 0) return
        when (finalByte) {
            '7'.code -> csiHandler.saveCursor()
            '8'.code -> csiHandler.restoreCursor()
            'D'.code -> indexDown()
            'E'.code -> nextLine()
            'H'.code -> state.tabStops.setTabStop(state.cursorCol)
            'M'.code -> reverseIndex()
            'c'.code -> reset()
            '='.code -> state.modes = state.modes.copy(applicationKeypad = true)
            '>'.code -> state.modes = state.modes.copy(applicationKeypad = false)
        }
    }

    private fun indexDown() {
        val region = state.scrollRegion
        if (state.cursorRow == region.bottom) {
            val screen = state.currentScreen()
            screen.scrollUp(region.top, region.bottom, 1, state.currentStyleId()) { row, wrapped ->
                if (!state.modes.altScreenActive) state.scrollback.push(row, screen.cols, wrapped)
            }
        } else {
            state.cursorRow = (state.cursorRow + 1).coerceAtMost(state.rows() - 1)
        }
    }

    private fun nextLine() {
        indexDown()
        state.cursorCol = 0
    }

    private fun reverseIndex() {
        val region = state.scrollRegion
        if (state.cursorRow == region.top) {
            state.currentScreen().scrollDown(region.top, region.bottom, 1, state.currentStyleId())
        } else {
            state.cursorRow = (state.cursorRow - 1).coerceAtLeast(0)
        }
    }

    private fun reset() {
        state.cursorRow = 0
        state.cursorCol = 0
        state.sgr.reset()
        state.modes = TerminalModes.DEFAULT
        state.scrollRegion = ScrollRegion(0, state.rows() - 1, 0, state.cols() - 1)
        state.tabStops = TabStops(state.cols())
        state.currentHyperlinkUri = null
        state.currentHyperlinkId = ""
        val styleId = state.currentStyleId()
        state.mainScreen.eraseScreen(0, state.mainScreen.rows - 1, styleId)
        state.altScreen.eraseScreen(0, state.altScreen.rows - 1, styleId)
    }
}
