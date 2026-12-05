package com.vertex.terminal.engine.emulator.internal.dispatch

import com.vertex.terminal.engine.emulator.api.TerminalEvent
import com.vertex.terminal.engine.emulator.api.TerminalModes
import com.vertex.terminal.engine.emulator.internal.screen.ScreenBuffer
import com.vertex.terminal.engine.emulator.internal.screen.ScrollRegion
import com.vertex.terminal.engine.emulator.internal.screen.StyleTable
import com.vertex.terminal.engine.emulator.internal.screen.TabStops
import com.vertex.terminal.engine.emulator.internal.scroll.ScrollbackRing

internal class TerminalState(
    internal val mainScreen: ScreenBuffer,
    internal val altScreen: ScreenBuffer,
    internal val scrollback: ScrollbackRing,
    internal val styleTable: StyleTable,
    internal val sgr: SgrParser,
) {
    internal var cursorRow: Int = 0
    internal var cursorCol: Int = 0
    internal var savedCursorRow: Int = 0
    internal var savedCursorCol: Int = 0
    internal var savedSgrFg: Int = SgrParser.COLOR_DEFAULT
    internal var savedSgrBg: Int = SgrParser.COLOR_DEFAULT
    internal var savedSgrUnderline: Int = SgrParser.COLOR_DEFAULT
    internal var savedSgrAttrs: Int = 0

    internal var modes: TerminalModes = TerminalModes.DEFAULT
    internal var scrollRegion: ScrollRegion = ScrollRegion(0, mainScreen.rows - 1, 0, mainScreen.cols - 1)
    internal var tabStops: TabStops = TabStops(mainScreen.cols)

    internal var pendingResponses: ArrayDeque<ByteArray> = ArrayDeque()
    internal var eventListener: ((TerminalEvent) -> Unit)? = null

    internal var currentHyperlinkUri: String? = null
    internal var currentHyperlinkId: String = ""

    internal fun currentScreen(): ScreenBuffer = if (modes.altScreenActive) altScreen else mainScreen

    internal fun cols(): Int = currentScreen().cols
    internal fun rows(): Int = currentScreen().rows

    internal fun emit(event: TerminalEvent) {
        eventListener?.invoke(event)
    }

    internal fun queueResponse(bytes: ByteArray) {
        pendingResponses.addLast(bytes)
    }

    internal fun currentStyleId(): Int {
        return styleTable.intern(sgr.fg, sgr.bg, sgr.underlineColor, sgr.attrs)
    }
}
