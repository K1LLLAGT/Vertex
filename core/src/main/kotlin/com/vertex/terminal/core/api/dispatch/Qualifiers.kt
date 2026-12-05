package com.vertex.terminal.core.api.dispatch

import javax.inject.Qualifier

/**
 * Hilt qualifier for the I/O [kotlinx.coroutines.CoroutineDispatcher].
 *
 * Inject via:
 * ```kotlin
 * @Inject constructor(@IoDispatcher private val dispatcher: CoroutineDispatcher)
 * ```
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class IoDispatcher

/**
 * Hilt qualifier for the Default (CPU) [kotlinx.coroutines.CoroutineDispatcher].
 *
 * Inject via:
 * ```kotlin
 * @Inject constructor(@DefaultDispatcher private val dispatcher: CoroutineDispatcher)
 * ```
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class DefaultDispatcher

/**
 * Hilt qualifier for the Main-thread [kotlinx.coroutines.CoroutineDispatcher].
 *
 * Inject via:
 * ```kotlin
 * @Inject constructor(@MainDispatcher private val dispatcher: CoroutineDispatcher)
 * ```
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class MainDispatcher

/**
 * Hilt qualifier for the emulator read-loop [kotlinx.coroutines.CoroutineDispatcher].
 *
 * Inject via:
 * ```kotlin
 * @Inject constructor(@EmulatorDispatcher private val dispatcher: CoroutineDispatcher)
 * ```
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class EmulatorDispatcher
