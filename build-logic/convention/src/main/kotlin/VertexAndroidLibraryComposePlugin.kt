import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * Convention plugin that adds Jetpack Compose to an Android library module.
 *
 * Always applied on top of [VertexAndroidLibraryPlugin].
 */
public class VertexAndroidLibraryComposePlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("vertex.android.library")
                apply("org.jetbrains.kotlin.plugin.compose")
            }

            extensions.configure<LibraryExtension> {
                buildFeatures {
                    compose = true
                }
            }

            dependencies {
                val libs = extensions.getByType(org.gradle.api.artifacts.VersionCatalogsExtension::class.java)
                    .named("libs")

                val bom = platform(libs.findLibrary("compose-bom").get())
                add("implementation", bom)
                add("androidTestImplementation", bom)

                add("implementation", libs.findBundle("compose").get())
                add("debugImplementation", libs.findLibrary("compose-ui-tooling").get())
                add("debugImplementation", libs.findLibrary("compose-ui-test-manifest").get())
                add("androidTestImplementation", libs.findLibrary("compose-ui-test-junit4").get())
            }
        }
    }
}
