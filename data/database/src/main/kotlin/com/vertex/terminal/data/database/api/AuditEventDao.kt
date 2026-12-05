package com.vertex.terminal.data.database.api

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vertex.terminal.data.database.internal.entity.AuditEventEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data-access interface for [AuditEventEntity].
 *
 * Audit events are immutable once written. The table is append-only;
 * rows are only removed via [deleteOlderThan] for log rotation.
 */
@Dao
public interface AuditEventDao {

    // -------------------------------------------------------------------------
    // Reactive queries
    // -------------------------------------------------------------------------

    /**
     * Returns a [Flow] of the [limit] most recent audit events across all categories,
     * ordered by [AuditEventEntity.occurredAtMs] descending.
     */
    @Query(
        "SELECT * FROM audit_events ORDER BY occurredAtMs DESC LIMIT :limit",
    )
    public fun flowRecent(limit: Int): Flow<List<AuditEventEntity>>

    /**
     * Returns a [Flow] of the [limit] most recent audit events filtered to [category],
     * ordered by [AuditEventEntity.occurredAtMs] descending.
     */
    @Query(
        """
        SELECT * FROM audit_events
        WHERE category = :category
        ORDER BY occurredAtMs DESC
        LIMIT :limit
        """,
    )
    public fun flowRecentByCategory(limit: Int, category: String): Flow<List<AuditEventEntity>>

    // -------------------------------------------------------------------------
    // One-shot reads
    // -------------------------------------------------------------------------

    /**
     * Returns the audit event with the given [id], or `null` if none exists.
     */
    @Query("SELECT * FROM audit_events WHERE id = :id")
    public suspend fun getById(id: Long): AuditEventEntity?

    // -------------------------------------------------------------------------
    // Mutations
    // -------------------------------------------------------------------------

    /**
     * Inserts a new audit event.
     *
     * @return the row ID of the inserted event.
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insert(event: AuditEventEntity): Long

    /**
     * Deletes all audit events whose [AuditEventEntity.occurredAtMs] is
     * older than [beforeMs]. Useful for log rotation.
     *
     * @return the number of rows deleted.
     */
    @Query("DELETE FROM audit_events WHERE occurredAtMs < :beforeMs")
    public suspend fun deleteOlderThan(beforeMs: Long): Int
}
