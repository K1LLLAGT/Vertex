package com.vertex.terminal.core.api.dispatch

import kotlinx.coroutines.CoroutineDispatcher

/**
 * Abstraction over [CoroutineDispatcher] instances used in Vertex.
 *
 * Injecting this interface instead of referencing [kotlinx.coroutines.Dispatchers]
 * directly makes every coroutine-using class fully testable: tests provide a
 * [TestDispatcherProvider] that uses [kotlinx.coroutines.test.UnconfinedTestDispatcher].
 */
public interface DispatcherProvider {

    /**
     * Dispatcher for I/O-bound work: file reads/writes, database queries,
     * network calls. Backed by [kotlinx.coroutines.Dispatchers.IO] in production.
     */
    public val io: CoroutineDispatcher

    /**
     * Dispatcher for CPU-intensive, non-blocking work: sorting, parsing,
     * JSON serialisation. Backed by [kotlinx.coroutines.Dispatchers.Default]
     * in production.
     */
    public val default: CoroutineDispatcher

    /**
     * Dispatcher for UI thread work: state updates, Compose recomposition.
     * Backed by [kotlinx.coroutines.Dispatchers.Main] in production.
     */
    public val main: CoroutineDispatcher

    /**
     * Dispatcher for emulator/PTY read loops that must run continuously
     * without yielding CPU time-slices unnecessarily.
     * Backed by [kotlinx.coroutines.Dispatchers.IO] with a dedicated thread
     * in production — overridden by tests with an unconfined dispatcher.
     */
    public val emulator: CoroutineDispatcher
}
