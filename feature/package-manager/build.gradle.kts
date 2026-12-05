plugins {
    id("vertex.android.library")
    id("vertex.android.hilt")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.vertex.terminal.feature.packagemanager"
}

dependencies {
    implementation(projects.core)
    implementation(projects.data.database)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
}
