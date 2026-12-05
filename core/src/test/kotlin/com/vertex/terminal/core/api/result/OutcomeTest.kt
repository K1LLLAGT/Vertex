package com.vertex.terminal.core.api.result

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OutcomeTest {

    private val success: Outcome<Int, String> = Outcome.Success(2)
    private val failure: Outcome<Int, String> = Outcome.Failure("broken")

    @Test
    fun valueOrNullReturnsValueOnlyForSuccess() {
        assertEquals(2, success.valueOrNull())
        assertNull(failure.valueOrNull())
    }

    @Test
    fun errorOrNullReturnsErrorOnlyForFailure() {
        assertNull(success.errorOrNull())
        assertEquals("broken", failure.errorOrNull())
    }

    @Test
    fun mapTransformsSuccessAndKeepsFailure() {
        assertEquals(Outcome.Success(4), success.map { it * 2 })
        assertEquals(Outcome.Failure("broken"), failure.map { it * 2 })
    }

    @Test
    fun mapErrorTransformsFailureAndKeepsSuccess() {
        assertEquals(Outcome.Success(2), success.mapError { it.length })
        assertEquals(Outcome.Failure(6), failure.mapError { it.length })
    }

    @Test
    fun flatMapChainsOnlyAfterSuccess() {
        val chained = success.flatMap { value -> if (value > 1) Outcome.Success(value + 1) else Outcome.Failure("small") }
        assertEquals(Outcome.Success(3), chained)

        var invoked = false
        val skipped = failure.flatMap { value ->
            invoked = true
            Outcome.Success(value)
        }
        assertEquals(Outcome.Failure("broken"), skipped)
        assertEquals(false, invoked)
    }

    @Test
    fun getOrElseFallsBackOnFailure() {
        assertEquals(2, success.getOrElse { -1 })
        assertEquals(6, failure.getOrElse { it.length })
    }
}
