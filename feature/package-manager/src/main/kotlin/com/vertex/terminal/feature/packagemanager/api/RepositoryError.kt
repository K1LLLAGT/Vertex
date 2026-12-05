package com.vertex.terminal.feature.packagemanager.api

import com.vertex.terminal.core.api.result.VertexError

public sealed class RepositoryError(
    override val message: String,
    override val cause: Throwable? = null,
) : VertexError(message, cause) {

    public data class NotFound(public val id: Long) : RepositoryError(
        message = "Repository not found: id=$id",
    )

    public data class NetworkFailure(override val message: String) : RepositoryError(message)

    public data class ParseFailure(override val message: String) : RepositoryError(message)

    public data class InvalidUrl(public val url: String) : RepositoryError(
        message = "Invalid repository URL: $url",
    )

    public data object AlreadyExists : RepositoryError(
        message = "Repository already exists",
    )
}
