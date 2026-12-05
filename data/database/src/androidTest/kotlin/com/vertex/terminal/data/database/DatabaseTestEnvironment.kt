package com.vertex.terminal.data.database

import androidx.test.core.app.ApplicationProvider
import com.vertex.terminal.core.api.time.Clock
import com.vertex.terminal.data.database.api.VertexDatabaseAccess
import com.vertex.terminal.data.database.api.VertexDatabaseFactory
import org.junit.rules.ExternalResource

/** A clock that tests move forward explicitly. */
class ManualClock(private var now: Long = 1_700_000_000_000) : Clock {
    override fun nowEpochMillis(): Long = now

    fun advanceBy(millis: Long) {
        now += millis
    }
}

/** Opens a fresh in-memory database before each test and closes it afterwards. */
class InMemoryDatabaseRule : ExternalResource() {
    val clock: ManualClock = ManualClock()
    lateinit var access: VertexDatabaseAccess
        private set

    override fun before() {
        access = VertexDatabaseFactory.openInMemory(ApplicationProvider.getApplicationContext(), clock)
    }

    override fun after() {
        access.close()
    }
}
