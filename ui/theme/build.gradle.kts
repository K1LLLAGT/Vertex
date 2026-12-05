plugins {
    id("vertex.android.library.compose")
}

android {
    namespace = "com.vertex.terminal.ui.theme"
}

dependencies {
    api(platform(libs.compose.bom))
    api(libs.compose.material3)
    api(libs.compose.ui)
    api(libs.compose.foundation)
}
