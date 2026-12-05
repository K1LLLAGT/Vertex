package com.vertex.terminal.data.database.di

import android.content.Context
import com.vertex.terminal.core.api.time.Clock
import com.vertex.terminal.data.database.api.VertexDatabaseAccess
import com.vertex.terminal.data.database.api.VertexDatabaseFactory
import com.vertex.terminal.data.database.api.store.AuditLogStore
import com.vertex.terminal.data.database.api.store.PackageIndexStore
import com.vertex.terminal.data.database.api.store.PackageTransactionStore
import com.vertex.terminal.data.database.api.store.PluginStore
import com.vertex.terminal.data.database.api.store.ProfileStore
import com.vertex.terminal.data.database.api.store.RepositoryStore
import com.vertex.terminal.data.database.api.store.SessionStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Provides the single database instance and each store. Other modules inject the store they
 * need (for example [ProfileStore]), never the database itself.
 *
 * The [Clock] binding is supplied by the app's DI graph so tests can control time.
 */
@Module
@InstallIn(SingletonComponent::class)
public object DatabaseModule {

    @Provides
    @Singleton
    public fun provideDatabaseAccess(@ApplicationContext context: Context, clock: Clock): VertexDatabaseAccess =
        VertexDatabaseFactory.open(context, clock)

    @Provides
    public fun provideProfileStore(access: VertexDatabaseAccess): ProfileStore = access.profiles

    @Provides
    public fun provideSessionStore(access: VertexDatabaseAccess): SessionStore = access.sessions

    @Provides
    public fun provideRepositoryStore(access: VertexDatabaseAccess): RepositoryStore = access.repositories

    @Provides
    public fun providePackageIndexStore(access: VertexDatabaseAccess): PackageIndexStore = access.packageIndex

    @Provides
    public fun providePackageTransactionStore(access: VertexDatabaseAccess): PackageTransactionStore =
        access.packageTransactions

    @Provides
    public fun providePluginStore(access: VertexDatabaseAccess): PluginStore = access.plugins

    @Provides
    public fun provideAuditLogStore(access: VertexDatabaseAccess): AuditLogStore = access.auditLog
}
