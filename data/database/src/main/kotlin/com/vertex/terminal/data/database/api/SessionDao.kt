package com.vertex.terminal.data.database.api

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.vertex.terminal.data.database.internal.entity.SessionEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data-access interface for [SessionEntity].
 *
 * All reactive queries return a [Flow] that re-emits whenever the underlying
 * table changes. All mutations are `suspend` functions to enforce callers
 * launch them from a coroutine context.
 */
@Dao
public interface SessionDao {

    // -------------------------------------------------------------------------
    // Reactive queries
    // -------------------------------------------------------------------------

    /**
     * Returns a [Flow] of all sessions ordered by [SessionEntity.lastActiveAtMs]
     * descending (most recently active first).
     */
    @Query("SELECT * FROM sessions ORDER BY lastActiveAtMs DESC")
    public fun flowAll(): Flow<List<SessionEntity>>

    /**
     * Returns a [Flow] of sessions where [SessionEntity.isActive] is `true`,
     * ordered by [SessionEntity.lastActiveAtMs] descending.
     */
    @Query("SELECT * FROM sessions WHERE isActive = 1 ORDER BY lastActiveAtMs DESC")
    public fun flowActive(): Flow<List<SessionEntity>>

    // -------------------------------------------------------------------------
    // One-shot reads
    // -------------------------------------------------------------------------

    /**
     * Returns the session with the given [id], or `null` if no such session exists.
     */
    @Query("SELECT * FROM sessions WHERE id = :id")
    public suspend fun getById(id: Long): SessionEntity?

    // -------------------------------------------------------------------------
    // Mutations
    // -------------------------------------------------------------------------

    /**
     * Inserts a new session row.
     *
     * @return the row ID of the inserted session.
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insert(session: SessionEntity): Long

    /**
     * Updates an existing session row. Identified by [SessionEntity.id].
     */
    @Update
    public suspend fun update(session: SessionEntity)

    /**
     * Deletes the given session row.
     */
    @Delete
    public suspend fun delete(session: SessionEntity)

    /**
     * Deletes the session with the given [id].
     *
     * @return the number of rows deleted (0 if no session with that ID existed).
     */
    @Query("DELETE FROM sessions WHERE id = :id")
    public suspend fun deleteById(id: Long): Int

    /**
     * Updates [SessionEntity.lastActiveAtMs] for the session with the given [id].
     *
     * @param id the session's primary key
     * @param lastActiveAtMs the new last-active epoch-millisecond timestamp
     */
    @Query("UPDATE sessions SET lastActiveAtMs = :lastActiveAtMs WHERE id = :id")
    public suspend fun updateLastActive(id: Long, lastActiveAtMs: Long)

    /**
     * Marks a session as inactive by setting [SessionEntity.isActive] to `false`,
     * [SessionEntity.pid] to -1, and recording the [exitCode] and [lastActiveAtMs].
     *
     * This is a single atomic statement to avoid partial updates on a session
     * that is finishing while another writer updates its activity timestamp.
     *
     * @param id the session's primary key
     * @param exitCode the exit code returned by the shell process
     * @param lastActiveAtMs the epoch-millisecond timestamp at which the session became inactive
     */
    @Query(
        """
        UPDATE sessions
        SET isActive = 0, pid = -1, exitCode = :exitCode, lastActiveAtMs = :lastActiveAtMs
        WHERE id = :id
        """,
    )
    public suspend fun markInactive(id: Long, exitCode: Int, lastActiveAtMs: Long)

    /**
     * Deletes all sessions that are not active and whose
     * [SessionEntity.lastActiveAtMs] is older than [beforeMs].
     *
     * @return the number of rows deleted.
     */
    @Query("DELETE FROM sessions WHERE isActive = 0 AND lastActiveAtMs < :beforeMs")
    public suspend fun deleteInactiveOlderThan(beforeMs: Long): Int
}
