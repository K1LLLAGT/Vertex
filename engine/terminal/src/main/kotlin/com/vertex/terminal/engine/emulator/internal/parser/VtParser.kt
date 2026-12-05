package com.vertex.terminal.engine.emulator.internal.parser

internal interface VtParserActions {
    fun execute(c: Int)
    fun print(c: Int)
    fun csiDispatch(params: IntArray, paramCount: Int, intermediates: IntArray, intermediateCount: Int, finalByte: Int)
    fun escDispatch(intermediates: IntArray, intermediateCount: Int, finalByte: Int)
    fun oscStart()
    fun oscPut(c: Int)
    fun oscEnd()
    fun dcsHook(params: IntArray, paramCount: Int, intermediates: IntArray, intermediateCount: Int, finalByte: Int)
    fun dcsPut(c: Int)
    fun dcsUnhook()
    fun unhook()
}

internal class VtParser(private val actions: VtParserActions) {

    internal enum class State {
        GROUND,
        ESCAPE,
        ESCAPE_INTERMEDIATE,
        CSI_ENTRY,
        CSI_PARAM,
        CSI_INTERMEDIATE,
        CSI_IGNORE,
        DCS_ENTRY,
        DCS_PARAM,
        DCS_INTERMEDIATE,
        DCS_PASSTHROUGH,
        DCS_IGNORE,
        OSC_STRING,
        SOS_PM_APC_STRING,
    }

    private var state: State = State.GROUND
    private val params: IntArray = IntArray(MAX_PARAMS)
    private var paramCount: Int = 0
    private var currentParam: Int = -1
    private val intermediates: IntArray = IntArray(MAX_INTERMEDIATES)
    private var intermediateCount: Int = 0
    private var dcsFinal: Int = 0
    private var ignoreFlag: Boolean = false

    internal fun reset() {
        state = State.GROUND
        clearParams()
        intermediateCount = 0
        ignoreFlag = false
    }

    internal fun feed(codePoint: Int) {
        if (codePoint == 0x1B) {
            when (state) {
                State.OSC_STRING -> actions.oscEnd()
                State.DCS_PASSTHROUGH -> actions.dcsUnhook()
                else -> {}
            }
            enterEscape()
            return
        }
        if (codePoint == 0x18 || codePoint == 0x1A) {
            when (state) {
                State.OSC_STRING -> actions.oscEnd()
                State.DCS_PASSTHROUGH -> actions.dcsUnhook()
                else -> {}
            }
            state = State.GROUND
            return
        }

        when (state) {
            State.GROUND -> groundTransition(codePoint)
            State.ESCAPE -> escapeTransition(codePoint)
            State.ESCAPE_INTERMEDIATE -> escapeIntermediateTransition(codePoint)
            State.CSI_ENTRY -> csiEntryTransition(codePoint)
            State.CSI_PARAM -> csiParamTransition(codePoint)
            State.CSI_INTERMEDIATE -> csiIntermediateTransition(codePoint)
            State.CSI_IGNORE -> csiIgnoreTransition(codePoint)
            State.DCS_ENTRY -> dcsEntryTransition(codePoint)
            State.DCS_PARAM -> dcsParamTransition(codePoint)
            State.DCS_INTERMEDIATE -> dcsIntermediateTransition(codePoint)
            State.DCS_PASSTHROUGH -> dcsPassthroughTransition(codePoint)
            State.DCS_IGNORE -> dcsIgnoreTransition(codePoint)
            State.OSC_STRING -> oscTransition(codePoint)
            State.SOS_PM_APC_STRING -> sosPmApcTransition(codePoint)
        }
    }

    private fun groundTransition(c: Int) {
        when {
            c < 0x20 -> actions.execute(c)
            c == 0x7F -> {}
            else -> actions.print(c)
        }
    }

    private fun escapeTransition(c: Int) {
        when {
            c < 0x20 -> actions.execute(c)
            c in 0x20..0x2F -> {
                collectIntermediate(c)
                state = State.ESCAPE_INTERMEDIATE
            }
            c == 0x5B -> {
                clearParams()
                intermediateCount = 0
                ignoreFlag = false
                state = State.CSI_ENTRY
            }
            c == 0x5D -> {
                actions.oscStart()
                state = State.OSC_STRING
            }
            c == 0x50 -> {
                clearParams()
                intermediateCount = 0
                ignoreFlag = false
                state = State.DCS_ENTRY
            }
            c == 0x58 || c == 0x5E || c == 0x5F -> {
                state = State.SOS_PM_APC_STRING
            }
            c == 0x7F -> {}
            else -> {
                actions.escDispatch(intermediates, intermediateCount, c)
                state = State.GROUND
            }
        }
    }

    private fun escapeIntermediateTransition(c: Int) {
        when {
            c < 0x20 -> actions.execute(c)
            c in 0x20..0x2F -> collectIntermediate(c)
            c == 0x7F -> {}
            else -> {
                actions.escDispatch(intermediates, intermediateCount, c)
                state = State.GROUND
            }
        }
    }

    private fun csiEntryTransition(c: Int) {
        when {
            c < 0x20 -> actions.execute(c)
            c in 0x30..0x39 -> {
                startParam()
                appendParamDigit(c)
                state = State.CSI_PARAM
            }
            c == 0x3B || c == 0x3A -> {
                startParam()
                state = State.CSI_PARAM
            }
            c in 0x3C..0x3F -> {
                collectIntermediate(c)
                state = State.CSI_PARAM
            }
            c in 0x20..0x2F -> {
                collectIntermediate(c)
                state = State.CSI_INTERMEDIATE
            }
            c in 0x40..0x7E -> {
                dispatchCsi(c)
                state = State.GROUND
            }
            c == 0x7F -> {}
            else -> state = State.CSI_IGNORE
        }
    }

