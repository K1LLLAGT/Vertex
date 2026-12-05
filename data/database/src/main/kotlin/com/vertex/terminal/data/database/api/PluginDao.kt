package com.vertex.terminal.data.database.api

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.vertex.terminal.data.database.internal.entity.PluginEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data-access interface for [PluginEntity].
 *
 * Plugin rows use [PluginEntity.packageName] as the primary key (not an
 * auto-generated Long) so insert-on-upgrade is handled with [OnConflictStrategy.REPLACE].
 */
@Dao
public interface PluginDao {

    // -------------------------------------------------------------------------
    // Reactive queries
    // -------------------------------------------------------------------------

    /**
     * Returns a [Flow] of all installed plugins ordered by display name ascending.
     */
    @Query("SELECT * FROM plugins ORDER BY displayName ASC")
    public fun flowAll(): Flow<List<PluginEntity>>

    /**
     * Returns a [Flow] of enabled plugins ordered by display name ascending.
     */
    @Query("SELECT * FROM plugins WHERE isEnabled = 1 ORDER BY displayName ASC")
    public fun flowEnabled(): Flow<List<PluginEntity>>

    // -------------------------------------------------------------------------
    // One-shot reads
    // -------------------------------------------------------------------------

    /**
     * Returns the plugin with the given [packageName], or `null` if no such plugin is installed.
     */
    @Query("SELECT * FROM plugins WHERE packageName = :packageName")
    public suspend fun getByPackageName(packageName: String): PluginEntity?

    // -------------------------------------------------------------------------
    // Mutations
    // -------------------------------------------------------------------------

    /**
     * Inserts a plugin row. If a row with the same [PluginEntity.packageName] already
     * exists (upgrade scenario) the existing row is replaced.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insert(plugin: PluginEntity)

    /**
     * Updates an existing plugin row. Identified by [PluginEntity.packageName].
     */
    @Update
    public suspend fun update(plugin: PluginEntity)

    /**
     * Deletes the given plugin row and all associated capability grants
     * (cascaded via foreign key).
     */
    @Delete
    public suspend fun delete(plugin: PluginEntity)

    /**
     * Deletes the plugin with the given [packageName].
     *
     * @return the number of rows deleted (0 or 1).
     */
    @Query("DELETE FROM plugins WHERE packageName = :packageName")
    public suspend fun deleteByPackageName(packageName: String): Int

    /**
     * Toggles the [PluginEntity.isEnabled] flag for a plugin.
     *
     * @param packageName the plugin's package name
     * @param enabled the new enabled state
     */
    @Query("UPDATE plugins SET isEnabled = :enabled WHERE packageName = :packageName")
    public suspend fun setEnabled(packageName: String, enabled: Boolean)
}
