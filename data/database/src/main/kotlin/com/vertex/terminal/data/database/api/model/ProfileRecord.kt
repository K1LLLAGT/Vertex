package com.vertex.terminal.data.database.api.model

import com.vertex.terminal.core.api.id.ProfileId

/**
 * A shell profile: what to run when a session opens and where.
 *
 * @property id stable identifier.
 * @property name unique, user-visible name.
 * @property shellPath absolute path of the shell to run, or `null` for the default login shell
 *   resolved by the shell module.
 * @property workingDirectory absolute start directory, or `null` for `$HOME`.
 * @property loginShell whether the shell starts as a login shell.
 * @property isDefault whether new sessions use this profile when none is chosen. Exactly one
 *   profile is the default once any profile exists.
 * @property environment variables added to the session environment, in insertion order.
 * @property createdAtEpochMillis creation time.
 * @property updatedAtEpochMillis last modification time.
 */
public data class ProfileRecord(
    public val id: ProfileId,
    public val name: String,
    public val shellPath: String?,
    public val workingDirectory: String?,
    public val loginShell: Boolean,
    public val isDefault: Boolean,
    public val environment: List<EnvironmentVariable>,
    public val createdAtEpochMillis: Long,
    public val updatedAtEpochMillis: Long,
)

/** One environment variable a profile adds to its sessions. */
public data class EnvironmentVariable(
    public val name: String,
    public val value: String,
)

/** The editable fields of a profile, used to create or update one. */
public data class ProfileDraft(
    public val name: String,
    public val shellPath: String?,
    public val workingDirectory: String?,
    public val loginShell: Boolean,
    public val environment: List<EnvironmentVariable>,
)
