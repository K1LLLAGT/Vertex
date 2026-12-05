package com.vertex.terminal.data.database.internal

import android.content.Context
import androidx.room.Room
import com.vertex.terminal.core.api.time.Clock
import com.vertex.terminal.data.database.api.VertexDatabaseAccess
import com.vertex.terminal.data.database.api.store.AuditLogStore
import com.vertex.terminal.data.database.api.store.PackageIndexStore
import com.vertex.terminal.data.database.api.store.PackageTransactionStore
import com.vertex.terminal.data.database.api.store.PluginStore
import com.vertex.terminal.data.database.api.store.ProfileStore
import com.vertex.terminal.data.database.api.store.RepositoryStore
import com.vertex.terminal.data.database.api.store.SessionStore
import com.vertex.terminal.data.database.internal.store.RoomAuditLogStore
import com.vertex.terminal.data.database.internal.store.RoomPackageIndexStore
import com.vertex.terminal.data.database.internal.store.RoomPackageTransactionStore
import com.vertex.terminal.data.database.internal.store.RoomPluginStore
import com.vertex.terminal.data.database.internal.store.RoomProfileStore
import com.vertex.terminal.data.database.internal.store.RoomRepositoryStore
import com.vertex.terminal.data.database.internal.store.RoomSessionStore

internal class RoomVertexDatabaseAccess private constructor(
    private val database: VertexDatabase,
    clock: Clock,
) : VertexDatabaseAccess {

    override val profiles: ProfileStore = RoomProfileStore(database, clock)
    override val sessions: SessionStore = RoomSessionStore(database, clock)
    override val repositories: RepositoryStore = RoomRepositoryStore(database, clock)
    override val packageIndex: PackageIndexStore = RoomPackageIndexStore(database)
    override val packageTransactions: PackageTransactionStore = RoomPackageTransactionStore(database, clock)
    override val plugins: PluginStore = RoomPluginStore(database, clock)
    override val auditLog: AuditLogStore = RoomAuditLogStore(database, clock)

    override fun close() {
        database.close()
    }

    companion object {
        fun onDisk(context: Context, clock: Clock): RoomVertexDatabaseAccess = RoomVertexDatabaseAccess(
            database = Room.databaseBuilder(context, VertexDatabase::class.java, VertexDatabase.FILE_NAME)
                .addMigrations(*VertexMigrations.ALL)
                .build(),
            clock = clock,
        )

        fun inMemory(context: Context, clock: Clock): RoomVertexDatabaseAccess = RoomVertexDatabaseAccess(
            database = Room.inMemoryDatabaseBuilder(context, VertexDatabase::class.java)
                .addMigrations(*VertexMigrations.ALL)
                .build(),
            clock = clock,
        )
    }
}
