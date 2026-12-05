package com.vertex.terminal.data.database.internal.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Persistent representation of a shell launch profile.
 *
 * Each profile encodes a complete shell invocation: binary path, arguments,
 * environment variable overrides, and starting directory.  Exactly one profile
 * is flagged [isDefault]; the DAO enforces this invariant via a transaction.
 *
 * [args] is stored as a JSON array string (e.g. `["--login", "-i"]`).
 * [envOverrides] is stored as a JSON object string (e.g. `{"TERM":"xterm-256color"}`).
 */
@Entity(
    tableName = "shell_profiles",
    indices = [Index(value = ["name"], unique = true)],
)
internal data class ShellProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val shellPath: String,
    /** JSON array of extra arguments passed to the shell binary. */
    val args: String,
    /** JSON object of environment variable overrides applied before exec. */
    val envOverrides: String,
    val workingDirectory: String,
    val isDefault: Boolean,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)
