import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency

/**
 * Convention plugin applied only to the root project.
 *
 * At configuration time it validates that no module depends on a module
 * in a higher architectural layer, and that no two :feature:* modules
 * depend on each other.
 *
 * Layer ranks (higher number = higher in the stack):
 *   7  :app
 *   6  :ui:* (except :ui:theme)
 *   5  :feature:*
 *   4  :platform:*
 *   3  :engine:*
 *   2  :data:*
 *   1  :core, :ui:theme, :sdk:*
 *   0  :testing, :benchmark  (test-only, excluded from enforcement)
 */
public class VertexLayerRulesPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        // Validate after all projects have been evaluated so all dependencies are declared
        target.gradle.projectsEvaluated {
            target.subprojects.forEach { project ->
                validateLayerRules(project)
            }
        }
    }

    private fun layerOf(path: String): Int = when {
        path == ":app" -> 7
        path.startsWith(":ui:") && path != ":ui:theme" -> 6
        path.startsWith(":feature:") -> 5
        path.startsWith(":platform:") -> 4
        path.startsWith(":engine:") -> 3
        path.startsWith(":data:") -> 2
        path == ":core" || path == ":ui:theme" || path.startsWith(":sdk:") -> 1
        path == ":testing" || path == ":benchmark" -> 0
        else -> -1
    }

    private fun validateLayerRules(project: Project) {
        val projectPath = project.path
        val projectLayer = layerOf(projectPath)

        // Skip test-only modules and modules with unknown layers
        if (projectLayer <= 0) return

        val testConfigurations = setOf(
            "testImplementation",
            "androidTestImplementation",
            "testRuntimeOnly",
            "debugImplementation",
        )

        project.configurations.forEach { config ->
            // Skip test configurations — they may depend on :testing
            if (config.name in testConfigurations) return@forEach

            config.dependencies
                .filterIsInstance<ProjectDependency>()
                .forEach { dep ->
                    val depPath = dep.dependencyProject.path
                    val depLayer = layerOf(depPath)

                    if (depLayer <= 0) return@forEach

                    // Rule 1: no dependency on a higher layer
                    if (depLayer > projectLayer) {
                        error(
                            "Layer violation: $projectPath (layer $projectLayer) depends on " +
                                "$depPath (layer $depLayer) in configuration '${config.name}'. " +
                                "Only downward dependencies are allowed.",
                        )
                    }

                    // Rule 2: no cross-feature dependencies
                    if (projectPath.startsWith(":feature:") && depPath.startsWith(":feature:")) {
                        error(
                            "Layer violation: feature module $projectPath must not depend on " +
                                "another feature module $depPath. " +
                                "Route shared logic through :platform:* or :data:* instead.",
                        )
                    }
                }
        }
    }
}
