package com.vertex.terminal.engine.emulator.internal

import com.vertex.terminal.engine.emulator.api.CursorState
import com.vertex.terminal.engine.emulator.api.RowSnapshot
import com.vertex.terminal.engine.emulator.api.StyleResolver
import com.vertex.terminal.engine.emulator.api.TerminalEmulator
import com.vertex.terminal.engine.emulator.api.TerminalEvent
import com.vertex.terminal.engine.emulator.api.TerminalSnapshot
import com.vertex.terminal.engine.emulator.internal.dispatch.CsiHandler
import com.vertex.terminal.engine.emulator.internal.dispatch.EscHandler
import com.vertex.terminal.engine.emulator.internal.dispatch.OscHandler
import com.vertex.terminal.engine.emulator.internal.dispatch.SgrParser
import com.vertex.terminal.engine.emulator.internal.dispatch.TerminalState
import com.vertex.terminal.engine.emulator.internal.parser.Utf8StreamDecoder
import com.vertex.terminal.engine.emulator.internal.parser.VtParser
import com.vertex.terminal.engine.emulator.internal.parser.VtParserActions
import com.vertex.terminal.engine.emulator.internal.publish.SnapshotPublisher
import com.vertex.terminal.engine.emulator.internal.screen.Cell
import com.vertex.terminal.engine.emulator.internal.screen.ScreenBuffer
import com.vertex.terminal.engine.emulator.internal.screen.ScrollRegion
import com.vertex.terminal.engine.emulator.internal.screen.StyleTable
import com.vertex.terminal.engine.emulator.internal.scroll.ScrollbackRing
import com.vertex.terminal.engine.emulator.internal.unicode.UnicodeWidthTable

