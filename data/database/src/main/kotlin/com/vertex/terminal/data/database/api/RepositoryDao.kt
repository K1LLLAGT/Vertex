package com.vertex.terminal.data.database.api

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.vertex.terminal.data.database.internal.entity.RepositoryEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data-access interface for [RepositoryEntity].
 */
@Dao
public interface RepositoryDao {

    // -------------------------------------------------------------------------
    // Reactive queries
    // -------------------------------------------------------------------------

    /**
     * Returns a [Flow] of all repositories ordered by [RepositoryEntity.priority] ascending
     * (lower number = higher priority appears first).
     */
    @Query("SELECT * FROM repositories ORDER BY priority ASC")
    public fun flowAll(): Flow<List<RepositoryEntity>>

    /**
     * Returns a [Flow] of enabled repositories ordered by priority ascending.
     */
    @Query("SELECT * FROM repositories WHERE isEnabled = 1 ORDER BY priority ASC")
    public fun flowEnabled(): Flow<List<RepositoryEntity>>

    // -------------------------------------------------------------------------
    // One-shot reads
    // -------------------------------------------------------------------------

    /**
     * Returns the repository with the given [id], or `null` if none exists.
     */
    @Query("SELECT * FROM repositories WHERE id = :id")
    public suspend fun getById(id: Long): RepositoryEntity?

    // -------------------------------------------------------------------------
    // Mutations
    // -------------------------------------------------------------------------

    /**
     * Inserts a new repository row.
     *
     * @return the row ID of the inserted repository.
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insert(repository: RepositoryEntity): Long

    /**
     * Updates an existing repository row. Identified by [RepositoryEntity.id].
     */
    @Update
    public suspend fun update(repository: RepositoryEntity)

    /**
     * Deletes the given repository row.
     */
    @Delete
    public suspend fun delete(repository: RepositoryEntity)

    /**
     * Deletes the repository with the given [id].
     *
     * @return the number of rows deleted.
     */
    @Query("DELETE FROM repositories WHERE id = :id")
    public suspend fun deleteById(id: Long): Int

    /**
     * Updates the fetch status and timestamp for the repository with the given [id].
     *
     * @param id the repository's primary key
     * @param lastFetchAtMs epoch-millisecond timestamp of the fetch attempt
     * @param status one of "success" or "failed"
     */
    @Query(
        """
        UPDATE repositories
        SET lastFetchAtMs = :lastFetchAtMs, lastFetchStatus = :status
        WHERE id = :id
        """,
    )
    public suspend fun updateLastFetch(id: Long, lastFetchAtMs: Long, status: String)
}
