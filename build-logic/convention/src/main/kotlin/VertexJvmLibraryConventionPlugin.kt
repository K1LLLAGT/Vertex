import com.vertex.terminal.buildlogic.VertexBuildConstants
import com.vertex.terminal.buildlogic.configureKotlin
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.kotlin.dsl.configure

/**
 * Convention for pure Kotlin/JVM modules (`:core`, `:engine:terminal`): no Android
 * dependency, so their tests run on the JVM in seconds.
 */
public class VertexJvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")
            extensions.configure<JavaPluginExtension> {
                toolchain.languageVersion.set(JavaLanguageVersion.of(VertexBuildConstants.JDK_VERSION))
            }
            configureKotlin()
        }
    }
}
