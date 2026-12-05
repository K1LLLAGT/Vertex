package com.vertex.terminal.data.database.api.model

/**
 * A configured apt repository (docs/architecture/06-package-manager-architecture.md §3).
 *
 * @property id database identifier.
 * @property name unique, user-visible name.
 * @property baseUrl HTTPS base URL of the repository.
 * @property suite distribution suite, for example `stable`.
 * @property components enabled components, for example `main`.
 * @property signingKeyFingerprint pinned OpenPGP fingerprint, compared on every update.
 * @property enabled whether apt uses the repository.
 * @property priority ordering among repositories; lower values come first.
 * @property builtIn whether Vertex ships the repository (built-in repositories cannot be deleted).
 * @property lastFetchedAtEpochMillis last successful index fetch, or `null` if never fetched.
 */
public data class RepositoryRecord(
    public val id: Long,
    public val name: String,
    public val baseUrl: String,
    public val suite: String,
    public val components: List<String>,
    public val signingKeyFingerprint: String,
    public val enabled: Boolean,
    public val priority: Int,
    public val builtIn: Boolean,
    public val lastFetchedAtEpochMillis: Long?,
)

/** The fields needed to add a repository. */
public data class RepositoryDraft(
    public val name: String,
    public val baseUrl: String,
    public val suite: String,
    public val components: List<String>,
    public val signingKeyFingerprint: String,
    public val priority: Int,
    public val builtIn: Boolean,
)
