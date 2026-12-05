import com.android.build.api.dsl.LibraryExtension
import com.vertex.terminal.buildlogic.VertexBuildConstants
import com.vertex.terminal.buildlogic.configureKotlin
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Convention for Android library modules: compileSdk 37, minSdk 34, arm64-v8a only,
 * Java 21 bytecode, and the shared Kotlin settings. Kotlin support comes from AGP's
 * built-in Kotlin, so the `org.jetbrains.kotlin.android` plugin is not applied.
 */
public class VertexAndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")
            extensions.configure<LibraryExtension> {
                compileSdk = VertexBuildConstants.COMPILE_SDK
                defaultConfig {
                    minSdk = VertexBuildConstants.MIN_SDK
                    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                    consumerProguardFiles("consumer-rules.pro")
                    ndk {
                        abiFilters += VertexBuildConstants.ABI
                    }
                }
                compileOptions {
                    sourceCompatibility = VertexBuildConstants.JAVA_VERSION
                    targetCompatibility = VertexBuildConstants.JAVA_VERSION
                }
                testOptions {
                    unitTests.isReturnDefaultValues = false
                }
            }
            configureKotlin()
        }
    }
}
