package com.vertex.terminal.engine.emulator.api

public data class TerminalModes(
    public val originMode: Boolean,
    public val autoWrap: Boolean,
    public val insertMode: Boolean,
    public val reverseVideo: Boolean,
    public val mouseX10: Boolean,
    public val mouseNormal: Boolean,
    public val mouseButton: Boolean,
    public val mouseAnyEvent: Boolean,
    public val mouseSgr: Boolean,
    public val bracketedPaste: Boolean,
    public val focusEvents: Boolean,
    public val synchronizedOutput: Boolean,
    public val altScreenActive: Boolean,
    public val altScreenSaveCursor: Boolean,
    public val cursorVisible: Boolean,
    public val applicationCursorKeys: Boolean,
    public val applicationKeypad: Boolean,
    public val leftRightMarginMode: Boolean,
) {
    public companion object {
        public val DEFAULT: TerminalModes = TerminalModes(
            originMode = false,
            autoWrap = true,
            insertMode = false,
            reverseVideo = false,
            mouseX10 = false,
            mouseNormal = false,
            mouseButton = false,
            mouseAnyEvent = false,
            mouseSgr = false,
            bracketedPaste = false,
            focusEvents = false,
            synchronizedOutput = false,
            altScreenActive = false,
            altScreenSaveCursor = false,
            cursorVisible = true,
            applicationCursorKeys = false,
            applicationKeypad = false,
            leftRightMarginMode = false,
        )
    }
}
