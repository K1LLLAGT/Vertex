package com.vertex.terminal.data.database.internal.convert

import androidx.room.TypeConverter

/**
 * Room type converters for the Vertex database.
 *
 * Room's column types are limited to `TEXT`, `INTEGER`, `REAL`, `BLOB`, and `NULL`.
 * These converters bridge between Kotlin types and those primitives.
 *
 * All entity fields are already expressed as primitives (`Long`, `String`, `Int`, `Boolean`)
 * so no converters are needed for them. This class exists to satisfy [VertexDatabase]'s
 * `@TypeConverters` declaration and to provide future converters without a schema migration.
 */
internal class Converters {

    // -------------------------------------------------------------------------
    // Nullable Long
    // -------------------------------------------------------------------------

    /**
     * Converts a nullable [Long] to a nullable [Long] for Room storage.
     * Room handles nullable Long columns natively, but explicit converters
     * make the null handling explicit and testable.
     */
    @TypeConverter
    fun fromNullableLong(value: Long?): Long? = value

    @TypeConverter
    fun toNullableLong(value: Long?): Long? = value

    // -------------------------------------------------------------------------
    // Nullable Int
    // -------------------------------------------------------------------------

    /**
     * Converts a nullable [Int] to a nullable [Long] for Room INTEGER column storage
     * (Room stores Kotlin Int as INTEGER / 64-bit under the hood; explicit converters
     * make the nullable case roundtrip correctly on all API levels).
     */
    @TypeConverter
    fun fromNullableInt(value: Int?): Long? = value?.toLong()

    @TypeConverter
    fun toNullableInt(value: Long?): Int? = value?.toInt()
}
