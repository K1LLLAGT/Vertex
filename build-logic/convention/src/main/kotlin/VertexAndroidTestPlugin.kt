import com.android.build.api.dsl.TestExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

/**
 * Convention plugin for the :benchmark module.
 *
 * Uses the com.android.test plugin type which allows the module to target :app
 * and run Macrobenchmark / baseline profile generation.
 */
public class VertexAndroidTestPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("com.android.test")
                apply("org.jetbrains.kotlin.android")
            }

            extensions.configure<TestExtension> {
                compileSdk = 37

                defaultConfig {
                    minSdk = 34
                    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

                    ndk {
                        abiFilters += "arm64-v8a"
                    }
                }

                buildTypes {
                    create("benchmark") {
                        isDebuggable = false
                        signingConfig = signingConfigs.getByName("debug")
                        matchingFallbacks += listOf("release")
                    }
                }

                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_21
                    targetCompatibility = JavaVersion.VERSION_21
                }

                targetProjectPath = ":app"
            }

            extensions.configure<KotlinAndroidProjectExtension> {
                explicitApi()

                compilerOptions {
                    jvmTarget.set(JvmTarget.JVM_21)
                }
            }

            dependencies {
                val libs = extensions.getByType(org.gradle.api.artifacts.VersionCatalogsExtension::class.java)
                    .named("libs")

                add("implementation", libs.findLibrary("androidx-benchmark-macro").get())
                add("implementation", libs.findLibrary("androidx-test-runner").get())
                add("implementation", libs.findLibrary("androidx-test-ext-junit").get())
                add("implementation", libs.findLibrary("androidx-profileinstaller").get())
            }
        }
    }
}
