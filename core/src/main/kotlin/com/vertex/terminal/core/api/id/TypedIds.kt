package com.vertex.terminal.core.api.id

/**
 * Typed value-class wrappers for database primary-key `Long` values.
 *
 * Using inline value classes instead of raw `Long` prevents accidental
 * mix-ups between unrelated IDs at compile time with zero runtime overhead.
 *
 * All IDs are backed by the Room-generated `AUTOINCREMENT` column value.
 * Unperisted / default instances use `0L`.
 */

/** Identifier for a terminal session row in the `sessions` table. */
@JvmInline
public value class SessionId(public val value: Long) {
    override fun toString(): String = "SessionId($value)"
}

/** Identifier for a shell profile row in the `shell_profiles` table. */
@JvmInline
public value class ProfileId(public val value: Long) {
    override fun toString(): String = "ProfileId($value)"
}

/** Identifier for a plugin row in the `plugins` table (backed by package name hash, not auto-increment). */
@JvmInline
public value class PluginId(public val value: Long) {
    override fun toString(): String = "PluginId($value)"
}

/** Identifier for a repository row in the `repositories` table. */
@JvmInline
public value class RepositoryId(public val value: Long) {
    override fun toString(): String = "RepositoryId($value)"
}

/** Identifier for a package transaction row in the `package_transactions` table. */
@JvmInline
public value class PackageTransactionId(public val value: Long) {
    override fun toString(): String = "PackageTransactionId($value)"
}

/** Identifier for an audit event row in the `audit_events` table. */
@JvmInline
public value class AuditEventId(public val value: Long) {
    override fun toString(): String = "AuditEventId($value)"
}
