package com.vertex.terminal.engine.emulator.internal.screen

internal data class ScrollRegion(
    val top: Int,
    val bottom: Int,
    val left: Int = 0,
    val right: Int,
)
