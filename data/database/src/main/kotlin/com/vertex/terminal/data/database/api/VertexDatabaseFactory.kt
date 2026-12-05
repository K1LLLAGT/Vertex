package com.vertex.terminal.data.database.api

import android.content.Context
import com.vertex.terminal.core.api.time.Clock
import com.vertex.terminal.data.database.internal.RoomVertexDatabaseAccess

/** Opens Vertex's database. */
public object VertexDatabaseFactory {

    /**
     * Opens (creating if needed) the on-disk database in the app's credential-encrypted storage.
     * Migrations run on first access; a missing migration fails instead of deleting data.
     */
    public fun open(context: Context, clock: Clock = Clock.System): VertexDatabaseAccess =
        RoomVertexDatabaseAccess.onDisk(context.applicationContext, clock)

    /**
     * Opens a fresh in-memory database, discarded when closed. Intended for tests of modules that
     * depend on the stores; it behaves exactly like the on-disk database.
     */
    public fun openInMemory(context: Context, clock: Clock = Clock.System): VertexDatabaseAccess =
        RoomVertexDatabaseAccess.inMemory(context.applicationContext, clock)
}
