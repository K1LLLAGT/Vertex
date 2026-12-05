# Keep all Room entity classes so R8 does not remove fields that Room maps via reflection.
-keep class com.vertex.terminal.data.database.internal.entity.** { *; }

# Keep DAO interfaces — Room generates implementations at compile time via KSP,
# but the generated classes reference the interface by name.
-keep interface com.vertex.terminal.data.database.api.** { *; }

# Keep the RoomDatabase subclass used by the DI module.
-keep class com.vertex.terminal.data.database.api.VertexDatabase { *; }
