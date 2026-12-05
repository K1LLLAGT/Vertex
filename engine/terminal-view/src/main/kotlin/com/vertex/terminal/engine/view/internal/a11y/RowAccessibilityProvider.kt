package com.vertex.terminal.engine.view.internal.a11y

import android.graphics.Rect
import android.os.Bundle
import android.view.View
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.customview.widget.ExploreByTouchHelper
import com.vertex.terminal.engine.emulator.api.TerminalSnapshot

internal class RowAccessibilityProvider(
    private val view: View,
) : ExploreByTouchHelper(view) {

    internal var snapshot: TerminalSnapshot? = null
    internal var cellWidth: Float = 0f
    internal var cellHeight: Float = 0f

    override fun getVirtualViewAt(x: Float, y: Float): Int {
        val snap = snapshot ?: return INVALID_ID
        if (cellHeight <= 0f) return INVALID_ID
        val row = (y / cellHeight).toInt()
        if (row < 0 || row >= snap.rows) return INVALID_ID
        return row
    }

    override fun getVisibleVirtualViews(virtualViewIds: MutableList<Int>) {
        val snap = snapshot ?: return
        for (r in 0 until snap.rows) virtualViewIds.add(r)
    }

    override fun onPopulateNodeForVirtualView(virtualViewId: Int, node: AccessibilityNodeInfoCompat) {
        val snap = snapshot
        if (snap == null || virtualViewId < 0 || virtualViewId >= snap.rows) {
            node.contentDescription = ""
            node.setBoundsInParent(Rect(0, 0, 0, 0))
            return
        }
        val row = snap.rowSnapshots[virtualViewId]
        val sb = StringBuilder(snap.cols)
        val tmp = CharArray(2)
        for (c in 0 until snap.cols) {
            if (row.cellWidthFlag(c) == 2) continue
            val cp = row.cellCodePoint(c)
            if (cp == 0) {
                sb.append(' ')
            } else {
                val n = Character.toChars(cp, tmp, 0)
                sb.appendRange(tmp, 0, n)
            }
        }
        node.contentDescription = sb.toString().trimEnd()
        val top = (virtualViewId * cellHeight).toInt()
        val bottom = ((virtualViewId + 1) * cellHeight).toInt()
        val right = (snap.cols * cellWidth).toInt()
        node.setBoundsInParent(Rect(0, top, right, bottom))
    }

    override fun onPerformActionForVirtualView(virtualViewId: Int, action: Int, arguments: Bundle?): Boolean {
        return false
    }
}