    private fun csiParamTransition(c: Int) {
        when {
            c < 0x20 -> actions.execute(c)
            c in 0x30..0x39 -> appendParamDigit(c)
            c == 0x3B -> startParam()
            c == 0x3A -> startParam()
            c in 0x20..0x2F -> {
                collectIntermediate(c)
                state = State.CSI_INTERMEDIATE
            }
            c in 0x3C..0x3F -> {
                ignoreFlag = true
            }
            c in 0x40..0x7E -> {
                finalizeCurrentParam()
                dispatchCsi(c)
                state = State.GROUND
            }
            c == 0x7F -> {}
            else -> state = State.CSI_IGNORE
        }
    }

    private fun csiIntermediateTransition(c: Int) {
        when {
            c < 0x20 -> actions.execute(c)
            c in 0x20..0x2F -> collectIntermediate(c)
            c in 0x30..0x3F -> state = State.CSI_IGNORE
            c in 0x40..0x7E -> {
                finalizeCurrentParam()
                dispatchCsi(c)
                state = State.GROUND
            }
            c == 0x7F -> {}
        }
    }

    private fun csiIgnoreTransition(c: Int) {
        when {
            c < 0x20 -> actions.execute(c)
            c in 0x40..0x7E -> state = State.GROUND
            c == 0x7F -> {}
        }
    }

    private fun dcsEntryTransition(c: Int) {
        when {
            c in 0x30..0x39 -> {
                startParam()
                appendParamDigit(c)
                state = State.DCS_PARAM
            }
            c == 0x3B || c == 0x3A -> {
                startParam()
                state = State.DCS_PARAM
            }
            c in 0x3C..0x3F -> {
                collectIntermediate(c)
                state = State.DCS_PARAM
            }
            c in 0x20..0x2F -> {
                collectIntermediate(c)
                state = State.DCS_INTERMEDIATE
            }
            c in 0x40..0x7E -> {
                dcsFinal = c
                actions.dcsHook(params, paramCount, intermediates, intermediateCount, c)
                state = State.DCS_PASSTHROUGH
            }
            c == 0x7F -> {}
            else -> state = State.DCS_IGNORE
        }
    }

    private fun dcsParamTransition(c: Int) {
        when {
            c in 0x30..0x39 -> appendParamDigit(c)
            c == 0x3B -> startParam()
            c == 0x3A -> startParam()
            c in 0x20..0x2F -> {
                collectIntermediate(c)
                state = State.DCS_INTERMEDIATE
            }
            c in 0x3C..0x3F -> state = State.DCS_IGNORE
            c in 0x40..0x7E -> {
                finalizeCurrentParam()
                dcsFinal = c
                actions.dcsHook(params, paramCount, intermediates, intermediateCount, c)
                state = State.DCS_PASSTHROUGH
            }
            c == 0x7F -> {}
            else -> state = State.DCS_IGNORE
        }
    }

    private fun dcsIntermediateTransition(c: Int) {
        when {
            c in 0x20..0x2F -> collectIntermediate(c)
            c in 0x30..0x3F -> state = State.DCS_IGNORE
            c in 0x40..0x7E -> {
                finalizeCurrentParam()
                dcsFinal = c
                actions.dcsHook(params, paramCount, intermediates, intermediateCount, c)
                state = State.DCS_PASSTHROUGH
            }
            c == 0x7F -> {}
        }
    }

    private fun dcsPassthroughTransition(c: Int) {
        if (c == 0x9C) {
            actions.dcsUnhook()
            state = State.GROUND
            return
        }
        actions.dcsPut(c)
    }

    private fun dcsIgnoreTransition(c: Int) {
        if (c == 0x9C) state = State.GROUND
    }

    private fun oscTransition(c: Int) {
        when (c) {
            0x07, 0x9C -> {
                actions.oscEnd()
                state = State.GROUND
            }
            else -> if (c >= 0x20) actions.oscPut(c)
        }
    }

    private fun sosPmApcTransition(c: Int) {
        if (c == 0x9C) state = State.GROUND
    }

    private fun enterEscape() {
        clearParams()
        intermediateCount = 0
        ignoreFlag = false
        state = State.ESCAPE
    }

    private fun clearParams() {
        paramCount = 0
        currentParam = -1
    }

    private fun startParam() {
        if (currentParam >= 0) {
            if (paramCount < MAX_PARAMS) {
                params[paramCount] = currentParam
                paramCount++
            }
        } else if (paramCount < MAX_PARAMS) {
            params[paramCount] = 0
            paramCount++
        }
        currentParam = -1
    }

    private fun appendParamDigit(c: Int) {
        val digit = c - '0'.code
        if (currentParam < 0) currentParam = 0
        if (currentParam < 65535) currentParam = currentParam * 10 + digit
    }

    private fun finalizeCurrentParam() {
        if (currentParam >= 0 && paramCount < MAX_PARAMS) {
            params[paramCount] = currentParam
            paramCount++
            currentParam = -1
        } else if (paramCount == 0) {
            params[0] = 0
            paramCount = 1
        }
    }

    private fun collectIntermediate(c: Int) {
        if (intermediateCount < MAX_INTERMEDIATES) {
            intermediates[intermediateCount] = c
            intermediateCount++
        } else {
            ignoreFlag = true
        }
    }

    private fun dispatchCsi(finalByte: Int) {
        if (!ignoreFlag) {
            actions.csiDispatch(params, paramCount, intermediates, intermediateCount, finalByte)
        }
    }

    private companion object {
        private const val MAX_PARAMS: Int = 32
        private const val MAX_INTERMEDIATES: Int = 4
    }
}
