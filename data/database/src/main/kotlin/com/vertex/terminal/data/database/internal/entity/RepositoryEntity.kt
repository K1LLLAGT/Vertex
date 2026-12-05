package com.vertex.terminal.data.database.internal.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Persistent representation of a Vertex package repository.
 *
 * Repositories are APT-compatible sources that provide installable packages.
 * [components] holds a space-separated list of distribution components
 * (e.g. `"stable main"`).
 *
 * [lastFetchStatus] is a discriminated string:
 * - `"never"` — repository has never been fetched
 * - `"success"` — last fetch succeeded
 * - `"failed"` — last fetch failed
 *
 * [signingKeyFingerprint] is the hex-encoded SHA-256 fingerprint of the
 * GPG/RSA key used to sign the repository's Release file, if pinned.
 */
@Entity(tableName = "repositories")
internal data class RepositoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val url: String,
    /** Space-separated distribution components, e.g. "stable main". */
    val components: String,
    val isEnabled: Boolean,
    /** Lower number = higher priority when multiple repositories provide the same package. */
    val priority: Int,
    /** Hex-encoded SHA-256 fingerprint of the signing key, or null if not pinned. */
    val signingKeyFingerprint: String?,
    /** Epoch-millisecond timestamp of the last successful or attempted fetch, or null if never fetched. */
    val lastFetchAtMs: Long?,
    /** "never" | "success" | "failed" */
    val lastFetchStatus: String,
    val createdAtMs: Long,
)
