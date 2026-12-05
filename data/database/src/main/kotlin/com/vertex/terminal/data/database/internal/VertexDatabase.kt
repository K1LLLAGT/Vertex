package com.vertex.terminal.data.database.internal

import androidx.room.Database
import androidx.room.RoomDatabase
import com.vertex.terminal.data.database.internal.dao.AuditEventDao
import com.vertex.terminal.data.database.internal.dao.CapabilityGrantDao
import com.vertex.terminal.data.database.internal.dao.PackageIndexDao
import com.vertex.terminal.data.database.internal.dao.PackageTransactionDao
import com.vertex.terminal.data.database.internal.dao.PluginDao
import com.vertex.terminal.data.database.internal.dao.ProfileDao
import com.vertex.terminal.data.database.internal.dao.RepositoryDao
import com.vertex.terminal.data.database.internal.dao.SessionDao
import com.vertex.terminal.data.database.internal.entity.AuditEventEntity
import com.vertex.terminal.data.database.internal.entity.CapabilityGrantEntity
import com.vertex.terminal.data.database.internal.entity.PackageIndexEntity
import com.vertex.terminal.data.database.internal.entity.PackageTransactionEntity
import com.vertex.terminal.data.database.internal.entity.PluginEntity
import com.vertex.terminal.data.database.internal.entity.ProfileEntity
import com.vertex.terminal.data.database.internal.entity.ProfileEnvironmentEntity
import com.vertex.terminal.data.database.internal.entity.RepositoryEntity
import com.vertex.terminal.data.database.internal.entity.SessionEntity

/**
 * Vertex's single Room database. Version history and migrations live in [VertexMigrations];
 * every version's schema is exported to `data/database/schemas/` and committed.
 */
@Database(
    entities = [
        ProfileEntity::class,
        ProfileEnvironmentEntity::class,
        SessionEntity::class,
        RepositoryEntity::class,
        PackageIndexEntity::class,
        PackageTransactionEntity::class,
        PluginEntity::class,
        CapabilityGrantEntity::class,
        AuditEventEntity::class,
    ],
    version = VertexDatabase.VERSION,
    exportSchema = true,
)
internal abstract class VertexDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun sessionDao(): SessionDao
    abstract fun repositoryDao(): RepositoryDao
    abstract fun packageIndexDao(): PackageIndexDao
    abstract fun packageTransactionDao(): PackageTransactionDao
    abstract fun pluginDao(): PluginDao
    abstract fun capabilityGrantDao(): CapabilityGrantDao
    abstract fun auditEventDao(): AuditEventDao

    companion object {
        const val VERSION: Int = 1
        const val FILE_NAME: String = "vertex.db"
    }
}
