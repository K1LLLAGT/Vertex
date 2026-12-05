package com.vertex.terminal.data.database.internal.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.vertex.terminal.data.database.internal.entity.AuditEventEntity
import com.vertex.terminal.data.database.internal.entity.CapabilityGrantEntity
import com.vertex.terminal.data.database.internal.entity.PluginEntity
import kotlinx.coroutines.flow.Flow

@Dao
internal interface PluginDao {

    @Query("SELECT * FROM plugins ORDER BY display_name COLLATE NOCASE")
    fun observeAll(): Flow<List<PluginEntity>>

    @Query("SELECT * FROM plugins WHERE package_name = :packageName")
    suspend fun getByPackageName(packageName: String): PluginEntity?

    @Upsert
    suspend fun upsert(plugin: PluginEntity)

    @Query("DELETE FROM plugins WHERE package_name = :packageName")
    suspend fun delete(packageName: String): Int
}

@Dao
internal interface CapabilityGrantDao {

    @Query("SELECT * FROM capability_grants WHERE plugin_package_name = :packageName ORDER BY capability")
    fun observeForPlugin(packageName: String): Flow<List<CapabilityGrantEntity>>

    @Query("SELECT * FROM capability_grants WHERE plugin_package_name = :packageName ORDER BY capability")
    suspend fun getForPlugin(packageName: String): List<CapabilityGrantEntity>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM capability_grants g
            JOIN plugins p ON p.package_name = g.plugin_package_name
            WHERE g.plugin_package_name = :packageName AND g.capability = :capability AND p.state = :approvedState
        )
        """,
    )
    suspend fun isGrantedToApproved(packageName: String, capability: String, approvedState: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(grant: CapabilityGrantEntity)

    @Query("DELETE FROM capability_grants WHERE plugin_package_name = :packageName AND capability = :capability")
    suspend fun delete(packageName: String, capability: String): Int

    @Query("DELETE FROM capability_grants WHERE plugin_package_name = :packageName")
    suspend fun deleteAllForPlugin(packageName: String): Int
}

@Dao
internal interface AuditEventDao {

    @Query("SELECT * FROM audit_events ORDER BY timestamp DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<AuditEventEntity>>

    @Query("SELECT * FROM audit_events WHERE category = :category ORDER BY timestamp DESC, id DESC LIMIT :limit")
    fun observeRecentInCategory(category: String, limit: Int): Flow<List<AuditEventEntity>>

    @Query("SELECT * FROM audit_events ORDER BY timestamp, id")
    suspend fun getAllOldestFirst(): List<AuditEventEntity>

    @Query("SELECT COUNT(*) FROM audit_events")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(event: AuditEventEntity): Long

    @Query(
        """
        DELETE FROM audit_events WHERE id IN (
            SELECT id FROM audit_events ORDER BY timestamp, id LIMIT :count
        )
        """,
    )
    suspend fun deleteOldest(count: Int)
}
