package com.vertex.terminal.data.database.internal

import androidx.room.migration.Migration

/**
 * Every migration between database versions, in order.
 *
 * Vertex never uses destructive fallback: a version bump without a migration here fails the
 * migration test instead of silently deleting the user's profiles, sessions and audit log.
 * Version 1 is the first schema, so the list is empty.
 */
internal object VertexMigrations {
    val ALL: Array<Migration> = emptyArray()
}
