package com.vertex.terminal.data.database.api.store

import com.vertex.terminal.core.api.result.Outcome
import com.vertex.terminal.data.database.api.model.PackageIndexEntry
import com.vertex.terminal.data.database.api.model.PackageTransactionRecord
import com.vertex.terminal.data.database.api.model.RepositoryDraft
import com.vertex.terminal.data.database.api.model.RepositoryRecord
import com.vertex.terminal.data.database.api.model.TransactionKind
import com.vertex.terminal.data.database.api.model.TransactionOrigin
import com.vertex.terminal.data.database.api.model.TransactionOutcome
import kotlinx.coroutines.flow.Flow

/** Configured apt repositories (docs/architecture/06-package-manager-architecture.md §3). */
public interface RepositoryStore {

    /** All repositories by priority then name. */
    public fun observeRepositories(): Flow<List<RepositoryRecord>>

    /** The repository with [id], or `null`. */
    public suspend fun get(id: Long): RepositoryRecord?

    /** Validates and adds a repository. */
    public suspend fun add(draft: RepositoryDraft): Outcome<RepositoryRecord, RepositoryError>

    /** Enables or disables a repository. Returns `false` if it does not exist. */
    public suspend fun setEnabled(id: Long, enabled: Boolean): Boolean

    /**
     * Replaces the pinned signing-key fingerprint. Callers record the change in the audit log,
     * because a key change is security-relevant (docs/architecture/07-security-architecture.md §4).
     */
    public suspend fun updateSigningKeyFingerprint(id: Long, fingerprint: String): Outcome<Unit, RepositoryError>

    /** Records a successful index fetch at the current time. Returns `false` if it does not exist. */
    public suspend fun recordFetched(id: Long): Boolean

    /** Deletes a repository and its cached index. Built-in repositories cannot be deleted. */
    public suspend fun delete(id: Long): Outcome<Unit, RepositoryError>
}

/** Why a repository operation was refused. */
public sealed interface RepositoryError {
    /** No repository has the requested identifier. */
    public data object NotFound : RepositoryError

    /** The name is blank. */
    public data object NameBlank : RepositoryError

    /** Another repository already uses this name (compared case-insensitively). */
    public data class NameInUse(public val name: String) : RepositoryError

    /** The base URL is not an `https://` URL; apt repositories are fetched over HTTPS only. */
    public data class InsecureOrInvalidUrl(public val url: String) : RepositoryError

    /** The suite or a component is blank or contains whitespace. */
    public data object InvalidSuiteOrComponents : RepositoryError

    /** The fingerprint is not 40 or 64 hexadecimal characters. */
    public data class InvalidFingerprint(public val fingerprint: String) : RepositoryError

    /** Built-in repositories cannot be deleted, only disabled. */
    public data object BuiltInRepository : RepositoryError
}

/** The UI's searchable cache of repository package indexes. */
public interface PackageIndexStore {

    /**
     * Replaces the cached index of [repositoryId] with [entries] in one transaction, so readers
     * never see a half-written index. Every entry must belong to [repositoryId].
     */
    public suspend fun replaceForRepository(repositoryId: Long, entries: List<PackageIndexEntry>)

    /**
     * Packages whose name or description contains [query] (case-insensitive), name matches first,
     * at most [limit] results. A blank query matches every package.
     */
    public fun search(query: String, limit: Int): Flow<List<PackageIndexEntry>>

    /** Number of cached packages across all repositories. */
    public fun observeCount(): Flow<Int>

    /** Every cached version of the package [name], one per repository and architecture. */
    public suspend fun getByName(name: String): List<PackageIndexEntry>
}

/** History of package operations. */
public interface PackageTransactionStore {

    /** Most recent operations first, at most [limit]. */
    public fun observeRecent(limit: Int): Flow<List<PackageTransactionRecord>>

    /** The operation with [id], or `null`. */
    public suspend fun get(id: Long): PackageTransactionRecord?

    /**
     * Records the start of an operation in state [TransactionOutcome.RUNNING] and returns its id.
     * History is trimmed to [MAX_HISTORY] entries.
     */
    public suspend fun begin(kind: TransactionKind, packages: List<String>, origin: TransactionOrigin): Long

    /**
     * Records how an operation ended. [outcome] must not be [TransactionOutcome.RUNNING];
     * [logExcerpt] is truncated to its last [MAX_LOG_EXCERPT_CHARS] characters.
     * Returns `false` if the operation does not exist.
     */
    public suspend fun finish(id: Long, outcome: TransactionOutcome, exitCode: Int?, logExcerpt: String?): Boolean

    /**
     * Marks operations still recorded as running as cancelled. Called at process start, when no
     * operation can still be running.
     *
     * @return the number of operations marked.
     */
    public suspend fun cancelInterrupted(): Int

    public companion object {
        /** Number of operations kept in history. */
        public const val MAX_HISTORY: Int = 500

        /** Maximum stored length of an operation's log excerpt. */
        public const val MAX_LOG_EXCERPT_CHARS: Int = 16_384
    }
}
