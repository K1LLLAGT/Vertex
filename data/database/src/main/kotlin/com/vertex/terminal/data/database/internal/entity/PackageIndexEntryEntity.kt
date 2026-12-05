package com.vertex.terminal.data.database.internal.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A single entry in the package index cache, representing one package
 * available from a specific repository.
 *
 * The index is rebuilt from repository metadata fetches; it is not an
 * installation record — see [PackageTransactionEntity] for install history.
 *
 * Dependency fields ([depends], [conflicts], [replaces], [provides]) are
 * stored as JSON arrays for compact representation and straightforward
 * deserialization in the package-manager feature.
 *
 * [sha256] is the hex-encoded SHA-256 hash of the downloadable `.deb` archive
 * at [filename] within the repository.
 */
@Entity(
    tableName = "package_index",
    indices = [
        Index(value = ["packageName"]),
        Index(value = ["repositoryId"]),
    ],
)
internal data class PackageIndexEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val repositoryId: Long,
    val packageName: String,
    val version: String,
    val architecture: String,
    /** Installed size in bytes. */
    val installedSize: Long,
    /** Download size in bytes. */
    val downloadSize: Long,
    val section: String,
    val priority: String,
    val maintainer: String,
    val homepage: String,
    val description: String,
    val longDescription: String,
    /** JSON array of dependency package names/version constraints. */
    val depends: String,
    /** JSON array of conflicting package names. */
    val conflicts: String,
    /** JSON array of replaced package names. */
    val replaces: String,
    /** JSON array of virtual package names this package provides. */
    val provides: String,
    /** Relative path of the .deb archive within the repository. */
    val filename: String,
    /** Hex-encoded SHA-256 of the downloadable archive. */
    val sha256: String,
    /** Epoch-milliseconds when this entry was written to the cache. */
    val indexedAtMs: Long,
)
