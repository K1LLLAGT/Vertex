package com.vertex.terminal.data.database.internal.store

import androidx.room.withTransaction
import com.vertex.terminal.core.api.result.Outcome
import com.vertex.terminal.core.api.time.Clock
import com.vertex.terminal.data.database.api.model.PackageIndexEntry
import com.vertex.terminal.data.database.api.model.PackageTransactionRecord
import com.vertex.terminal.data.database.api.model.RepositoryDraft
import com.vertex.terminal.data.database.api.model.RepositoryRecord
import com.vertex.terminal.data.database.api.model.TransactionKind
import com.vertex.terminal.data.database.api.model.TransactionOrigin
import com.vertex.terminal.data.database.api.model.TransactionOutcome
import com.vertex.terminal.data.database.api.store.PackageIndexStore
import com.vertex.terminal.data.database.api.store.PackageTransactionStore
import com.vertex.terminal.data.database.api.store.RepositoryError
import com.vertex.terminal.data.database.api.store.RepositoryStore
import com.vertex.terminal.data.database.internal.VertexDatabase
import com.vertex.terminal.data.database.internal.entity.PackageTransactionEntity
import com.vertex.terminal.data.database.internal.entity.RepositoryEntity
import com.vertex.terminal.data.database.internal.joinToColumn
import com.vertex.terminal.data.database.internal.toEntity
import com.vertex.terminal.data.database.internal.toEntry
import com.vertex.terminal.data.database.internal.toRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.net.URI

internal class RoomRepositoryStore(
    private val database: VertexDatabase,
    private val clock: Clock,
) : RepositoryStore {

    private val dao = database.repositoryDao()

    override fun observeRepositories(): Flow<List<RepositoryRecord>> =
        dao.observeAll().map { repositories -> repositories.map { it.toRecord() } }

    override suspend fun get(id: Long): RepositoryRecord? = dao.getById(id)?.toRecord()

    override suspend fun add(draft: RepositoryDraft): Outcome<RepositoryRecord, RepositoryError> {
        val name = draft.name.trim()
        if (name.isEmpty()) return Outcome.Failure(RepositoryError.NameBlank)
        if (!isHttpsUrl(draft.baseUrl)) return Outcome.Failure(RepositoryError.InsecureOrInvalidUrl(draft.baseUrl))
        if (!isToken(draft.suite) || draft.components.isEmpty() || !draft.components.all(::isToken)) {
            return Outcome.Failure(RepositoryError.InvalidSuiteOrComponents)
        }
        val fingerprint = normalizeFingerprint(draft.signingKeyFingerprint)
            ?: return Outcome.Failure(RepositoryError.InvalidFingerprint(draft.signingKeyFingerprint))
        return database.withTransaction {
            if (dao.findIdByName(name) != null) {
                return@withTransaction Outcome.Failure(RepositoryError.NameInUse(name))
            }
            val id = dao.insert(
                RepositoryEntity(
                    id = 0,
                    name = name,
                    baseUrl = draft.baseUrl.trimEnd('/'),
                    suite = draft.suite,
                    components = draft.components.joinToColumn(),
                    signingKeyFingerprint = fingerprint,
                    enabled = true,
                    priority = draft.priority,
                    builtIn = draft.builtIn,
                    lastFetchedAt = null,
                ),
            )
            Outcome.Success(checkNotNull(dao.getById(id)).toRecord())
        }
    }

    override suspend fun setEnabled(id: Long, enabled: Boolean): Boolean = dao.setEnabled(id, enabled) > 0

    override suspend fun updateSigningKeyFingerprint(id: Long, fingerprint: String): Outcome<Unit, RepositoryError> {
        val normalized = normalizeFingerprint(fingerprint)
            ?: return Outcome.Failure(RepositoryError.InvalidFingerprint(fingerprint))
        return if (dao.setSigningKeyFingerprint(id, normalized) > 0) {
            Outcome.Success(Unit)
        } else {
            Outcome.Failure(RepositoryError.NotFound)
        }
    }

    override suspend fun recordFetched(id: Long): Boolean = dao.setLastFetchedAt(id, clock.nowEpochMillis()) > 0

    override suspend fun delete(id: Long): Outcome<Unit, RepositoryError> = database.withTransaction {
        val existing = dao.getById(id) ?: return@withTransaction Outcome.Failure(RepositoryError.NotFound)
        if (existing.builtIn) return@withTransaction Outcome.Failure(RepositoryError.BuiltInRepository)
        dao.deleteNonBuiltIn(id)
        Outcome.Success(Unit)
    }

    private fun isHttpsUrl(url: String): Boolean {
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        return uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrEmpty() && uri.userInfo == null
    }

    private fun isToken(value: String): Boolean = value.isNotEmpty() && value.none(Char::isWhitespace)

    /** Returns the fingerprint as uppercase hex without spaces, or `null` if it is not a v4 or v5 fingerprint. */
    private fun normalizeFingerprint(raw: String): String? {
        val compact = raw.filterNot(Char::isWhitespace).uppercase()
        val validLength = compact.length == V4_FINGERPRINT_HEX_LENGTH || compact.length == V5_FINGERPRINT_HEX_LENGTH
        return compact.takeIf { validLength && it.all { char -> char in '0'..'9' || char in 'A'..'F' } }
    }

    private companion object {
        const val V4_FINGERPRINT_HEX_LENGTH = 40
        const val V5_FINGERPRINT_HEX_LENGTH = 64
    }
}

