package com.vertex.terminal.data.database.api

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.vertex.terminal.data.database.internal.entity.ShellProfileEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data-access interface for [ShellProfileEntity].
 *
 * All reactive queries return a [Flow] that re-emits whenever the underlying
 * table changes. All mutations are `suspend` functions.
 *
 * The [setDefault] operation is wrapped in a [Transaction] because it must
 * atomically clear the previous default and set the new one.
 */
@Dao
public interface ProfileDao {

    // -------------------------------------------------------------------------
    // Reactive queries
    // -------------------------------------------------------------------------

    /**
     * Returns a [Flow] of all shell profiles ordered by name ascending.
     */
    @Query("SELECT * FROM shell_profiles ORDER BY name ASC")
    public fun flowAll(): Flow<List<ShellProfileEntity>>

    // -------------------------------------------------------------------------
    // One-shot reads
    // -------------------------------------------------------------------------

    /**
     * Returns the profile with the given [id], or `null` if none exists.
     */
    @Query("SELECT * FROM shell_profiles WHERE id = :id")
    public suspend fun getById(id: Long): ShellProfileEntity?

    /**
     * Returns the profile flagged as default, or `null` if no default is set.
     * There should always be exactly one default after initial setup.
     */
    @Query("SELECT * FROM shell_profiles WHERE isDefault = 1 LIMIT 1")
    public suspend fun getDefault(): ShellProfileEntity?

    // -------------------------------------------------------------------------
    // Mutations
    // -------------------------------------------------------------------------

    /**
     * Inserts a new profile row.
     *
     * @return the row ID of the inserted profile.
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insert(profile: ShellProfileEntity): Long

    /**
     * Updates an existing profile row. Identified by [ShellProfileEntity.id].
     */
    @Update
    public suspend fun update(profile: ShellProfileEntity)

    /**
     * Deletes the given profile row.
     */
    @Delete
    public suspend fun delete(profile: ShellProfileEntity)

    /**
     * Deletes the profile with the given [id].
     *
     * @return the number of rows deleted.
     */
    @Query("DELETE FROM shell_profiles WHERE id = :id")
    public suspend fun deleteById(id: Long): Int

    /**
     * Atomically sets the profile with [id] as the default and clears the
     * [ShellProfileEntity.isDefault] flag on every other profile.
     *
     * Both operations run in a single transaction to maintain the invariant
     * that exactly one profile is marked as default at any given time.
     */
    @Transaction
    public suspend fun setDefault(id: Long) {
        clearDefault()
        markDefault(id)
    }

    @Query("UPDATE shell_profiles SET isDefault = 0")
    public suspend fun clearDefault()

    @Query("UPDATE shell_profiles SET isDefault = 1 WHERE id = :id")
    public suspend fun markDefault(id: Long)
}
