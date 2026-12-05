import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.project

/**
 * Convention plugin for :feature:* modules.
 *
 * Applies android library + compose + hilt and adds the standard
 * dependencies that every feature module requires: :core, :ui:theme,
 * lifecycle, ViewModel, Hilt-navigation-compose.
 */
public class VertexAndroidFeaturePlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("vertex.android.library.compose")
                apply("vertex.android.hilt")
            }

            dependencies {
                val libs = extensions.getByType(org.gradle.api.artifacts.VersionCatalogsExtension::class.java)
                    .named("libs")

                add("implementation", project(":core"))
                add("implementation", project(":ui:theme"))

                add("implementation", libs.findBundle("lifecycle").get())
                add("implementation", libs.findLibrary("hilt-navigation-compose").get())
                add("implementation", libs.findLibrary("androidx-navigation-compose").get())
            }
        }
    }
}
