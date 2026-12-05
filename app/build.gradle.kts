plugins {
    id("vertex.android.application")
    id("vertex.android.hilt")
}

dependencies {
    implementation(projects.core)
    implementation(projects.data.database)
    implementation(projects.engine.pty)
    implementation(projects.engine.shell)
    implementation(projects.engine.terminalView)
    implementation(projects.platform.services)
    implementation(projects.ui.theme)
    implementation(projects.ui.appShell)
    implementation(libs.androidx.activity.compose)
    implementation(libs.hilt.navigation.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
}
