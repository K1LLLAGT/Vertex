plugins {
    id("vertex.android.library")
    id("vertex.android.hilt")
    id("vertex.android.native")
}

android {
    namespace = "com.vertex.terminal.engine.pty"

    defaultConfig {
        externalNativeBuild {
            cmake {
                arguments("-DANDROID_STL=none")
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.31"
        }
    }
}

dependencies {
    api(projects.core)
}
