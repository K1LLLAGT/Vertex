package com.vertex.terminal.data.database.api.model

/**
 * The history entry of one package operation started from the UI, the CLI bridge or the
 * update checker.
 *
 * @property packages package names the operation acted on; empty for index updates and repairs.
 * @property finishedAtEpochMillis completion time, or `null` while [outcome] is
 *   [TransactionOutcome.RUNNING].
 * @property logExcerpt the tail of apt's output, kept for diagnosis.
 */
public data class PackageTransactionRecord(
    public val id: Long,
    public val kind: TransactionKind,
    public val packages: List<String>,
    public val origin: TransactionOrigin,
    public val outcome: TransactionOutcome,
    public val startedAtEpochMillis: Long,
    public val finishedAtEpochMillis: Long?,
    public val exitCode: Int?,
    public val logExcerpt: String?,
)

/** What a package operation did. */
public enum class TransactionKind {
    INSTALL,
    REMOVE,
    UPGRADE,
    UPDATE_INDEX,
    REPAIR,
    RESET,
}

/** Where a package operation was started. */
public enum class TransactionOrigin {
    UI,
    CLI_BRIDGE,
    UPDATE_CHECK,
}

/** The state or result of a package operation. */
public enum class TransactionOutcome {
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLED,
}
