package com.vertex.terminal.data.database.api

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.vertex.terminal.data.database.internal.convert.Converters
import com.vertex.terminal.data.database.internal.entity.AuditEventEntity
import com.vertex.terminal.data.database.internal.entity.CapabilityGrantEntity
import com.vertex.terminal.data.database.internal.entity.PackageIndexEntryEntity
import com.vertex.terminal.data.database.internal.entity.PackageTransactionEntity
import com.vertex.terminal.data.database.internal.entity.PluginEntity
import com.vertex.terminal.data.database.internal.entity.RepositoryEntity
import com.vertex.terminal.data.database.internal.entity.SessionEntity
import com.vertex.terminal.data.database.internal.entity.ShellProfileEntity

/**
 * Root Room database for Vertex.
 *
 * This class is the single source of truth for all persistent structured data
 * in the application. It is provided as a singleton by [com.vertex.terminal.data.database.di.DatabaseModule].
 *
 * Schema version history:
 * - Version 1 (Phase 3): Initial schema — sessions, shell_profiles, repositories,
 *   package_index, package_transactions, plugins, capability_grants, audit_events.
 *
 * To add a future schema version:
 * 1. Bump [VERSION].
 * 2. Add a migration to [com.vertex.terminal.data.database.internal.migration.Migrations].
 * 3. Add the migration to [com.vertex.terminal.data.database.di.DatabaseModule].
 * 4. Add the new entity/DAO here if applicable.
 * 5. Commit the updated schema JSON from `data/database/schemas/`.
 */
@Database(
    entities = [
        SessionEntity::class,
        ShellProfileEntity::class,
        RepositoryEntity::class,
        PackageIndexEntryEntity::class,
        PackageTransactionEntity::class,
        PluginEntity::class,
        CapabilityGrantEntity::class,
        AuditEventEntity::class,
    ],
    version = VertexDatabase.VERSION,
    exportSchema = true,
    autoMigrations = [], // Explicit migrations only; see Migrations.kt
)
@TypeConverters(Converters::class)
public abstract class VertexDatabase : RoomDatabase() {

    public companion object {
        /** Current schema version. Increment on every schema change. */
        public const val VERSION: Int = 1

        /** File name of the database on disk. */
        public const val DATABASE_NAME: String = "vertex.db"
    }

    public abstract fun sessionDao(): SessionDao

    public abstract fun profileDao(): ProfileDao

    public abstract fun repositoryDao(): RepositoryDao

    public abstract fun packageIndexDao(): PackageIndexDao

    public abstract fun packageTransactionDao(): PackageTransactionDao

    public abstract fun pluginDao(): PluginDao

    public abstract fun capabilityGrantDao(): CapabilityGrantDao

    public abstract fun auditEventDao(): AuditEventDao
}
