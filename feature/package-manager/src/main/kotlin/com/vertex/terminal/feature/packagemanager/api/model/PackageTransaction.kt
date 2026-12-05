package com.vertex.terminal.feature.packagemanager.api.model

public data class PackageTransaction(
    public val id: Long,
    public val operation: TransactionOperation,
    public val packages: List<String>,
    public val triggeredBy: TransactionTrigger,
    public val startedAtMs: Long,
    public val completedAtMs: Long?,
    public val status: TransactionStatus,
    public val logExcerpt: String,
    public val errorMessage: String?,
)

public enum class TransactionOperation { INSTALL, REMOVE, UPGRADE, PURGE }

public enum class TransactionTrigger { UI, CLI, AUTO_UPDATE }

public enum class TransactionStatus { RUNNING, SUCCESS, FAILED, CANCELLED }
