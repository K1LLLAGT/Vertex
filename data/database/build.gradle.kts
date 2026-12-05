plugins {
    alias(libs.plugins.vertex.android.library)
    alias(libs.plugins.vertex.android.room)
    alias(libs.plugins.vertex.android.hilt)
}

android {
    // The Room Gradle plugin also adds the exported schemas to the instrumented-test assets,
    // which is where MigrationTestHelper reads every version from.
    namespace = "com.vertex.terminal.data.database"
}

dependencies {
    api(projects.core)
    implementation(libs.kotlinx.coroutines.core)

    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.kotlin.test)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
