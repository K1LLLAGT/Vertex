package com.vertex.terminal.data.database.api

import com.vertex.terminal.data.database.api.store.AuditLogStore
import com.vertex.terminal.data.database.api.store.PackageIndexStore
import com.vertex.terminal.data.database.api.store.PackageTransactionStore
import com.vertex.terminal.data.database.api.store.PluginStore
import com.vertex.terminal.data.database.api.store.ProfileStore
import com.vertex.terminal.data.database.api.store.RepositoryStore
import com.vertex.terminal.data.database.api.store.SessionStore

/**
 * Entry point to Vertex's database. Room entities and DAOs stay internal to this module; the
 * rest of the app sees only these stores and their immutable records.
 *
 * Obtain one through [VertexDatabaseFactory]. In the app, Hilt provides a single instance and
 * each store separately (see `di.DatabaseModule`).
 */
public interface VertexDatabaseAccess : AutoCloseable {
    public val profiles: ProfileStore
    public val sessions: SessionStore
    public val repositories: RepositoryStore
    public val packageIndex: PackageIndexStore
    public val packageTransactions: PackageTransactionStore
    public val plugins: PluginStore
    public val auditLog: AuditLogStore
}
