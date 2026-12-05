plugins {
    id("vertex.android.library")
    id("vertex.android.library.compose")
}

android {
    namespace = "com.vertex.terminal.engine.view"
}

dependencies {
    api(projects.core)
    api(projects.engine.terminal)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.customview)
}
