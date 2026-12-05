import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
}

group = "com.vertex.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
    }
}

dependencies {
    compileOnly(libs.plugins.android.application.map { create(it.pluginId, it.version.requiredVersion) })
    compileOnly(libs.plugins.android.library.map { create(it.pluginId, it.version.requiredVersion) })
    compileOnly(libs.plugins.android.test.map { create(it.pluginId, it.version.requiredVersion) })
    compileOnly(libs.plugins.kotlin.jvm.map { create(it.pluginId, it.version.requiredVersion) })
    compileOnly(libs.plugins.kotlin.android.map { create(it.pluginId, it.version.requiredVersion) })
    compileOnly(libs.plugins.compose.compiler.map { create(it.pluginId, it.version.requiredVersion) })
    compileOnly(libs.plugins.ksp.map { create(it.pluginId, it.version.requiredVersion) })
    compileOnly(libs.plugins.hilt.map { create(it.pluginId, it.version.requiredVersion) })
    compileOnly(libs.plugins.room.map { create(it.pluginId, it.version.requiredVersion) })
    compileOnly(libs.plugins.protobuf.map { create(it.pluginId, it.version.requiredVersion) })
}

gradlePlugin {
    plugins {
        register("vertexJvmLibrary") {
            id = "vertex.jvm.library"
            implementationClass = "VertexJvmLibraryPlugin"
        }
        register("vertexAndroidLibrary") {
            id = "vertex.android.library"
            implementationClass = "VertexAndroidLibraryPlugin"
        }
        register("vertexAndroidLibraryCompose") {
            id = "vertex.android.library.compose"
            implementationClass = "VertexAndroidLibraryComposePlugin"
        }
        register("vertexAndroidFeature") {
            id = "vertex.android.feature"
            implementationClass = "VertexAndroidFeaturePlugin"
        }
        register("vertexAndroidApplication") {
            id = "vertex.android.application"
            implementationClass = "VertexAndroidApplicationPlugin"
        }
        register("vertexAndroidHilt") {
            id = "vertex.android.hilt"
            implementationClass = "VertexAndroidHiltPlugin"
        }
        register("vertexAndroidRoom") {
            id = "vertex.android.room"
            implementationClass = "VertexAndroidRoomPlugin"
        }
        register("vertexAndroidNative") {
            id = "vertex.android.native"
            implementationClass = "VertexAndroidNativePlugin"
        }
        register("vertexAndroidTest") {
            id = "vertex.android.test"
            implementationClass = "VertexAndroidTestPlugin"
        }
        register("vertexPublish") {
            id = "vertex.publish"
            implementationClass = "VertexPublishPlugin"
        }
        register("vertexLayerRules") {
            id = "vertex.layer-rules"
            implementationClass = "VertexLayerRulesPlugin"
        }
    }
}
