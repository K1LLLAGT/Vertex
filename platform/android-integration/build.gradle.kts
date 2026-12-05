plugins {
    id("vertex.android.library")
    id("vertex.android.hilt")
    id("vertex.android.library.compose")
}

android {
    namespace = "com.vertex.terminal.platform.integration"
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(projects.core)
    implementation(projects.engine.terminal)
    implementation(projects.engine.terminalView)
    implementation(projects.engine.pty)
    implementation(projects.platform.services)
}