internal class RoomPackageIndexStore(
    private val database: VertexDatabase,
) : PackageIndexStore {

    private val dao = database.packageIndexDao()

    override suspend fun replaceForRepository(repositoryId: Long, entries: List<PackageIndexEntry>) {
        require(entries.all { it.repositoryId == repositoryId }) {
            "Every entry must belong to repository $repositoryId"
        }
        database.withTransaction {
            dao.deleteForRepository(repositoryId)
            entries.chunked(INSERT_BATCH_SIZE).forEach { batch -> dao.insertAll(batch.map { it.toEntity() }) }
        }
    }

    override fun search(query: String, limit: Int): Flow<List<PackageIndexEntry>> {
        require(limit > 0) { "limit must be positive, was $limit" }
        return dao.observeSearch(pattern = likePattern(query.trim()), limit = limit)
            .map { entries -> entries.map { it.toEntry() } }
    }

    override fun observeCount(): Flow<Int> = dao.observeCount()

    override suspend fun getByName(name: String): List<PackageIndexEntry> = dao.getByName(name).map { it.toEntry() }

    /** Wraps [query] for a substring `LIKE`, escaping its own wildcards with `\`. */
    private fun likePattern(query: String): String {
        val escaped = buildString(query.length) {
            for (char in query) {
                if (char == '\\' || char == '%' || char == '_') append('\\')
                append(char)
            }
        }
        return "%$escaped%"
    }

    private companion object {
        /** Keeps each insert statement well under SQLite's bound-variable limit. */
        const val INSERT_BATCH_SIZE = 500
    }
}

internal class RoomPackageTransactionStore(
    private val database: VertexDatabase,
    private val clock: Clock,
) : PackageTransactionStore {

    private val dao = database.packageTransactionDao()

    override fun observeRecent(limit: Int): Flow<List<PackageTransactionRecord>> =
        dao.observeRecent(limit).map { transactions -> transactions.map { it.toRecord() } }

    override suspend fun get(id: Long): PackageTransactionRecord? = dao.getById(id)?.toRecord()

    override suspend fun begin(kind: TransactionKind, packages: List<String>, origin: TransactionOrigin): Long {
        require(packages.none { it.isEmpty() || it.any(Char::isWhitespace) }) {
            "Package names must be non-empty and contain no whitespace: $packages"
        }
        return database.withTransaction {
            val id = dao.insert(
                PackageTransactionEntity(
                    id = 0,
                    kind = kind.name,
                    packages = packages.joinToColumn(),
                    origin = origin.name,
                    outcome = TransactionOutcome.RUNNING.name,
                    startedAt = clock.nowEpochMillis(),
                    finishedAt = null,
                    exitCode = null,
                    logExcerpt = null,
                ),
            )
            dao.trimTo(PackageTransactionStore.MAX_HISTORY)
            id
        }
    }

    override suspend fun finish(
        id: Long,
        outcome: TransactionOutcome,
        exitCode: Int?,
        logExcerpt: String?,
    ): Boolean {
        require(outcome != TransactionOutcome.RUNNING) { "A finished operation cannot be RUNNING" }
        return dao.finish(
            id = id,
            outcome = outcome.name,
            finishedAt = clock.nowEpochMillis(),
            exitCode = exitCode,
            logExcerpt = logExcerpt?.takeLast(PackageTransactionStore.MAX_LOG_EXCERPT_CHARS),
        ) > 0
    }

    override suspend fun cancelInterrupted(): Int = dao.cancelRunning(
        running = TransactionOutcome.RUNNING.name,
        cancelled = TransactionOutcome.CANCELLED.name,
        now = clock.nowEpochMillis(),
    )
}
