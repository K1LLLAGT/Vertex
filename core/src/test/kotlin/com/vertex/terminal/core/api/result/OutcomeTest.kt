package com.vertex.terminal.core.api.result

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OutcomeTest {

    // -------------------------------------------------------------------------
    // Construction and discrimination
    // -------------------------------------------------------------------------

    @Test
    fun `Success isSuccess returns true`() {
        val outcome: Outcome<Int, VertexError> = Outcome.Success(42)
        assertTrue(outcome.isSuccess)
    }

    @Test
    fun `Success isFailure returns false`() {
        val outcome: Outcome<Int, VertexError> = Outcome.Success(42)
        assertFalse(outcome.isFailure)
    }

    @Test
    fun `Failure isFailure returns true`() {
        val outcome: Outcome<Int, VertexError> = Outcome.Failure(VertexError.Unexpected())
        assertTrue(outcome.isFailure)
    }

    @Test
    fun `Failure isSuccess returns false`() {
        val outcome: Outcome<Int, VertexError> = Outcome.Failure(VertexError.Unexpected())
        assertFalse(outcome.isSuccess)
    }

    // -------------------------------------------------------------------------
    // Value extraction
    // -------------------------------------------------------------------------

    @Test
    fun `getOrNull returns value on Success`() {
        val outcome: Outcome<String, VertexError> = Outcome.Success("hello")
        assertEquals("hello", outcome.getOrNull())
    }

    @Test
    fun `getOrNull returns null on Failure`() {
        val outcome: Outcome<String, VertexError> = Outcome.Failure(VertexError.Unexpected())
        assertNull(outcome.getOrNull())
    }

    @Test
    fun `errorOrNull returns error on Failure`() {
        val error = VertexError.Unexpected(message = "oops")
        val outcome: Outcome<String, VertexError> = Outcome.Failure(error)
        assertEquals(error, outcome.errorOrNull())
    }

    @Test
    fun `errorOrNull returns null on Success`() {
        val outcome: Outcome<String, VertexError> = Outcome.Success("ok")
        assertNull(outcome.errorOrNull())
    }

    // -------------------------------------------------------------------------
    // Transformations
    // -------------------------------------------------------------------------

    @Test
    fun `map transforms Success value`() {
        val outcome: Outcome<Int, VertexError> = Outcome.Success(10)
        val mapped = outcome.map { it * 2 }
        assertEquals(Outcome.Success(20), mapped)
    }

    @Test
    fun `map preserves Failure unchanged`() {
        val error = VertexError.Unexpected()
        val outcome: Outcome<Int, VertexError> = Outcome.Failure(error)
        val mapped = outcome.map { it * 2 }
        assertEquals(Outcome.Failure(error), mapped)
    }

    @Test
    fun `flatMap chains Success`() {
        val outcome: Outcome<Int, VertexError> = Outcome.Success(5)
        val chained = outcome.flatMap { Outcome.Success(it + 3) }
        assertEquals(Outcome.Success(8), chained)
    }

    @Test
    fun `flatMap short-circuits on Failure`() {
        val error = VertexError.Unexpected()
        val outcome: Outcome<Int, VertexError> = Outcome.Failure(error)
        var sideEffectExecuted = false
        val chained = outcome.flatMap {
            sideEffectExecuted = true
            Outcome.Success(it + 3)
        }
        assertFalse(sideEffectExecuted)
        assertEquals(Outcome.Failure(error), chained)
    }

    @Test
    fun `mapError transforms Failure error`() {
        val original = VertexError.Unexpected(message = "original")
        val outcome: Outcome<Int, VertexError> = Outcome.Failure(original)
        val mapped = outcome.mapError { VertexError.Unexpected(message = "remapped") }
        assertEquals("remapped", (mapped as Outcome.Failure).error.message)
    }

    @Test
    fun `getOrElse returns value on Success`() {
        val outcome: Outcome<Int, VertexError> = Outcome.Success(7)
        assertEquals(7, outcome.getOrElse { -1 })
    }

    @Test
    fun `getOrElse returns default on Failure`() {
        val outcome: Outcome<Int, VertexError> = Outcome.Failure(VertexError.Unexpected())
        assertEquals(-1, outcome.getOrElse { -1 })
    }

    // -------------------------------------------------------------------------
    // Side-effect callbacks
    // -------------------------------------------------------------------------

    @Test
    fun `onSuccess executes on Success`() {
        var captured = -1
        Outcome.Success(99).onSuccess { captured = it }
        assertEquals(99, captured)
    }

    @Test
    fun `onSuccess does not execute on Failure`() {
        var executed = false
        Outcome.Failure(VertexError.Unexpected()).onSuccess<Int> { executed = true }
        assertFalse(executed)
    }

    @Test
    fun `onFailure executes on Failure`() {
        var captured: VertexError? = null
        val error = VertexError.Unexpected(message = "fail")
        Outcome.Failure(error).onFailure { captured = it }
        assertEquals(error, captured)
    }

    @Test
    fun `onFailure does not execute on Success`() {
        var executed = false
        Outcome.Success("ok").onFailure { executed = true }
        assertFalse(executed)
    }

    // -------------------------------------------------------------------------
    // Top-level helpers
    // -------------------------------------------------------------------------

    @Test
    fun `runOutcome returns Success for non-throwing block`() {
        val result = runOutcome { 42 }
        assertEquals(Outcome.Success(42), result)
    }

    @Test
    fun `runOutcome wraps exception in Failure`() {
        val exception = RuntimeException("boom")
        val result = runOutcome { throw exception }
        assertTrue(result.isFailure)
        val error = result.errorOrNull() as VertexError.Unexpected
        assertEquals(exception, error.cause)
    }

    @Test
    fun `outcomeSuccess factory creates Success`() {
        assertEquals(Outcome.Success("x"), outcomeSuccess("x"))
    }

    @Test
    fun `outcomeFailure factory creates Failure`() {
        val error = VertexError.Validation(field = "name", message = "required")
        assertEquals(Outcome.Failure(error), outcomeFailure(error))
    }
}
