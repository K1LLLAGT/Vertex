package com.vertex.terminal.data.database.api.model

/**
 * A plugin APK known to Vertex and its trust state (docs/architecture/07-security-architecture.md §5).
 *
 * @property packageName the plugin's Android package name; unique.
 * @property signingCertificateSha256 hex digest of the signing certificate pinned at approval.
 * @property apiVersion plugin API major version the plugin was built against.
 * @property approvedAtEpochMillis when the user approved it, or `null` if never approved.
 */
public data class PluginRecord(
    public val packageName: String,
    public val displayName: String,
    public val versionCode: Long,
    public val versionName: String,
    public val apiVersion: Int,
    public val signingCertificateSha256: String,
    public val state: PluginState,
    public val approvedAtEpochMillis: Long?,
    public val updatedAtEpochMillis: Long,
)

/** Trust state of a plugin. */
public enum class PluginState {
    /** Discovered but not yet approved by the user. */
    PENDING_APPROVAL,

    /** Approved; it may use its granted capabilities. */
    APPROVED,

    /** Approval withdrawn, for example after a signing certificate change. All grants are removed. */
    REVOKED,

    /** Approved but switched off by the user. */
    DISABLED,
}

/** A capability granted to a plugin. */
public data class CapabilityGrantRecord(
    public val pluginPackageName: String,
    public val capability: String,
    public val grantedAtEpochMillis: Long,
)
