package com.vertex.terminal.core.api.time

/**
 * Source of wall-clock time, injected wherever Vertex records a timestamp so that time can be
 * controlled in tests.
 */
public fun interface Clock {

    /** Milliseconds since the Unix epoch (UTC). */
    public fun nowEpochMillis(): Long

    public companion object {
        /** The system wall clock. */
        public val System: Clock = Clock { java.lang.System.currentTimeMillis() }
    }
}
