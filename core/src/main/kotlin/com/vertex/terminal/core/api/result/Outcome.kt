package com.vertex.terminal.core.api.result

/**
 * The result of an operation that can fail in a way the caller is expected to handle.
 *
 * Vertex modules return [Outcome] across module boundaries instead of throwing, so an expected
 * failure (a name already in use, a missing file) is part of the function's type. Exceptions
 * remain for programming errors and unrecoverable conditions.
 *
 * @param T the value produced on success.
 * @param E the error produced on failure.
 */
public sealed interface Outcome<out T, out E> {

    /** The operation succeeded and produced [value]. */
    public data class Success<out T>(public val value: T) : Outcome<T, Nothing>

    /** The operation failed with [error]. */
    public data class Failure<out E>(public val error: E) : Outcome<Nothing, E>
}

/** Returns the success value, or `null` when this is a [Outcome.Failure]. */
public fun <T, E> Outcome<T, E>.valueOrNull(): T? = when (this) {
    is Outcome.Success -> value
    is Outcome.Failure -> null
}

/** Returns the error, or `null` when this is a [Outcome.Success]. */
public fun <T, E> Outcome<T, E>.errorOrNull(): E? = when (this) {
    is Outcome.Success -> null
    is Outcome.Failure -> error
}

/** Transforms the success value with [transform], leaving a failure unchanged. */
public inline fun <T, E, R> Outcome<T, E>.map(transform: (T) -> R): Outcome<R, E> = when (this) {
    is Outcome.Success -> Outcome.Success(transform(value))
    is Outcome.Failure -> this
}

/** Transforms the error with [transform], leaving a success unchanged. */
public inline fun <T, E, F> Outcome<T, E>.mapError(transform: (E) -> F): Outcome<T, F> = when (this) {
    is Outcome.Success -> this
    is Outcome.Failure -> Outcome.Failure(transform(error))
}

/** Chains another operation that runs only when this one succeeded. */
public inline fun <T, E, R> Outcome<T, E>.flatMap(transform: (T) -> Outcome<R, E>): Outcome<R, E> = when (this) {
    is Outcome.Success -> transform(value)
    is Outcome.Failure -> this
}

/** Returns the success value, or the result of [onFailure] applied to the error. */
public inline fun <T, E> Outcome<T, E>.getOrElse(onFailure: (E) -> T): T = when (this) {
    is Outcome.Success -> value
    is Outcome.Failure -> onFailure(error)
}
