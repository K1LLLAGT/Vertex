package com.vertex.terminal.engine.view.internal.input

import android.content.Context
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import kotlin.math.max

internal class GestureHandler(
    context: Context,
    private val view: View,
    private val onScrollback: (deltaRows: Float) -> Unit,
    private val onSelectionStart: (col: Int, row: Int) -> Unit,
    private val onSelectionExtend: (col: Int, row: Int) -> Unit,
    private val onShowKeyboard: () -> Unit,
    private val onFontScale: (scale: Float) -> Unit,
    private val cellSizeProvider: () -> Pair<Float, Float>,
) {

    private val gestureDetector: GestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean = true

        override fun onSingleTapUp(e: MotionEvent): Boolean {
            onShowKeyboard()
            return true
        }

        override fun onScroll(
            e1: MotionEvent?,
            e2: MotionEvent,
            distanceX: Float,
            distanceY: Float,
        ): Boolean {
            val (_, cellHeight) = cellSizeProvider()
            if (cellHeight <= 0f) return false
            onScrollback(distanceY / cellHeight)
            return true
        }

        override fun onLongPress(e: MotionEvent) {
            val (cellWidth, cellHeight) = cellSizeProvider()
            if (cellWidth <= 0f || cellHeight <= 0f) return
            val col = (e.x / cellWidth).toInt()
            val row = (e.y / cellHeight).toInt()
            onSelectionStart(col, row)
        }

        override fun onFling(
            e1: MotionEvent?,
            e2: MotionEvent,
            velocityX: Float,
            velocityY: Float,
        ): Boolean {
            val (_, cellHeight) = cellSizeProvider()
            if (cellHeight <= 0f) return false
            onScrollback(-velocityY / cellHeight / 10f)
            return true
        }
    })

    private val scaleDetector: ScaleGestureDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val scale = max(0.5f, detector.scaleFactor)
            onFontScale(scale)
            return true
        }
    })

    private var trackingSelection: Boolean = false

    internal fun onTouchEvent(event: MotionEvent): Boolean {
        val scaleHandled = scaleDetector.onTouchEvent(event)
        if (scaleDetector.isInProgress) return true
        val gestureHandled = gestureDetector.onTouchEvent(event)

        if (event.action == MotionEvent.ACTION_MOVE && trackingSelection) {
            val (cellWidth, cellHeight) = cellSizeProvider()
            if (cellWidth > 0f && cellHeight > 0f) {
                val col = (event.x / cellWidth).toInt()
                val row = (event.y / cellHeight).toInt()
                onSelectionExtend(col, row)
            }
        }
        if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
            trackingSelection = false
        }
        view.performClick()
        return scaleHandled || gestureHandled
    }

    internal fun beginSelection() {
        trackingSelection = true
    }
}
