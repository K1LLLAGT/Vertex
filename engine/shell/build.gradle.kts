plugins {
    id("vertex.android.library")
    id("vertex.android.hilt")
}

android {
    namespace = "com.vertex.terminal.engine.shell"
}

dependencies {
    api(projects.core)
    api(projects.engine.pty)
}
