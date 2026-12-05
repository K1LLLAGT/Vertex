package com.vertex.terminal.core.api.result

/**
 * Sealed hierarchy of typed errors used throughout the Vertex codebase.
 *
 * Every error category is a direct subtype of [VertexError]. Domain-specific
 * errors (e.g. package-manager errors) extend the appropriate sub-sealed class
 * or add their own leaf inside the relevant module, keeping coupling minimal.
 *
 * All leaves carry a human-readable [message] and an optional [cause] for
 * stack-trace preservation.
 */
public sealed class VertexError(
    public open val message: String,
    public open val cause: Throwable? = null,
) {

    // -------------------------------------------------------------------------
    // I/O errors
    // -------------------------------------------------------------------------

    /** A file-system or storage I/O operation failed. */
    public sealed class Io(
        override val message: String,
        override val cause: Throwable? = null,
    ) : VertexError(message, cause) {

        /** File or directory was not found. */
        public data class NotFound(
            val path: String,
            override val cause: Throwable? = null,
        ) : Io(message = "Path not found: $path", cause = cause)

        /** Permission was denied for the requested I/O operation. */
        public data class PermissionDenied(
            val path: String,
            override val cause: Throwable? = null,
        ) : Io(message = "Permission denied: $path", cause = cause)

        /** A generic I/O failure not covered by more specific types. */
        public data class General(
            override val message: String,
            override val cause: Throwable? = null,
        ) : Io(message, cause)
    }

    // -------------------------------------------------------------------------
    // Network errors
    // -------------------------------------------------------------------------

    /** A network operation failed. */
    public sealed class Network(
        override val message: String,
        override val cause: Throwable? = null,
    ) : VertexError(message, cause) {

        /** No network connectivity available. */
        public data class NoConnectivity(
            override val cause: Throwable? = null,
        ) : Network(message = "No network connectivity", cause = cause)

        /** The server returned an unexpected HTTP status code. */
        public data class HttpError(
            val statusCode: Int,
            val url: String,
            override val cause: Throwable? = null,
        ) : Network(message = "HTTP $statusCode from $url", cause = cause)

        /** The server response could not be parsed. */
        public data class ParseError(
            val url: String,
            override val cause: Throwable? = null,
        ) : Network(message = "Failed to parse response from $url", cause = cause)

        /** A timeout occurred waiting for a network response. */
        public data class Timeout(
            val url: String,
            override val cause: Throwable? = null,
        ) : Network(message = "Request timed out: $url", cause = cause)
    }

    // -------------------------------------------------------------------------
    // Database errors
    // -------------------------------------------------------------------------

    /** A Room database operation failed. */
    public sealed class Database(
        override val message: String,
        override val cause: Throwable? = null,
    ) : VertexError(message, cause) {

        /** A required record was not found in the database. */
        public data class NotFound(
            val entity: String,
            val id: String,
        ) : Database(message = "$entity with id=$id not found")

        /** A unique constraint was violated. */
        public data class ConstraintViolation(
            val detail: String,
            override val cause: Throwable? = null,
        ) : Database(message = "Database constraint violation: $detail", cause = cause)

        /** A generic database failure. */
        public data class General(
            override val message: String,
            override val cause: Throwable? = null,
        ) : Database(message, cause)
    }

    // -------------------------------------------------------------------------
    // Security errors
    // -------------------------------------------------------------------------

    /** A security or permissions check failed. */
    public sealed class Security(
        override val message: String,
        override val cause: Throwable? = null,
    ) : VertexError(message, cause) {

        /** A capability required for the operation has not been granted. */
        public data class CapabilityNotGranted(
            val capability: String,
            val pluginPackageName: String,
        ) : Security(message = "Capability '$capability' not granted to '$pluginPackageName'")

        /** A cryptographic signature verification failed. */
        public data class SignatureVerificationFailed(
            val detail: String,
            override val cause: Throwable? = null,
        ) : Security(message = "Signature verification failed: $detail", cause = cause)

        /** An authentication / biometric check failed. */
        public data class AuthenticationFailed(
            override val message: String = "Authentication failed",
            override val cause: Throwable? = null,
        ) : Security(message, cause)
    }

    // -------------------------------------------------------------------------
    // PTY / process errors
    // -------------------------------------------------------------------------

    /** A PTY or shell process operation failed. */
    public sealed class Process(
        override val message: String,
        override val cause: Throwable? = null,
    ) : VertexError(message, cause) {

        /** The shell binary could not be spawned. */
        public data class SpawnFailed(
            val shellPath: String,
            override val cause: Throwable? = null,
        ) : Process(message = "Failed to spawn shell: $shellPath", cause = cause)

        /** The process exited with a non-zero code. */
        public data class NonZeroExit(
            val exitCode: Int,
            val command: String,
        ) : Process(message = "Command '$command' exited with code $exitCode")

        /** An I/O operation on the PTY file descriptor failed. */
        public data class PtyIoError(
            override val message: String,
            override val cause: Throwable? = null,
        ) : Process(message, cause)
    }

    // -------------------------------------------------------------------------
    // Validation errors
    // -------------------------------------------------------------------------

    /** User input or data failed validation. */
    public data class Validation(
        val field: String,
        override val message: String,
    ) : VertexError(message)

    // -------------------------------------------------------------------------
    // Plugin errors
    // -------------------------------------------------------------------------

    /** A plugin lifecycle or communication error. */
    public sealed class Plugin(
        override val message: String,
        override val cause: Throwable? = null,
    ) : VertexError(message, cause) {

        /** The plugin APK failed signature or integrity verification. */
        public data class InvalidSignature(
            val packageName: String,
            override val cause: Throwable? = null,
        ) : Plugin(message = "Invalid signature for plugin: $packageName", cause = cause)

        /** Binding to the plugin's service failed. */
        public data class BindingFailed(
            val packageName: String,
            override val cause: Throwable? = null,
        ) : Plugin(message = "Failed to bind to plugin service: $packageName", cause = cause)

        /** The plugin reported an internal error. */
        public data class PluginReportedError(
            val packageName: String,
            override val message: String,
        ) : Plugin(message)
    }

    // -------------------------------------------------------------------------
    // Catch-all
    // -------------------------------------------------------------------------

    /** An unexpected, unclassified error. Wraps a [cause] exception. */
    public data class Unexpected(
        override val message: String = "An unexpected error occurred",
        override val cause: Throwable? = null,
    ) : VertexError(message, cause)
}
