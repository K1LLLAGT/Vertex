package com.vertex.terminal.buildlogic

import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/**
 * Applies the Kotlin settings every Vertex module shares: JVM 21 bytecode, strict explicit
 * API mode (public surface must be declared on purpose) and progressive language features.
 */
internal fun Project.configureKotlin() {
    extensions.configure<KotlinProjectExtension> {
        explicitApi()
    }
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(VertexBuildConstants.JVM_TARGET)
        }
    }
    tasks.withType<KotlinCompilationTask<*>>().configureEach {
        compilerOptions {
            progressiveMode.set(true)
            freeCompilerArgs.add("-Xjsr305=strict")
        }
    }
}
