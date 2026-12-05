package com.vertex.terminal.engine.view.api

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Choreographer
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import androidx.core.view.ViewCompat
import com.vertex.terminal.engine.emulator.api.TerminalEmulator
import com.vertex.terminal.engine.emulator.api.TerminalEvent
import com.vertex.terminal.engine.emulator.api.TerminalModes
import com.vertex.terminal.engine.emulator.api.TerminalSnapshot
import com.vertex.terminal.engine.emulator.api.input.KeyboardProtocol
import com.vertex.terminal.engine.view.internal.a11y.RowAccessibilityProvider
import com.vertex.terminal.engine.view.internal.input.GestureHandler
import com.vertex.terminal.engine.view.internal.input.HardwareKeyMapper
import com.vertex.terminal.engine.view.internal.input.VertexInputConnection
import com.vertex.terminal.engine.view.internal.render.RowRenderer
import com.vertex.terminal.engine.view.internal.select.SelectionModel
import android.graphics.Paint
import kotlin.math.max

public class TerminalView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    public var emulator: TerminalEmulator? = null
        set(value) {
            field = value
            if (value != null) {
                value.sendEventListener { event -> onEventReceived?.invoke(event) }
                selectionModel.cols = value.cols
            }
            invalidate()
        }

    public var colors: TerminalColors = TerminalColors.DEFAULT
        set(value) {
            field = value
            renderer.updateColors(value)
            invalidate()
        }

    public var font: TerminalFont = TerminalFont.createDefault(context)
        set(value) {
            field = value
            renderer.updateFont(value)
            recomputeCellMetrics()
            notifyResized()
            invalidate()
        }

    public var keyboardProtocol: KeyboardProtocol = KeyboardProtocol.LEGACY

    public var onSendData: ((ByteArray) -> Unit)? = null
    public var onEventReceived: ((TerminalEvent) -> Unit)? = null
    public var onResized: ((cols: Int, rows: Int) -> Unit)? = null

    public val cellWidth: Float get() = _cellWidth
    public val cellHeight: Float get() = _cellHeight
    public val terminalCols: Int get() = _cols
    public val terminalRows: Int get() = _rows

    private var _cellWidth: Float = 0f
    private var _cellHeight: Float = 0f
    private var _cols: Int = 0
    private var _rows: Int = 0
    private var scrollOffsetRows: Float = 0f
    private var fontScale: Float = 1f

    private val renderer: RowRenderer = RowRenderer(colors, font)
    private val measurePaint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font.typefaceNormal }
    private val selectionModel: SelectionModel = SelectionModel(0)
    private val a11y: RowAccessibilityProvider = RowAccessibilityProvider(this)

    private val gestureHandler: GestureHandler = GestureHandler(
        context = context,
        view = this,
        onScrollback = { delta -> handleScrollback(delta) },
        onSelectionStart = { col, row ->
            selectionModel.start(col, row)
            invalidate()
        },
        onSelectionExtend = { col, row ->
            selectionModel.extend(col, row)
            invalidate()
        },
        onShowKeyboard = { showSoftKeyboard() },
        onFontScale = { s -> handleFontScale(s) },
        cellSizeProvider = { _cellWidth to _cellHeight },
    )

    private var frameScheduled: Boolean = false
    private val frameCallback: Choreographer.FrameCallback = Choreographer.FrameCallback {
        frameScheduled = false
        emulator?.let { emu ->
            val snap = emu.snapshot
            a11y.snapshot = snap
            invalidate()
        }
        if (isAttachedToWindow) scheduleFrame()
    }

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        setWillNotDraw(false)
        ViewCompat.setAccessibilityDelegate(this, a11y)
        recomputeCellMetrics()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        scheduleFrame()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        frameScheduled = false
    }

    private fun scheduleFrame() {
        if (frameScheduled) return
        frameScheduled = true
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        recomputeCellMetrics()
        if (_cellWidth > 0f && _cellHeight > 0f) {
            _cols = max(1, (w / _cellWidth).toInt())
            _rows = max(1, (h / _cellHeight).toInt())
            selectionModel.cols = _cols
            a11y.cellWidth = _cellWidth
            a11y.cellHeight = _cellHeight
            notifyResized()
        }
    }

    private fun notifyResized() {
        emulator?.resize(_cols, _rows)
        onResized?.invoke(_cols, _rows)
    }

    private fun recomputeCellMetrics() {
        measurePaint.typeface = font.typefaceNormal
        measurePaint.textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            font.sizeSp * fontScale,
            resources.displayMetrics,
        )
        renderer.textPaint().textSize = measurePaint.textSize
        _cellWidth = measurePaint.measureText("M")
        val metrics = measurePaint.fontMetrics
        _cellHeight = (metrics.descent - metrics.ascent) * font.lineSpacingMultiplier
    }

    override fun onDraw(canvas: Canvas) {
        val emu = emulator ?: return
        val snap: TerminalSnapshot = emu.snapshot
        renderer.drawSnapshot(canvas, snap, _cellWidth, _cellHeight, scrollOffsetRows)
    }

    override fun onCheckIsTextEditor(): Boolean = true

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection {
        outAttrs.inputType = EditorInfo.TYPE_CLASS_TEXT or EditorInfo.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        outAttrs.imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_FULLSCREEN
        return VertexInputConnection(
            view = this,
            onCommit = { bytes -> onSendData?.invoke(bytes) },
            modesProvider = { emulator?.snapshot?.modes ?: TerminalModes.DEFAULT },
            protocolProvider = { keyboardProtocol },
        )
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (event == null) return super.onKeyDown(keyCode, event)
        val modes = emulator?.snapshot?.modes ?: TerminalModes.DEFAULT
        val bytes = HardwareKeyMapper.map(event, modes, keyboardProtocol) ?: return super.onKeyDown(keyCode, event)
        onSendData?.invoke(bytes)
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean = super.onKeyUp(keyCode, event)

    override fun onTouchEvent(event: MotionEvent): Boolean {
        return gestureHandler.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun showSoftKeyboard() {
        requestFocus()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
        imm.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun handleScrollback(deltaRows: Float) {
        val emu = emulator ?: return
        val maxBack = emu.snapshot.scrollbackLines.toFloat()
        scrollOffsetRows = (scrollOffsetRows + deltaRows).coerceIn(0f, maxBack)
        invalidate()
    }

    private fun handleFontScale(scale: Float) {
        fontScale *= scale
        fontScale = fontScale.coerceIn(0.5f, 3.0f)
        recomputeCellMetrics()
        notifyResized()
        invalidate()
    }

}
