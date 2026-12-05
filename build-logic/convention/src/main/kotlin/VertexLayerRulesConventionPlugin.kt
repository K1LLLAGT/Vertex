import com.vertex.terminal.buildlogic.ModuleLayer
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency

/**
 * Fails the build when a project dependency breaks Vertex's layer rules
 * (docs/architecture/03-dependency-graph.md §2). Applied to the root project only.
 *
 * The check runs once all projects are evaluated, at configuration time, so it also holds
 * when results come from the configuration cache: a cached configuration was checked when it
 * was produced.
 */
public class VertexLayerRulesConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        require(target == target.rootProject) {
            "vertex.layer-rules must be applied to the root project only"
        }
        target.gradle.projectsEvaluated {
            val violations = rootProject.subprojects.flatMap { project -> violationsOf(project) }
            if (violations.isNotEmpty()) {
                throw GradleException(
                    buildString {
                        appendLine("Module layer rules violated:")
                        violations.forEach { appendLine("  - $it") }
                        append("See docs/architecture/03-dependency-graph.md §2.")
                    },
                )
            }
        }
    }

    private fun violationsOf(project: Project): List<String> {
        if (project.buildFile.exists().not()) return emptyList()
        val fromLayer = ModuleLayer.of(project.path)
            ?: return listOf("${project.path} has no layer; add it to ModuleLayer")
        return project.configurations
            .filter { it.name in CHECKED_CONFIGURATIONS }
            .flatMap { configuration ->
                configuration.dependencies.withType(ProjectDependency::class.java).mapNotNull { dependency ->
                    violationOf(project.path, fromLayer, dependency.path, configuration.name)
                }
            }
            .distinct()
    }

    private fun violationOf(
        fromPath: String,
        fromLayer: ModuleLayer,
        toPath: String,
        configurationName: String,
    ): String? {
        val toLayer = ModuleLayer.of(toPath)
            ?: return "$fromPath -> $toPath ($configurationName): $toPath has no layer"
        return when {
            toLayer == ModuleLayer.TEST_ONLY ->
                "$fromPath -> $toPath ($configurationName): test-only modules are allowed only in test configurations"
            fromLayer == ModuleLayer.TEST_ONLY -> null
            fromPath.startsWith(":sdk:") ->
                "$fromPath -> $toPath ($configurationName): published SDK modules may not depend on Vertex modules"
            toLayer.rank > fromLayer.rank ->
                "$fromPath -> $toPath ($configurationName): ${fromLayer.name} may not depend on higher layer ${toLayer.name}"
            toLayer == fromLayer && !fromLayer.allowsSiblingDependencies ->
                "$fromPath -> $toPath ($configurationName): ${fromLayer.name} modules may not depend on each other"
            else -> null
        }
    }

    private companion object {
        /** Production classpath configurations; test configurations may reach `:testing`. */
        val CHECKED_CONFIGURATIONS: Set<String> = setOf("api", "implementation", "compileOnly", "runtimeOnly")
    }
}