public class TerminalEmulatorImpl(
    initialCols: Int,
    initialRows: Int,
    scrollbackLines: Int = 10_000,
    private val responseSink: ((ByteArray) -> Unit)? = null,
) : TerminalEmulator {

    private val mainScreen: ScreenBuffer = ScreenBuffer(initialCols, initialRows)
    private val altScreen: ScreenBuffer = ScreenBuffer(initialCols, initialRows)
    private val scrollback: ScrollbackRing = ScrollbackRing(scrollbackLines)
    private val styleTable: StyleTable = StyleTable()
    private val sgr: SgrParser = SgrParser()

    private val state: TerminalState = TerminalState(mainScreen, altScreen, scrollback, styleTable, sgr)
    private val csiHandler: CsiHandler = CsiHandler(state)
    private val escHandler: EscHandler = EscHandler(state, csiHandler)
    private val oscHandler: OscHandler = OscHandler(state)

    private val decoder: Utf8StreamDecoder = Utf8StreamDecoder()
    private val publisher: SnapshotPublisher = SnapshotPublisher(mainScreen, altScreen, scrollback, styleTable)

    private var pendingWrap: Boolean = false
    private var closed: Boolean = false

    private val parserActions: VtParserActions = object : VtParserActions {
        override fun execute(c: Int) = this@TerminalEmulatorImpl.execute(c)
        override fun print(c: Int) = this@TerminalEmulatorImpl.print(c)
        override fun csiDispatch(params: IntArray, paramCount: Int, intermediates: IntArray, intermediateCount: Int, finalByte: Int) {
            csiHandler.dispatch(params, paramCount, intermediates, intermediateCount, finalByte)
            handleSynchronizedOutputToggle()
        }
        override fun escDispatch(intermediates: IntArray, intermediateCount: Int, finalByte: Int) {
            escHandler.dispatch(intermediates, intermediateCount, finalByte)
        }
        override fun oscStart() = oscHandler.start()
        override fun oscPut(c: Int) = oscHandler.put(c)
        override fun oscEnd() = oscHandler.end()
        override fun dcsHook(params: IntArray, paramCount: Int, intermediates: IntArray, intermediateCount: Int, finalByte: Int) {}
        override fun dcsPut(c: Int) {}
        override fun dcsUnhook() {}
        override fun unhook() {}
    }

    private val parser: VtParser = VtParser(parserActions)

    init {
        state.scrollRegion = ScrollRegion(0, initialRows - 1, 0, initialCols - 1)
        publishSnapshot()
    }

    override val snapshot: TerminalSnapshot get() = publisher.current
    override val styleResolver: StyleResolver get() = styleTable

    override val cols: Int get() = state.cols()
    override val rows: Int get() = state.rows()

    override fun resize(cols: Int, rows: Int) {
        if (cols <= 0 || rows <= 0) return
        val styleId = state.currentStyleId()
        mainScreen.resize(cols, rows, styleId)
        altScreen.resize(cols, rows, styleId)
        state.scrollRegion = ScrollRegion(0, rows - 1, 0, cols - 1)
        state.tabStops.reset(cols)
        state.cursorRow = state.cursorRow.coerceIn(0, rows - 1)
        state.cursorCol = state.cursorCol.coerceIn(0, cols - 1)
        pendingWrap = false
        publishSnapshot()
    }

    override fun processInput(data: ByteArray, offset: Int, length: Int) {
        if (closed) return
        decoder.decode(data, offset, length) { cp -> parser.feed(cp) }
        drainResponses()
        publishSnapshot()
    }

    override fun sendEventListener(listener: (TerminalEvent) -> Unit) {
        state.eventListener = listener
    }

    override fun scrollbackRow(lineFromTop: Int): RowSnapshot? = scrollback.get(lineFromTop)

    override fun close() {
        closed = true
        state.eventListener = null
    }

    private fun execute(c: Int) {
        when (c) {
            0x07 -> state.emit(TerminalEvent.Bell)
            0x08 -> {
                if (state.cursorCol > 0) state.cursorCol--
                pendingWrap = false
            }
            0x09 -> {
                state.cursorCol = state.tabStops.nextTab(state.cursorCol).coerceAtMost(state.cols() - 1)
                pendingWrap = false
            }
            0x0A, 0x0B, 0x0C -> {
                linefeed()
            }
            0x0D -> {
                state.cursorCol = 0
                pendingWrap = false
            }
            else -> {}
        }
    }

    private fun linefeed() {
        val region = state.scrollRegion
        if (state.cursorRow == region.bottom) {
            val screen = state.currentScreen()
            screen.scrollUp(region.top, region.bottom, 1, state.currentStyleId()) { row, wrapped ->
                if (!state.modes.altScreenActive) scrollback.push(row, screen.cols, wrapped)
            }
        } else if (state.cursorRow < state.rows() - 1) {
            state.cursorRow++
        }
        pendingWrap = false
    }

    private fun print(c: Int) {
        val width = UnicodeWidthTable.wcwidth(c)
        val screen = state.currentScreen()
        val styleId = state.currentStyleId()

        if (width == 0) {
            val col = (state.cursorCol - 1).coerceAtLeast(0)
            val existing = screen.getCell(state.cursorRow, col)
            val combined = Cell.pack(c, Cell.WIDTH_COMBINING, Cell.styleId(existing))
            screen.setCell(state.cursorRow, col, combined)
            return
        }

        if (pendingWrap && state.modes.autoWrap) {
            screen.setWrapped(state.cursorRow, true)
            state.cursorCol = 0
            linefeed()
            pendingWrap = false
        }

        val cols = state.cols()
        if (state.cursorCol >= cols) {
            if (state.modes.autoWrap) {
                screen.setWrapped(state.cursorRow, true)
                state.cursorCol = 0
                linefeed()
            } else {
                state.cursorCol = cols - 1
            }
        }

        if (width == 2) {
            if (state.cursorCol >= cols - 1) {
                if (state.modes.autoWrap) {
                    screen.setWrapped(state.cursorRow, true)
                    state.cursorCol = 0
                    linefeed()
                } else {
                    state.cursorCol = cols - 2
                }
            }
            if (state.modes.insertMode) {
                screen.insertChars(state.cursorRow, state.cursorCol, 2, styleId)
            }
            screen.setCell(state.cursorRow, state.cursorCol, Cell.pack(c, Cell.WIDTH_WIDE_LEFT, styleId))
            screen.setCell(state.cursorRow, state.cursorCol + 1, Cell.pack(0, Cell.WIDTH_WIDE_RIGHT, styleId))
            state.cursorCol += 2
            if (state.cursorCol >= cols) {
                state.cursorCol = cols - 1
                pendingWrap = state.modes.autoWrap
            }
        } else {
            if (state.modes.insertMode) {
                screen.insertChars(state.cursorRow, state.cursorCol, 1, styleId)
            }
            screen.setCell(state.cursorRow, state.cursorCol, Cell.pack(c, Cell.WIDTH_NORMAL, styleId))
            state.cursorCol++
            if (state.cursorCol >= cols) {
                state.cursorCol = cols - 1
                pendingWrap = state.modes.autoWrap
            }
        }
    }

    private fun handleSynchronizedOutputToggle() {
        if (state.modes.synchronizedOutput && !publisher.isSynchronized()) {
            publisher.beginSynchronizedOutput()
        } else if (!state.modes.synchronizedOutput && publisher.isSynchronized()) {
            publisher.endSynchronizedOutput(state.eventListener)
        }
    }

    private fun drainResponses() {
        if (responseSink == null) {
            state.pendingResponses.clear()
            return
        }
        while (state.pendingResponses.isNotEmpty()) {
            responseSink.invoke(state.pendingResponses.removeFirst())
        }
    }

    private fun publishSnapshot() {
        publisher.offer(
            cursor = CursorState(state.cursorCol, state.cursorRow, state.currentStyleId(), state.modes.originMode),
            modes = state.modes,
            selectionStart = -1,
            selectionEnd = -1,
        )
    }
}
