package com.vertex.terminal.data.database.di

import android.content.Context
import androidx.room.Room
import com.vertex.terminal.data.database.api.AuditEventDao
import com.vertex.terminal.data.database.api.CapabilityGrantDao
import com.vertex.terminal.data.database.api.PackageIndexDao
import com.vertex.terminal.data.database.api.PackageTransactionDao
import com.vertex.terminal.data.database.api.PluginDao
import com.vertex.terminal.data.database.api.ProfileDao
import com.vertex.terminal.data.database.api.RepositoryDao
import com.vertex.terminal.data.database.api.SessionDao
import com.vertex.terminal.data.database.api.VertexDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module that provides the [VertexDatabase] singleton and all DAO instances.
 *
 * The database is opened lazily on first access. In debug builds, destructive
 * migration is allowed as a fallback to ease development iteration; in release
 * builds, the database will throw if no migration covers the version delta.
 *
 * Production note: `fallbackToDestructiveMigration()` is intentionally
 * debug-only. CI release builds will catch missing migrations before shipping.
 */
@Module
@InstallIn(SingletonComponent::class)
public object DatabaseModule {

    @Provides
    @Singleton
    public fun provideVertexDatabase(
        @ApplicationContext context: Context,
    ): VertexDatabase {
        val isDebug = (context.applicationInfo.flags and
            android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0

        val builder = Room.databaseBuilder(
            context,
            VertexDatabase::class.java,
            VertexDatabase.DATABASE_NAME,
        )

        // Allow destructive migration in debug builds to unblock iterative development.
        // In release builds this branch is never taken, preserving user data.
        if (isDebug) {
            builder.fallbackToDestructiveMigration(dropAllTables = true)
        }

        return builder.build()
    }

    @Provides
    public fun provideSessionDao(database: VertexDatabase): SessionDao =
        database.sessionDao()

    @Provides
    public fun provideProfileDao(database: VertexDatabase): ProfileDao =
        database.profileDao()

    @Provides
    public fun provideRepositoryDao(database: VertexDatabase): RepositoryDao =
        database.repositoryDao()

    @Provides
    public fun providePackageIndexDao(database: VertexDatabase): PackageIndexDao =
        database.packageIndexDao()

    @Provides
    public fun providePackageTransactionDao(database: VertexDatabase): PackageTransactionDao =
        database.packageTransactionDao()

    @Provides
    public fun providePluginDao(database: VertexDatabase): PluginDao =
        database.pluginDao()

    @Provides
    public fun provideCapabilityGrantDao(database: VertexDatabase): CapabilityGrantDao =
        database.capabilityGrantDao()

    @Provides
    public fun provideAuditEventDao(database: VertexDatabase): AuditEventDao =
        database.auditEventDao()

}
