package com.vertex.terminal.core.api.id

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class IdentifiersTest {

    @Test
    fun randomIdentifiersAreDistinctAndValid() {
        val first = ProfileId.random()
        val second = ProfileId.random()
        assertNotEquals(first, second)
        assertEquals(first, ProfileId(first.value))
    }

    @Test
    fun canonicalUuidIsAccepted() {
        val id = SessionId("123e4567-e89b-12d3-a456-426614174000")
        assertEquals("123e4567-e89b-12d3-a456-426614174000", id.toString())
    }

    @Test
    fun nonUuidIsRejected() {
        assertFailsWith<IllegalArgumentException> { SessionId("session-1") }
    }

    @Test
    fun uppercaseUuidIsRejectedSoIdentifiersCompareConsistently() {
        assertFailsWith<IllegalArgumentException> { ProfileId("123E4567-E89B-12D3-A456-426614174000") }
    }
}
