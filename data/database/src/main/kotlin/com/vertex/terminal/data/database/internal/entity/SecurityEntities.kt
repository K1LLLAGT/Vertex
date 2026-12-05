package com.vertex.terminal.data.database.internal.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "plugins")
internal data class PluginEntity(
    @PrimaryKey
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    @ColumnInfo(name = "version_code")
    val versionCode: Long,
    @ColumnInfo(name = "version_name")
    val versionName: String,
    @ColumnInfo(name = "api_version")
    val apiVersion: Int,
    @ColumnInfo(name = "signing_cert_sha256")
    val signingCertificateSha256: String,
    @ColumnInfo(name = "state")
    val state: String,
    @ColumnInfo(name = "approved_at")
    val approvedAt: Long?,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)

@Entity(
    tableName = "capability_grants",
    primaryKeys = ["plugin_package_name", "capability"],
    foreignKeys = [
        ForeignKey(
            entity = PluginEntity::class,
            parentColumns = ["package_name"],
            childColumns = ["plugin_package_name"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class CapabilityGrantEntity(
    @ColumnInfo(name = "plugin_package_name")
    val pluginPackageName: String,
    @ColumnInfo(name = "capability")
    val capability: String,
    @ColumnInfo(name = "granted_at")
    val grantedAt: Long,
)

@Entity(
    tableName = "audit_events",
    indices = [Index(value = ["timestamp"]), Index(value = ["category"])],
)
internal data class AuditEventEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long,
    @ColumnInfo(name = "timestamp")
    val timestamp: Long,
    @ColumnInfo(name = "category")
    val category: String,
    @ColumnInfo(name = "action")
    val action: String,
    @ColumnInfo(name = "subject")
    val subject: String?,
    @ColumnInfo(name = "outcome")
    val outcome: String,
    @ColumnInfo(name = "details")
    val details: String?,
)
