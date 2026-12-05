package com.vertex.terminal.platform.services.api

import android.content.Context
import android.content.Intent
import com.vertex.terminal.platform.services.internal.TerminalService

/**
 * Public entry point for starting [TerminalService] from outside the `:platform:services` module.
 *
 * [TerminalService] is `internal` to prevent direct instantiation; callers must use this function.
 */
public fun startTerminalService(context: Context) {
    context.startService(Intent(context, TerminalService::class.java))
}
