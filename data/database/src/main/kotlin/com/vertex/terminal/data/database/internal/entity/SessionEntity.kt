package com.vertex.terminal.data.database.internal.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sessions",
    indices = [Index(value = ["profile_id"]), Index(value = ["sort_order"])],
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profile_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
)
internal data class SessionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "profile_id")
    val profileId: String?,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "working_directory")
    val workingDirectory: String?,
    @ColumnInfo(name = "state")
    val state: String,
    @ColumnInfo(name = "exit_code")
    val exitCode: Int?,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "last_active_at")
    val lastActiveAt: Long,
)
