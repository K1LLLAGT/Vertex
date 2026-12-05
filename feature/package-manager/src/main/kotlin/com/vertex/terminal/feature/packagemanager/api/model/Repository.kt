package com.vertex.terminal.feature.packagemanager.api.model

public data class Repository(
    public val id: Long,
    public val name: String,
    public val url: String,
    public val components: List<String>,
    public val isEnabled: Boolean,
    public val priority: Int,
    public val lastFetchStatus: FetchStatus,
    public val lastFetchAtMs: Long?,
)

public enum class FetchStatus { NEVER, SUCCESS, FAILED }
