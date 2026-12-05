package com.vertex.terminal.data.database.api

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vertex.terminal.data.database.internal.entity.PackageTransactionEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data-access interface for [PackageTransactionEntity].
 *
 * Transactions are append-only audit records. They are never updated in bulk;
 * only the [status], [completedAtMs], [logExcerpt], and [errorMessage] fields
 * are mutated via [updateStatus] after the transaction completes.
 */
@Dao
public interface PackageTransactionDao {

    // -------------------------------------------------------------------------
    // Reactive queries
    // -------------------------------------------------------------------------

    /**
     * Returns a [Flow] of the most recent [limit] transactions ordered by
     * [PackageTransactionEntity.startedAtMs] descending.
     */
    @Query(
        "SELECT * FROM package_transactions ORDER BY startedAtMs DESC LIMIT :limit",
    )
    public fun flowRecent(limit: Int): Flow<List<PackageTransactionEntity>>

    // -------------------------------------------------------------------------
    // One-shot reads
    // -------------------------------------------------------------------------

    /**
     * Returns the transaction with the given [id], or `null` if none exists.
     */
    @Query("SELECT * FROM package_transactions WHERE id = :id")
    public suspend fun getById(id: Long): PackageTransactionEntity?

    // -------------------------------------------------------------------------
    // Mutations
    // -------------------------------------------------------------------------

    /**
     * Inserts a new transaction row representing the start of a package operation.
     *
     * @return the row ID of the inserted transaction.
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insert(transaction: PackageTransactionEntity): Long

    /**
     * Updates the terminal state of a transaction after the package operation completes.
     *
     * @param id the transaction's primary key
     * @param status one of "success", "failed", or "cancelled"
     * @param completedAtMs epoch-millisecond timestamp of completion
     * @param logExcerpt tail of the dpkg/apt log for display
     * @param errorMessage human-readable error message if status is "failed", otherwise null
     */
    @Query(
        """
        UPDATE package_transactions
        SET status = :status,
            completedAtMs = :completedAtMs,
            logExcerpt = :logExcerpt,
            errorMessage = :errorMessage
        WHERE id = :id
        """,
    )
    public suspend fun updateStatus(
        id: Long,
        status: String,
        completedAtMs: Long,
        logExcerpt: String,
        errorMessage: String?,
    )

    /**
     * Deletes all transactions whose [PackageTransactionEntity.startedAtMs] is
     * older than [beforeMs]. Useful for pruning the audit log.
     *
     * @return the number of rows deleted.
     */
    @Query("DELETE FROM package_transactions WHERE startedAtMs < :beforeMs")
    public suspend fun deleteOlderThan(beforeMs: Long): Int
}
