package com.vertex.terminal.data.database.internal.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Records that a specific capability has been granted to a plugin.
 *
 * The combination of ([pluginPackageName], [capability]) is unique — a plugin
 * either has a capability or it does not. Revoking and re-granting creates a
 * new row to preserve the new grant timestamp.
 *
 * [grantedBy] discriminator values:
 * - `"user"` — explicitly granted by the device owner in the UI
 * - `"policy"` — automatically granted by a system policy
 *
 * [expiresAtMs] is null for permanent grants. Temporary grants expire at the
 * given epoch-millisecond timestamp and must be re-evaluated on plugin load.
 *
 * The `CASCADE` delete rule ensures grants are cleaned up automatically when
 * a plugin is uninstalled.
 */
@Entity(
    tableName = "capability_grants",
    foreignKeys = [
        ForeignKey(
            entity = PluginEntity::class,
            parentColumns = ["packageName"],
            childColumns = ["pluginPackageName"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["pluginPackageName"]),
        Index(value = ["pluginPackageName", "capability"], unique = true),
    ],
)
internal data class CapabilityGrantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pluginPackageName: String,
    val capability: String,
    val grantedAtMs: Long,
    /** "user" | "policy" */
    val grantedBy: String,
    /** Epoch-milliseconds when the grant expires, or null for a permanent grant. */
    val expiresAtMs: Long?,
)
