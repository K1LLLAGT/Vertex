package com.vertex.terminal.data.database.internal.store

import androidx.room.withTransaction
import com.vertex.terminal.core.api.time.Clock
import com.vertex.terminal.data.database.api.model.AuditCategory
import com.vertex.terminal.data.database.api.model.AuditEventDraft
import com.vertex.terminal.data.database.api.model.AuditEventRecord
import com.vertex.terminal.data.database.api.model.CapabilityGrantRecord
import com.vertex.terminal.data.database.api.model.PluginRecord
import com.vertex.terminal.data.database.api.model.PluginState
import com.vertex.terminal.data.database.api.store.AuditLogStore
import com.vertex.terminal.data.database.api.store.PluginStore
import com.vertex.terminal.data.database.internal.VertexDatabase
import com.vertex.terminal.data.database.internal.entity.AuditEventEntity
import com.vertex.terminal.data.database.internal.entity.CapabilityGrantEntity
import com.vertex.terminal.data.database.internal.toEntity
import com.vertex.terminal.data.database.internal.toRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class RoomPluginStore(
    private val database: VertexDatabase,
    private val clock: Clock,
) : PluginStore {

    private val plugins = database.pluginDao()
    private val grants = database.capabilityGrantDao()

    override fun observePlugins(): Flow<List<PluginRecord>> =
        plugins.observeAll().map { entities -> entities.map { it.toRecord() } }

    override suspend fun get(packageName: String): PluginRecord? = plugins.getByPackageName(packageName)?.toRecord()

    override suspend fun save(plugin: PluginRecord) {
        plugins.upsert(plugin.toEntity())
    }

    override suspend fun delete(packageName: String): Boolean = plugins.delete(packageName) > 0

    override fun observeGrants(packageName: String): Flow<List<CapabilityGrantRecord>> =
        grants.observeForPlugin(packageName).map { entities -> entities.map { it.toRecord() } }

    override suspend fun getGrants(packageName: String): List<CapabilityGrantRecord> =
        grants.getForPlugin(packageName).map { it.toRecord() }

    override suspend fun grant(packageName: String, capability: String): Boolean = database.withTransaction {
        if (plugins.getByPackageName(packageName) == null) return@withTransaction false
        grants.insert(
            CapabilityGrantEntity(
                pluginPackageName = packageName,
                capability = capability,
                grantedAt = clock.nowEpochMillis(),
            ),
        )
        true
    }

    override suspend fun revokeCapability(packageName: String, capability: String): Boolean =
        grants.delete(packageName, capability) > 0

    override suspend fun revokeAll(packageName: String): Boolean = database.withTransaction {
        val plugin = plugins.getByPackageName(packageName) ?: return@withTransaction false
        grants.deleteAllForPlugin(packageName)
        plugins.upsert(plugin.copy(state = PluginState.REVOKED.name, updatedAt = clock.nowEpochMillis()))
        true
    }

    override suspend fun isGranted(packageName: String, capability: String): Boolean =
        grants.isGrantedToApproved(packageName, capability, PluginState.APPROVED.name)
}

internal class RoomAuditLogStore(
    private val database: VertexDatabase,
    private val clock: Clock,
) : AuditLogStore {

    private val dao = database.auditEventDao()

    override suspend fun record(event: AuditEventDraft): AuditEventRecord = database.withTransaction {
        val entity = AuditEventEntity(
            id = 0,
            timestamp = clock.nowEpochMillis(),
            category = event.category.name,
            action = event.action,
            subject = event.subject,
            outcome = event.outcome.name,
            details = event.details,
        )
        val id = dao.insert(entity)
        val excess = dao.count() - AuditLogStore.MAX_EVENTS
        if (excess > 0) dao.deleteOldest(excess)
        entity.copy(id = id).toRecord()
    }

    override fun observeRecent(limit: Int): Flow<List<AuditEventRecord>> =
        dao.observeRecent(limit).map { events -> events.map { it.toRecord() } }

    override fun observeRecent(category: AuditCategory, limit: Int): Flow<List<AuditEventRecord>> =
        dao.observeRecentInCategory(category.name, limit).map { events -> events.map { it.toRecord() } }

    override suspend fun exportAll(): List<AuditEventRecord> = dao.getAllOldestFirst().map { it.toRecord() }
}
