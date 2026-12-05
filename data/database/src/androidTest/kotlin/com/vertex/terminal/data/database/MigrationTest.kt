package com.vertex.terminal.data.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.vertex.terminal.data.database.internal.VertexDatabase
import com.vertex.terminal.data.database.internal.VertexMigrations
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Proves every exported schema version can be created and migrated to the current version.
 * When a version is added, extend [allVersionsMigrateToCurrent]'s chain; a missing migration
 * makes this test fail instead of shipping a destructive upgrade.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        VertexDatabase::class.java,
    )

    @Test
    fun allVersionsMigrateToCurrent() {
        helper.createDatabase(DATABASE_NAME, FIRST_VERSION).close()
        helper.runMigrationsAndValidate(DATABASE_NAME, VertexDatabase.VERSION, true, *VertexMigrations.ALL).close()
    }

    private companion object {
        const val DATABASE_NAME = "migration-test.db"
        const val FIRST_VERSION = 1
    }
}
