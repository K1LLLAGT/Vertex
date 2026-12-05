import androidx.room.gradle.RoomExtension
import com.google.devtools.ksp.gradle.KspExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType

/**
 * Adds Room on KSP and exports every schema version to `<module>/schemas`, where it is
 * committed so migrations can be reviewed and tested (docs/project-structure/01 §4).
 *
 * Room generates Java sources here (`room.generateKotlin=false`): Vertex keeps entities and
 * DAOs `internal` to the database module, and Java code sees Kotlin `internal` types as public,
 * so the generated implementation compiles without widening their visibility.
 */
public class VertexAndroidRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.google.devtools.ksp")
            pluginManager.apply("androidx.room")
            extensions.configure<RoomExtension> {
                schemaDirectory("$projectDir/schemas")
            }
            extensions.configure<KspExtension> {
                arg("room.generateKotlin", "false")
            }
            val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
            dependencies {
                add("implementation", libs.findLibrary("room-runtime").get())
                add("implementation", libs.findLibrary("room-ktx").get())
                add("ksp", libs.findLibrary("room-compiler").get())
                add("androidTestImplementation", libs.findLibrary("room-testing").get())
            }
        }
    }
}
