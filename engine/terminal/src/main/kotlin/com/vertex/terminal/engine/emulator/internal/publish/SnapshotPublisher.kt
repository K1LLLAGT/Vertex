package com.vertex.terminal.engine.emulator.internal.publish

import com.vertex.terminal.engine.emulator.api.CursorState
import com.vertex.terminal.engine.emulator.api.RowSnapshot
import com.vertex.terminal.engine.emulator.api.StyleResolver
import com.vertex.terminal.engine.emulator.api.TerminalEvent
import com.vertex.terminal.engine.emulator.api.TerminalModes
import com.vertex.terminal.engine.emulator.api.TerminalSnapshot
import com.vertex.terminal.engine.emulator.internal.screen.ScreenBuffer
import com.vertex.terminal.engine.emulator.internal.scroll.ScrollbackRing
import java.util.concurrent.atomic.AtomicReference

internal class SnapshotPublisher(
    private val mainScreen: ScreenBuffer,
    private val altScreen: ScreenBuffer,
    private val scrollback: ScrollbackRing,
    private val styleResolver: StyleResolver,
) {

    private val currentRef: AtomicReference<TerminalSnapshot> = AtomicReference(
        TerminalSnapshot(
            cols = mainScreen.cols,
            rows = mainScreen.rows,
            cursor = CursorState(0, 0, 0, false),
            scrollbackLines = 0,
            rowSnapshots = Array(mainScreen.rows) { RowSnapshot(LongArray(mainScreen.cols), false) },
            modes = TerminalModes.DEFAULT,
            selectionStart = -1,
            selectionEnd = -1,
            styleResolver = styleResolver,
        )
    )

    private var synchronized: Boolean = false
    private var pendingSnapshot: TerminalSnapshot? = null
    private var deferredEvents: ArrayList<TerminalEvent> = ArrayList()

    internal val current: TerminalSnapshot get() = currentRef.get()

    internal fun offer(cursor: CursorState, modes: TerminalModes, selectionStart: Int, selectionEnd: Int) {
        val screen = if (modes.altScreenActive) altScreen else mainScreen
        val snap = TerminalSnapshot(
            cols = screen.cols,
            rows = screen.rows,
            cursor = cursor,
            scrollbackLines = scrollback.lineCount,
            rowSnapshots = screen.snapshot(),
            modes = modes,
            selectionStart = selectionStart,
            selectionEnd = selectionEnd,
            styleResolver = styleResolver,
        )
        if (synchronized) {
            pendingSnapshot = snap
        } else {
            currentRef.set(snap)
        }
        screen.clearDirty()
    }

    internal fun beginSynchronizedOutput() {
        synchronized = true
    }

    internal fun endSynchronizedOutput(listener: ((TerminalEvent) -> Unit)?) {
        synchronized = false
        pendingSnapshot?.let { currentRef.set(it) }
        pendingSnapshot = null
        if (listener != null) {
            for (e in deferredEvents) listener(e)
        }
        deferredEvents.clear()
    }

    internal fun deferEvent(event: TerminalEvent) {
        deferredEvents.add(event)
    }

    internal fun isSynchronized(): Boolean = synchronized
}
