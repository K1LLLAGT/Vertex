package com.vertex.terminal.data.database.api.model

/**
 * One entry of the append-only security audit log (docs/architecture/07-security-architecture.md §12).
 *
 * @property action short machine-readable action, for example `capability.grant`.
 * @property subject what the action concerned, for example a plugin package name, or `null`.
 * @property details free-form context, never containing secrets, or `null`.
 */
public data class AuditEventRecord(
    public val id: Long,
    public val timestampEpochMillis: Long,
    public val category: AuditCategory,
    public val action: String,
    public val subject: String?,
    public val outcome: AuditOutcome,
    public val details: String?,
)

/** The fields of an audit event before it is recorded. */
public data class AuditEventDraft(
    public val category: AuditCategory,
    public val action: String,
    public val subject: String?,
    public val outcome: AuditOutcome,
    public val details: String?,
)

/** The area an audit event belongs to. */
public enum class AuditCategory {
    ANDROID_PERMISSION,
    PLUGIN,
    EXTERNAL_COMMAND,
    CLIPBOARD,
    REPOSITORY,
    SECURE_MODE,
    PACKAGE,
}

/** How an audited action ended. */
public enum class AuditOutcome {
    ALLOWED,
    DENIED,
    FAILED,
    INFO,
}
