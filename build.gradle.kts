// The root project holds no code. Plugins are declared here with `apply false` so every
// module resolves them from the same classloader, and the layer rules are enforced once
// for the whole build (docs/project-structure/02-gradle-layout.md §7).
plugins {
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.vertex.layer.rules)
}
