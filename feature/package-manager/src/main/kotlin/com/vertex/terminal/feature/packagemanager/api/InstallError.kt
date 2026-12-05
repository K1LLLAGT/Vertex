package com.vertex.terminal.feature.packagemanager.api

import com.vertex.terminal.core.api.result.VertexError

public sealed class InstallError(
    override val message: String,
    override val cause: Throwable? = null,
) : VertexError(message, cause) {

    public data class PackageNotFound(public val name: String) : InstallError(
        message = "Package not found: $name",
    )

    public data class DependencyConflict(override val message: String) : InstallError(message)

    public data class DownloadFailure(override val message: String) : InstallError(message)

    public data class ChecksumMismatch(public val packageName: String) : InstallError(
        message = "SHA-256 checksum mismatch for package: $packageName",
    )

    public data class ExecutionFailure(override val message: String) : InstallError(message)

    public data object AlreadyInstalled : InstallError(
        message = "Package is already installed",
    )
}
