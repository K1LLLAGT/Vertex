package com.vertex.terminal.data.database.api.model

/**
 * One package from a repository's `Packages` index, cached for search and browsing in the UI.
 * The cache is disposable: dpkg's own database remains the source of truth for what is
 * installed (docs/architecture/06-package-manager-architecture.md §3).
 *
 * @property depends the raw `Depends` field, or `null` when the package has none.
 */
public data class PackageIndexEntry(
    public val repositoryId: Long,
    public val name: String,
    public val version: String,
    public val architecture: String,
    public val description: String,
    public val section: String?,
    public val installedSizeKib: Long,
    public val downloadSizeBytes: Long,
    public val depends: String?,
    public val homepage: String?,
)
