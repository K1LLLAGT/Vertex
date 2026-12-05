package com.vertex.terminal.data.database.internal.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Persistent representation of an installed Vertex plugin.
 *
 * The [packageName] doubles as the primary key because it is universally unique
 * for Android applications and is the natural identifier used in binder calls.
 *
 * [signatureSha256] is the hex-encoded SHA-256 of the APK signing certificate
 * recorded at install time. It is compared on every plugin load to detect
 * post-install tampering.
 *
 * [iconPath] is the filesystem path to a cached icon bitmap, or null if the
 * plugin has not provided one or the cache has not been populated yet.
 */
@Entity(tableName = "plugins")
internal data class PluginEntity(
    @PrimaryKey val packageName: String,
    val displayName: String,
    val version: String,
    val apkPath: String,
    /** Filesystem path to the cached icon, or null. */
    val iconPath: String?,
    val description: String,
    val authorName: String,
    val authorEmail: String,
    val websiteUrl: String,
    val installedAtMs: Long,
    val updatedAtMs: Long,
    val isEnabled: Boolean,
    /** Hex-encoded SHA-256 of the APK signing certificate, recorded at install time. */
    val signatureSha256: String,
    val minSdkVersion: Int,
    val targetApiVersion: Int,
)
