package com.vertex.terminal.data.database.internal.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "repositories",
    indices = [Index(value = ["name"], unique = true)],
)
internal data class RepositoryEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "base_url")
    val baseUrl: String,
    @ColumnInfo(name = "suite")
    val suite: String,
    /** Components separated by single spaces, as in an apt sources line. */
    @ColumnInfo(name = "components")
    val components: String,
    @ColumnInfo(name = "signing_key_fingerprint")
    val signingKeyFingerprint: String,
    @ColumnInfo(name = "enabled")
    val enabled: Boolean,
    @ColumnInfo(name = "priority")
    val priority: Int,
    @ColumnInfo(name = "built_in")
    val builtIn: Boolean,
    @ColumnInfo(name = "last_fetched_at")
    val lastFetchedAt: Long?,
)

@Entity(
    tableName = "package_index_cache",
    primaryKeys = ["repository_id", "name", "architecture"],
    indices = [Index(value = ["name"])],
    foreignKeys = [
        ForeignKey(
            entity = RepositoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["repository_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class PackageIndexEntity(
    @ColumnInfo(name = "repository_id")
    val repositoryId: Long,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "version")
    val version: String,
    @ColumnInfo(name = "architecture")
    val architecture: String,
    @ColumnInfo(name = "description")
    val description: String,
    @ColumnInfo(name = "section")
    val section: String?,
    @ColumnInfo(name = "installed_size_kib")
    val installedSizeKib: Long,
    @ColumnInfo(name = "download_size_bytes")
    val downloadSizeBytes: Long,
    @ColumnInfo(name = "depends")
    val depends: String?,
    @ColumnInfo(name = "homepage")
    val homepage: String?,
)

@Entity(
    tableName = "package_transactions",
    indices = [Index(value = ["started_at"])],
)
internal data class PackageTransactionEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long,
    @ColumnInfo(name = "kind")
    val kind: String,
    /** Package names separated by single spaces; Debian package names never contain spaces. */
    @ColumnInfo(name = "packages")
    val packages: String,
    @ColumnInfo(name = "origin")
    val origin: String,
    @ColumnInfo(name = "outcome")
    val outcome: String,
    @ColumnInfo(name = "started_at")
    val startedAt: Long,
    @ColumnInfo(name = "finished_at")
    val finishedAt: Long?,
    @ColumnInfo(name = "exit_code")
    val exitCode: Int?,
    @ColumnInfo(name = "log_excerpt")
    val logExcerpt: String?,
)
