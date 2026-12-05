package com.vertex.terminal.engine.emulator.api

public sealed class TerminalEvent {
    public data class TitleChanged(public val title: String) : TerminalEvent()
    public data class IconNameChanged(public val name: String) : TerminalEvent()
    public data object Bell : TerminalEvent()
    public data class CwdChanged(public val uri: String) : TerminalEvent()
    public data class ClipboardWriteRequested(public val data: String) : TerminalEvent()
    public data class HyperlinkActivated(public val uri: String, public val id: String) : TerminalEvent()
    public data class ColorChanged(public val index: Int, public val argb: Int) : TerminalEvent()
    public data class ForegroundColorChanged(public val argb: Int) : TerminalEvent()
    public data class BackgroundColorChanged(public val argb: Int) : TerminalEvent()
    public data class PromptMarkAdded(public val row: Int) : TerminalEvent()
}
