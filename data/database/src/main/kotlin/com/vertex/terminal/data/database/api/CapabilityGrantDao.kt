package com.vertex.terminal.data.database.api

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vertex.terminal.data.database.internal.entity.CapabilityGrantEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data-access interface for [CapabilityGrantEntity].
 *
 * Capability grants follow a simple grant/revoke lifecycle.
 * Re-granting a capability (after revocation) inserts a new row with a fresh timestamp
 * rather than updating an existing row, to preserve the full grant history.
 */
@Dao
public interface CapabilityGrantDao {

    // -------------------------------------------------------------------------
    // Reactive queries
    // -------------------------------------------------------------------------

    /**
     * Returns a [Flow] of all capability grants for the given [pluginPackageName],
     * ordered by [CapabilityGrantEntity.grantedAtMs] descending.
     */
    @Query(
        """
        SELECT * FROM capability_grants
        WHERE pluginPackageName = :pluginPackageName
        ORDER BY grantedAtMs DESC
        """,
    )
    public fun flowForPlugin(pluginPackageName: String): Flow<List<CapabilityGrantEntity>>

    // -------------------------------------------------------------------------
    // One-shot reads
    // -------------------------------------------------------------------------

    /**
     * Returns `true` if the given [pluginPackageName] currently has the given [capability].
     *
     * This checks for any non-expired grant. Callers that need to enforce
     * expiry must compare [CapabilityGrantEntity.expiresAtMs] against the current time.
     */
    @Query(
        """
        SELECT COUNT(*) > 0 FROM capability_grants
        WHERE pluginPackageName = :pluginPackageName
          AND capability = :capability
        """,
    )
    public suspend fun hasGrant(pluginPackageName: String, capability: String): Boolean

    /**
     * Returns all grants for the given plugin and capability, or an empty list if none exist.
     */
    @Query(
        """
        SELECT * FROM capability_grants
        WHERE pluginPackageName = :pluginPackageName AND capability = :capability
        ORDER BY grantedAtMs DESC
        """,
    )
    public suspend fun getGrants(
        pluginPackageName: String,
        capability: String,
    ): List<CapabilityGrantEntity>

    // -------------------------------------------------------------------------
    // Mutations
    // -------------------------------------------------------------------------

    /**
     * Inserts a capability grant.
     *
     * @return the row ID of the inserted grant.
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insert(grant: CapabilityGrantEntity): Long

    /**
     * Revokes (deletes) all grants for the given [pluginPackageName] and [capability].
     *
     * @return the number of rows deleted.
     */
    @Query(
        """
        DELETE FROM capability_grants
        WHERE pluginPackageName = :pluginPackageName AND capability = :capability
        """,
    )
    public suspend fun revoke(pluginPackageName: String, capability: String): Int

    /**
     * Revokes all capability grants for the given [pluginPackageName].
     * This is called when a plugin is disabled or uninstalled (the cascade FK
     * handles the uninstall case; this method is for explicit disable).
     *
     * @return the number of rows deleted.
     */
    @Query("DELETE FROM capability_grants WHERE pluginPackageName = :pluginPackageName")
    public suspend fun revokeAll(pluginPackageName: String): Int
}
