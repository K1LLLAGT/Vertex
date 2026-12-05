import androidx.room.gradle.RoomExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * Convention plugin for modules that use Room.
 *
 * Configures:
 * - Room Gradle plugin for schema export
 * - KSP for Room annotation processing
 * - Schema export directory at <module>/schemas/
 * - Room runtime, ktx, compiler and testing dependencies
 */
public class VertexAndroidRoomPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("androidx.room")
                apply("com.google.devtools.ksp")
            }

            extensions.configure<RoomExtension> {
                // Export schema JSON alongside source; committed to git for migration review
                schemaDirectory("$projectDir/schemas")
            }

            dependencies {
                val libs = extensions.getByType(org.gradle.api.artifacts.VersionCatalogsExtension::class.java)
                    .named("libs")

                add("implementation", libs.findLibrary("room-runtime").get())
                add("implementation", libs.findLibrary("room-ktx").get())
                add("ksp", libs.findLibrary("room-compiler").get())
                add("testImplementation", libs.findLibrary("room-testing").get())
            }
        }
    }
}
