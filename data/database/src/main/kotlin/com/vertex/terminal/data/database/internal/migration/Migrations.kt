package com.vertex.terminal.data.database.internal.migration

/**
 * Container for explicit Room migrations.
 *
 * When the database schema changes in a future version, add a migration here:
 *
 * ```kotlin
 * val MIGRATION_1_2 = Migration(1, 2) { database ->
 *     database.execSQL("ALTER TABLE sessions ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
 * }
 * ```
 *
 * Then reference it in [com.vertex.terminal.data.database.di.DatabaseModule]:
 * ```kotlin
 * Room.databaseBuilder(…)
 *     .addMigrations(Migrations.MIGRATION_1_2)
 *     .build()
 * ```
 *
 * Rules:
 * - Never use destructive migration in production (outside of debug builds).
 * - Every schema change requires a corresponding migration; bump [VertexDatabase.VERSION].
 * - Keep migrations here in ascending version order.
 * - Commit the updated schema JSON from `data/database/schemas/` alongside the migration.
 */
internal object Migrations
// No migrations yet — this is schema version 1.
