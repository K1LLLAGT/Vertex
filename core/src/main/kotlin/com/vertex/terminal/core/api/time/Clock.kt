package com.vertex.terminal.core.api.time

/**
 * A minimal clock abstraction that returns the current time as epoch milliseconds.
 *
 * Injecting [Clock] instead of calling `System.currentTimeMillis()` directly
 * makes every class that needs the current time fully testable: tests provide
 * a fixed-time or controllable [Clock] implementation.
 *
 * Production binding: `Clock { System.currentTimeMillis() }`
 */
public fun interface Clock {
    /**
     * Returns the current wall-clock time as milliseconds since the Unix epoch
     * (1970-01-01T00:00:00Z). This is the same value as [System.currentTimeMillis].
     */
    public fun nowMillis(): Long
}
