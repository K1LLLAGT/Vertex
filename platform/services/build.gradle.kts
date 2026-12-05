plugins {
    id("vertex.android.library")
    id("vertex.android.hilt")
}

android {
    namespace = "com.vertex.terminal.platform.services"
}

dependencies {
    implementation(projects.core)
    implementation(projects.data.database)
    implementation(projects.engine.pty)
    implementation(projects.engine.shell)
    implementation(libs.kotlinx.coroutines.android)
}
