package com.vertex.terminal.data.database.internal.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * An audit record for a package management operation.
 *
 * Every install, remove, upgrade, or purge creates one transaction row.
 * Transactions are immutable once completed; in-progress transactions have
 * [status] = `"running"` and null [completedAtMs].
 *
 * [operation] discriminator values:
 * - `"install"` — first-time installation
 * - `"remove"` — removal keeping config files
 * - `"upgrade"` — upgrade to a newer version
 * - `"purge"` — removal including config files
 *
 * [status] discriminator values:
 * - `"running"` — transaction is in progress
 * - `"success"` — transaction completed successfully
 * - `"failed"` — transaction ended in error
 * - `"cancelled"` — user or system cancelled the transaction
 *
 * [triggeredBy] discriminator values:
 * - `"ui"` — initiated via the package-manager UI
 * - `"cli"` — initiated via a terminal command
 * - `"auto-update"` — initiated by the background updater
 *
 * [packages] is a JSON array of package names involved in this transaction.
 */
@Entity(tableName = "package_transactions")
internal data class PackageTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** "install" | "remove" | "upgrade" | "purge" */
    val operation: String,
    /** JSON array of package names involved. */
    val packages: String,
    /** "ui" | "cli" | "auto-update" */
    val triggeredBy: String,
    val startedAtMs: Long,
    /** Null while the transaction is still running. */
    val completedAtMs: Long?,
    /** "running" | "success" | "failed" | "cancelled" */
    val status: String,
    /** Tail of the transaction log for display in the UI. */
    val logExcerpt: String,
    /** Human-readable error message if status is "failed", otherwise null. */
    val errorMessage: String?,
)
