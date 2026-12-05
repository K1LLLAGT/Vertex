plugins {
    `kotlin-dsl`
}

group = "com.vertex.terminal.buildlogic"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.hilt.gradlePlugin)
    compileOnly(libs.room.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("jvmLibrary") {
            id = "vertex.jvm.library"
            implementationClass = "VertexJvmLibraryConventionPlugin"
        }
        register("androidLibrary") {
            id = "vertex.android.library"
            implementationClass = "VertexAndroidLibraryConventionPlugin"
        }
        register("androidHilt") {
            id = "vertex.android.hilt"
            implementationClass = "VertexAndroidHiltConventionPlugin"
        }
        register("androidRoom") {
            id = "vertex.android.room"
            implementationClass = "VertexAndroidRoomConventionPlugin"
        }
        register("layerRules") {
            id = "vertex.layer-rules"
            implementationClass = "VertexLayerRulesConventionPlugin"
        }
    }
}
