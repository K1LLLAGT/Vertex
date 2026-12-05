package com.vertex.terminal.core.api.result

/**
 * A discriminated union representing the result of an operation that can either
 * succeed with a value [T] or fail with a typed error [E].
 *
 * Usage:
 * ```kotlin
 * fun fetchData(): Outcome<Data, VertexError> = …
 *
 * when (val result = fetchData()) {
 *     is Outcome.Success -> render(result.value)
 *     is Outcome.Failure -> showError(result.error)
 * }
 * ```
 *
 * @param T the success value type
 * @param E the failure error type, constrained to [VertexError]
 */
public sealed class Outcome<out T, out E : VertexError> {

    /**
     * Represents a successful outcome containing [value].
     */
    public data class Success<out T>(public val value: T) : Outcome<T, Nothing>()

    /**
     * Represents a failed outcome containing a typed [error].
     */
    public data class Failure<out E : VertexError>(public val error: E) : Outcome<Nothing, E>()

    // -------------------------------------------------------------------------
    // Transformation helpers
    // -------------------------------------------------------------------------

    /**
     * Returns `true` if this is a [Success].
     */
    public val isSuccess: Boolean get() = this is Success

    /**
     * Returns `true` if this is a [Failure].
     */
    public val isFailure: Boolean get() = this is Failure

    /**
     * Returns the [Success.value] or `null` if this is a [Failure].
     */
    public fun getOrNull(): T? = (this as? Success)?.value

    /**
     * Returns the [Failure.error] or `null` if this is a [Success].
     */
    public fun errorOrNull(): @UnsafeVariance E? = (this as? Failure)?.error

    /**
     * Maps the success value with [transform], leaving failures unchanged.
     */
    public inline fun <R> map(transform: (T) -> R): Outcome<R, E> = when (this) {
        is Success -> Success(transform(value))
        is Failure -> this
    }

    /**
     * Maps the failure error with [transform], leaving successes unchanged.
     */
    public inline fun <F : VertexError> mapError(transform: (E) -> F): Outcome<T, F> = when (this) {
        is Success -> this
        is Failure -> Failure(transform(error))
    }

    /**
     * Flat-maps the success value, allowing the [transform] to also fail.
     */
    public inline fun <R> flatMap(transform: (T) -> Outcome<R, @UnsafeVariance E>): Outcome<R, E> =
        when (this) {
            is Success -> transform(value)
            is Failure -> this
        }

    /**
     * Returns the success value, or the result of [default] on failure.
     */
    public inline fun getOrElse(default: (E) -> @UnsafeVariance T): T = when (this) {
        is Success -> value
        is Failure -> default(error)
    }

    /**
     * Executes [action] if this is a [Success].
     */
    public inline fun onSuccess(action: (T) -> Unit): Outcome<T, E> {
        if (this is Success) action(value)
        return this
    }

    /**
     * Executes [action] if this is a [Failure].
     */
    public inline fun onFailure(action: (E) -> Unit): Outcome<T, E> {
        if (this is Failure) action(error)
        return this
    }
}

// -------------------------------------------------------------------------
// Top-level factory functions
// -------------------------------------------------------------------------

/** Creates a [Outcome.Success] wrapping [value]. */
public fun <T> outcomeSuccess(value: T): Outcome<T, Nothing> = Outcome.Success(value)

/** Creates a [Outcome.Failure] wrapping [error]. */
public fun <E : VertexError> outcomeFailure(error: E): Outcome<Nothing, E> = Outcome.Failure(error)

/**
 * Wraps [block] in a try/catch; maps exceptions to [VertexError.Unexpected].
 * Returns [Outcome.Success] on completion, [Outcome.Failure] on exception.
 */
public inline fun <T> runOutcome(block: () -> T): Outcome<T, VertexError.Unexpected> =
    try {
        Outcome.Success(block())
    } catch (e: Exception) {
        Outcome.Failure(VertexError.Unexpected(cause = e))
    }
