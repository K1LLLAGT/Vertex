package com.vertex.terminal.buildlogic

import org.gradle.api.JavaVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/**
 * SDK levels and toolchain targets shared by every Vertex module.
 *
 * The values are fixed by ADR-002 (SDK levels) and ADR-019 (toolchain) in
 * `docs/architecture/08-decision-records.md`.
 */
internal object VertexBuildConstants {
    const val COMPILE_SDK: Int = 37
    const val MIN_SDK: Int = 34
    const val TARGET_SDK: Int = 28
    const val ABI: String = "arm64-v8a"
    const val JDK_VERSION: Int = 21
    val JAVA_VERSION: JavaVersion = JavaVersion.VERSION_21
    val JVM_TARGET: JvmTarget = JvmTarget.JVM_21
}
