package com.vertex.terminal.core.api.id

import java.util.UUID

/**
 * Identifies a shell profile (shell, environment and start directory used to open sessions).
 *
 * @property value the canonical lowercase UUID string.
 */
@JvmInline
public value class ProfileId(public val value: String) {
    init {
        requireCanonicalUuid(value, "ProfileId")
    }

    override fun toString(): String = value

    public companion object {
        /** Creates a new random identifier. */
        public fun random(): ProfileId = ProfileId(UUID.randomUUID().toString())
    }
}

/**
 * Identifies a terminal session. Session identifiers survive process death in the session
 * descriptors so the user can reopen a session's profile and directory.
 *
 * @property value the canonical lowercase UUID string.
 */
@JvmInline
public value class SessionId(public val value: String) {
    init {
        requireCanonicalUuid(value, "SessionId")
    }

    override fun toString(): String = value

    public companion object {
        /** Creates a new random identifier. */
        public fun random(): SessionId = SessionId(UUID.randomUUID().toString())
    }
}

private fun requireCanonicalUuid(value: String, typeName: String) {
    val parsed = runCatching { UUID.fromString(value) }.getOrNull()
    require(parsed != null && parsed.toString() == value) {
        "$typeName must be a canonical lowercase UUID, was \"$value\""
    }
}
