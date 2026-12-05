package com.vertex.terminal.data.database.api.store

import com.vertex.terminal.data.database.api.model.AuditCategory
import com.vertex.terminal.data.database.api.model.AuditEventDraft
import com.vertex.terminal.data.database.api.model.AuditEventRecord
import com.vertex.terminal.data.database.api.model.CapabilityGrantRecord
import com.vertex.terminal.data.database.api.model.PluginRecord
import kotlinx.coroutines.flow.Flow

/**
 * Plugins and their capability grants. Trust decisions (when to approve, when a certificate
 * change revokes) belong to the plugin system; this store keeps the records consistent.
 */
public interface PluginStore {

    /** All known plugins by display name. */
    public fun observePlugins(): Flow<List<PluginRecord>>

    /** The plugin with [packageName], or `null`. */
    public suspend fun get(packageName: String): PluginRecord?

    /** Inserts or replaces the plugin record. Existing grants are kept. */
    public suspend fun save(plugin: PluginRecord)

    /** Deletes the plugin and all its grants. Returns `false` if it did not exist. */
    public suspend fun delete(packageName: String): Boolean

    /** The capabilities granted to [packageName], updated on change. */
    public fun observeGrants(packageName: String): Flow<List<CapabilityGrantRecord>>

    /** The capabilities currently granted to [packageName]. */
    public suspend fun getGrants(packageName: String): List<CapabilityGrantRecord>

    /** Grants [capability] to [packageName]. Returns `false` if the plugin is unknown. */
    public suspend fun grant(packageName: String, capability: String): Boolean

    /** Removes one capability. Returns `false` if it was not granted. */
    public suspend fun revokeCapability(packageName: String, capability: String): Boolean

    /**
     * Moves the plugin to the revoked state and removes every grant, atomically.
     * Returns `false` if the plugin is unknown.
     */
    public suspend fun revokeAll(packageName: String): Boolean

    /** Whether [packageName] is approved and holds [capability]. Checked on every plugin call. */
    public suspend fun isGranted(packageName: String, capability: String): Boolean
}

/** The append-only, size-capped security audit log. */
public interface AuditLogStore {

    /** Records an event at the current time and returns it. The oldest events beyond [MAX_EVENTS] are dropped. */
    public suspend fun record(event: AuditEventDraft): AuditEventRecord

    /** Most recent events first, at most [limit]. */
    public fun observeRecent(limit: Int): Flow<List<AuditEventRecord>>

    /** Most recent events in [category] first, at most [limit]. */
    public fun observeRecent(category: AuditCategory, limit: Int): Flow<List<AuditEventRecord>>

    /** Every stored event, oldest first, for export. */
    public suspend fun exportAll(): List<AuditEventRecord>

    public companion object {
        /** Maximum number of events kept (docs/architecture/07-security-architecture.md §12). */
        public const val MAX_EVENTS: Int = 10_000
    }
}
