import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

/**
 * Convention plugin for the :app module.
 *
 * Configures:
 * - Application ID com.vertex.terminal
 * - compileSdk 37, targetSdk 28, minSdk 34 (ADR-002)
 * - R8 full mode in release
 * - noCompress for bootstrap zip
 * - arm64-v8a only ABI
 * - No debug suffix on application ID (ADR-018)
 * - Disables ExpiredTargetSdkVersion lint check with justification (ADR-002:
 *   targetSdk=28 is intentional — it suppresses Storage and Overlay permission prompts
 *   that do not apply to a sandboxed terminal; this is reviewed and approved)
 */
public class VertexAndroidApplicationPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("com.android.application")
                apply("org.jetbrains.kotlin.android")
                apply("org.jetbrains.kotlin.plugin.compose")
            }

            extensions.configure<ApplicationExtension> {
                compileSdk = 37

                defaultConfig {
                    applicationId = "com.vertex.terminal"
                    minSdk = 34
                    targetSdk = 28
                    versionCode = 1
                    versionName = "1.0.0"
                    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

                    ndk {
                        abiFilters += "arm64-v8a"
                    }

                    // Bootstrap archive must not be re-compressed
                    androidResources {
                        noCompress += "zip"
                    }
                }

                buildTypes {
                    getByName("debug") {
                        isDebuggable = true
                        isMinifyEnabled = false
                        isShrinkResources = false
                        // No application ID suffix (ADR-018)
                    }
                    getByName("release") {
                        isDebuggable = false
                        isMinifyEnabled = true
                        isShrinkResources = true
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            "proguard-rules.pro",
                        )
                        signingConfig = signingConfigs.findByName("release")
                    }
                    create("benchmark") {
                        initWith(getByName("release"))
                        isDebuggable = false
                        isMinifyEnabled = true
                        isShrinkResources = false
                        signingConfig = signingConfigs.getByName("debug")
                        matchingFallbacks += listOf("release")
                    }
                }

                buildFeatures {
                    compose = true
                    buildConfig = true
                }

                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_21
                    targetCompatibility = JavaVersion.VERSION_21
                }

                testOptions {
                    unitTests {
                        isIncludeAndroidResources = true
                        all { test ->
                            test.useJUnitPlatform()
                        }
                    }
                }

                lint {
                    // ADR-002: targetSdk=28 is intentional for a sandboxed terminal
                    disable += "ExpiredTargetSdkVersion"
                    abortOnError = false
                }
            }

            extensions.configure<KotlinAndroidProjectExtension> {
                explicitApi()

                compilerOptions {
                    jvmTarget.set(JvmTarget.JVM_21)
                    freeCompilerArgs.addAll(
                        "-Xjvm-default=all",
                        "-opt-in=kotlin.RequiresOptIn",
                    )
                }
            }

            tasks.withType<Test>().configureEach {
                useJUnitPlatform()
            }
        }
    }
}
