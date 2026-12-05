package com.vertex.terminal.data.database.api.store

import com.vertex.terminal.core.api.id.ProfileId
import com.vertex.terminal.core.api.result.Outcome
import com.vertex.terminal.data.database.api.model.ProfileDraft
import com.vertex.terminal.data.database.api.model.ProfileRecord
import kotlinx.coroutines.flow.Flow

/**
 * Persistent shell profiles.
 *
 * Invariant: once at least one profile exists, exactly one is the default. The first profile
 * created becomes the default, and deleting the default promotes the oldest remaining profile.
 */
public interface ProfileStore {

    /** All profiles ordered by name, updated whenever any profile changes. */
    public fun observeProfiles(): Flow<List<ProfileRecord>>

    /** The profile with [id], or `null` if it does not exist. */
    public suspend fun get(id: ProfileId): ProfileRecord?

    /** The default profile, or `null` when no profile exists. */
    public suspend fun getDefault(): ProfileRecord?

    /** Validates and stores a new profile. */
    public suspend fun create(draft: ProfileDraft): Outcome<ProfileRecord, ProfileError>

    /** Validates and replaces the editable fields of the profile with [id]. */
    public suspend fun update(id: ProfileId, draft: ProfileDraft): Outcome<ProfileRecord, ProfileError>

    /** Makes the profile with [id] the default. */
    public suspend fun setDefault(id: ProfileId): Outcome<Unit, ProfileError>

    /** Deletes the profile with [id]. Sessions opened with it keep their history with no profile. */
    public suspend fun delete(id: ProfileId): Outcome<Unit, ProfileError>
}

/** Why a profile operation was refused. */
public sealed interface ProfileError {
    /** No profile has the requested identifier. */
    public data object NotFound : ProfileError

    /** The name is empty or only whitespace. */
    public data object NameBlank : ProfileError

    /** The name is longer than [ProfileRules.MAX_NAME_LENGTH] characters. */
    public data object NameTooLong : ProfileError

    /** Another profile already uses this name (compared case-insensitively). */
    public data class NameInUse(public val name: String) : ProfileError

    /** A shell or directory path is not absolute. */
    public data class PathNotAbsolute(public val path: String) : ProfileError

    /** An environment variable name is not a valid POSIX name, or appears twice. */
    public data class InvalidVariableName(public val name: String) : ProfileError

    /** An environment variable value contains a NUL character, which cannot be passed to a process. */
    public data class InvalidVariableValue(public val name: String) : ProfileError
}

/** Validation limits applied by [ProfileStore]. */
public object ProfileRules {
    /** Maximum profile name length in characters. */
    public const val MAX_NAME_LENGTH: Int = 64
}
