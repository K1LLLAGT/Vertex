package com.vertex.terminal.data.database.internal.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * An immutable audit log entry recording a security-relevant or operationally
 * significant action that occurred in the app.
 *
 * [category] discriminator values:
 * - `"security"` — authentication, capability checks, signature failures
 * - `"package"` — package install/remove/upgrade/purge
 * - `"plugin"` — plugin load, unload, capability grant/revoke
 * - `"session"` — terminal session lifecycle
 * - `"settings"` — settings changes
 *
 * [severity] discriminator values:
 * - `"info"` — routine event, no action required
 * - `"warning"` — something unusual happened; may warrant investigation
 * - `"critical"` — security-sensitive event; should be reviewed
 *
 * [actor] is either `"user"`, `"system"`, or the package name of a plugin.
 *
 * [detail] is a JSON object with event-specific key-value pairs.
 */
@Entity(
    tableName = "audit_events",
    indices = [
        Index(value = ["occurredAtMs"]),
        Index(value = ["category"]),
    ],
)
internal data class AuditEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** "security" | "package" | "plugin" | "session" | "settings" */
    val category: String,
    val action: String,
    /** "user" | "system" | plugin package name */
    val actor: String,
    val resourceType: String?,
    val resourceId: String?,
    /** JSON object with event-specific fields. */
    val detail: String,
    /** "info" | "warning" | "critical" */
    val severity: String,
    val occurredAtMs: Long,
)
