package com.vertex.terminal.data.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vertex.terminal.data.database.api.model.AuditCategory
import com.vertex.terminal.data.database.api.model.AuditEventDraft
import com.vertex.terminal.data.database.api.model.AuditOutcome
import com.vertex.terminal.data.database.api.model.PluginRecord
import com.vertex.terminal.data.database.api.model.PluginState
import com.vertex.terminal.data.database.api.store.AuditLogStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class SecurityStoresTest {

    @get:Rule
    val database = InMemoryDatabaseRule()

    private fun plugin(state: PluginState) = PluginRecord(
        packageName = "org.example.vertex.camera",
        displayName = "Camera",
        versionCode = 3,
        versionName = "1.2",
        apiVersion = 1,
        signingCertificateSha256 = "AB".repeat(32),
        state = state,
        approvedAtEpochMillis = null,
        updatedAtEpochMillis = 0,
    )

    @Test
    fun capabilitiesCountOnlyForApprovedPlugins() = runTest {
        val plugins = database.access.plugins
        plugins.save(plugin(PluginState.PENDING_APPROVAL))
        assertTrue(plugins.grant("org.example.vertex.camera", "camera.capture"))

        assertFalse(plugins.isGranted("org.example.vertex.camera", "camera.capture"))

        plugins.save(plugin(PluginState.APPROVED))
        assertTrue(plugins.isGranted("org.example.vertex.camera", "camera.capture"))
        assertFalse(plugins.isGranted("org.example.vertex.camera", "session.read_output"))
    }

    @Test
    fun grantingToUnknownPluginFails() = runTest {
        assertFalse(database.access.plugins.grant("org.example.unknown", "camera.capture"))
    }

    @Test
    fun savingAnUpdatedRecordKeepsGrants() = runTest {
        val plugins = database.access.plugins
        plugins.save(plugin(PluginState.APPROVED))
        plugins.grant("org.example.vertex.camera", "camera.capture")

        plugins.save(plugin(PluginState.APPROVED).copy(versionCode = 4))

        assertEquals(listOf("camera.capture"), plugins.getGrants("org.example.vertex.camera").map { it.capability })
    }

    @Test
    fun revokeAllRemovesGrantsAndMarksRevoked() = runTest {
        val plugins = database.access.plugins
        plugins.save(plugin(PluginState.APPROVED))
        plugins.grant("org.example.vertex.camera", "camera.capture")
        plugins.grant("org.example.vertex.camera", "files.home.read")

        assertTrue(plugins.revokeAll("org.example.vertex.camera"))

        assertEquals(PluginState.REVOKED, plugins.get("org.example.vertex.camera")!!.state)
        assertEquals(emptyList(), plugins.observeGrants("org.example.vertex.camera").first())
    }

    @Test
    fun deletingPluginDeletesGrants() = runTest {
        val plugins = database.access.plugins
        plugins.save(plugin(PluginState.APPROVED))
        plugins.grant("org.example.vertex.camera", "camera.capture")

        assertTrue(plugins.delete("org.example.vertex.camera"))
        assertEquals(emptyList(), plugins.getGrants("org.example.vertex.camera"))
    }

    @Test
    fun auditLogRecordsWithTimestampAndFiltersByCategory() = runTest {
        val log = database.access.auditLog
        val recorded = log.record(
            AuditEventDraft(AuditCategory.PLUGIN, "capability.grant", "org.example", AuditOutcome.ALLOWED, null),
        )
        database.clock.advanceBy(1)
        log.record(AuditEventDraft(AuditCategory.CLIPBOARD, "osc52.write", null, AuditOutcome.DENIED, "session 1"))

        assertEquals(database.clock.nowEpochMillis() - 1, recorded.timestampEpochMillis)
        assertEquals(listOf("osc52.write", "capability.grant"), log.observeRecent(10).first().map { it.action })
        assertEquals(listOf("capability.grant"), log.observeRecent(AuditCategory.PLUGIN, 10).first().map { it.action })
    }

    @Test
    fun auditLogDropsOldestEventsBeyondCap() = runTest {
        val log = database.access.auditLog
        repeat(AuditLogStore.MAX_EVENTS + 3) { index ->
            database.clock.advanceBy(1)
            log.record(AuditEventDraft(AuditCategory.PACKAGE, "event.$index", null, AuditOutcome.INFO, null))
        }

        val all = log.exportAll()
        assertEquals(AuditLogStore.MAX_EVENTS, all.size)
        assertEquals("event.3", all.first().action)
    }
}
