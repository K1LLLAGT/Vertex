plugins {
    id("vertex.android.library.compose")
    id("vertex.android.hilt")
}

android {
    namespace = "com.vertex.terminal.ui.appshell"
}

dependencies {
    api(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(projects.core)
    implementation(projects.engine.terminalView)
    implementation(projects.platform.androidIntegration)
    implementation(projects.platform.services)
    implementation(projects.ui.theme)
}
