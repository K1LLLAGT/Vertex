package com.vertex.terminal.data.database.internal.convert

/**
 * Room type converters for the Vertex database.
 *
 * All entity fields are expressed as primitives Room understands natively
 * (`Long`, `String`, `Int`, `Boolean`, nullable variants). No converters are
 * needed in v1; this class is retained so [com.vertex.terminal.data.database.api.VertexDatabase]'s
 * `@TypeConverters` declaration has a stable target — adding a future converter
 * here requires no schema migration or database annotation change.
 */
internal class Converters
