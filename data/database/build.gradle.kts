plugins {
    id("vertex.android.library")
    id("vertex.android.room")
    id("vertex.android.hilt")
}

android {
    namespace = "com.vertex.terminal.data.database"
}

dependencies {
    implementation(projects.core)
    implementation(libs.kotlinx.coroutines.android)
}
