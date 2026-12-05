package com.vertex.terminal.buildlogic

/**
 * The architectural layer of a Gradle project, derived from its path.
 *
 * Ranks follow docs/project-structure/02-gradle-layout.md §7: a project may depend only on
 * projects of a strictly lower rank, except that foundation, platform, engine and data modules
 * may depend on siblings in their own layer. Feature modules never depend on each other, and
 * `:sdk:` modules depend on no Vertex project at all because they are published.
 */
internal enum class ModuleLayer(val rank: Int, val allowsSiblingDependencies: Boolean) {
    FOUNDATION(rank = 1, allowsSiblingDependencies = true),
    DATA(rank = 2, allowsSiblingDependencies = true),
    ENGINE(rank = 3, allowsSiblingDependencies = true),
    PLATFORM(rank = 4, allowsSiblingDependencies = true),
    FEATURE(rank = 5, allowsSiblingDependencies = false),
    UI(rank = 6, allowsSiblingDependencies = false),
    APP(rank = 7, allowsSiblingDependencies = false),
    TEST_ONLY(rank = Int.MAX_VALUE, allowsSiblingDependencies = true),
    ;

    internal companion object {
        /** Returns the layer for [projectPath], or `null` when the path matches no known layer. */
        fun of(projectPath: String): ModuleLayer? = when {
            projectPath == ":app" -> APP
            projectPath == ":core" -> FOUNDATION
            projectPath == ":ui:theme" -> FOUNDATION
            projectPath.startsWith(":sdk:") -> FOUNDATION
            projectPath.startsWith(":data:") -> DATA
            projectPath.startsWith(":engine:") -> ENGINE
            projectPath.startsWith(":platform:") -> PLATFORM
            projectPath.startsWith(":feature:") -> FEATURE
            projectPath.startsWith(":ui:") -> UI
            projectPath == ":testing" -> TEST_ONLY
            projectPath == ":benchmark" -> TEST_ONLY
            else -> null
        }
    }
}
