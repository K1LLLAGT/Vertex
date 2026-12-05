package com.vertex.terminal.feature.packagemanager.api.model

public data class Package(
    public val name: String,
    public val version: String,
    public val repositoryId: Long,
    public val architecture: String,
    public val installedSize: Long,
    public val downloadSize: Long,
    public val section: String,
    public val description: String,
    public val longDescription: String,
    public val depends: List<String>,
    public val conflicts: List<String>,
    public val replaces: List<String>,
    public val provides: List<String>,
    public val homepage: String,
    public val filename: String,
    public val sha256: String,
)
