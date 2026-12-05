plugins {
    id("vertex.android.library")
    id("vertex.android.hilt")
}

android {
    namespace = "com.vertex.terminal.data.settings"
}

dependencies {
    implementation(projects.core)
    implementation(libs.datastore.preferences)
}
