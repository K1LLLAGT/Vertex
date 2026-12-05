package com.vertex.terminal.data.database.internal.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Persistent representation of a terminal session.
 *
 * A session maps 1-to-1 with a PTY process while it is alive.
 * When the process exits the session is kept for history (scrollback, exit code)
 * but [isActive] becomes `false`.
 *
 * [profileId] is a soft reference — the shell profile may be deleted while
 * sessions that used it still exist in history. No foreign-key constraint is
 * applied deliberately to preserve audit history.
 */
@Entity(tableName = "sessions")
internal data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** References [ShellProfileEntity.id]; no FK constraint — history must survive profile deletion. */
    val profileId: Long,
    val title: String,
    val createdAtMs: Long,
    val lastActiveAtMs: Long,
    val isActive: Boolean,
    val workingDirectory: String,
    /** PID of the shell process, or -1 when the process is not running. */
    val pid: Int,
    /** Exit code of the shell process, or null while the process is still running. */
    val exitCode: Int?,
    val scrollbackLines: Int,
)
