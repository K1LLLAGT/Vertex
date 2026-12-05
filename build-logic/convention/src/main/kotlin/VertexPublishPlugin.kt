import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.get

/**
 * Convention plugin for :sdk:plugin-api.
 *
 * Configures maven-publish to publish the plugin API library under
 * coordinates: com.vertex.terminal:plugin-api:<version>
 *
 * This module is published for external plugin authors to depend on.
 */
public class VertexPublishPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("maven-publish")
            }

            // Defer until after the android library plugin has set up its components
            afterEvaluate {
                extensions.configure<PublishingExtension> {
                    publications {
                        create<MavenPublication>("release") {
                            from(components["release"])

                            groupId = "com.vertex.terminal"
                            artifactId = "plugin-api"
                            version = project.version.toString().takeIf { it != "unspecified" } ?: "0.1.0"

                            pom {
                                name.set("Vertex Plugin API")
                                description.set("Public API surface for Vertex terminal plugins.")
                                url.set("https://github.com/K1LLLAGT/Vertex")
                                licenses {
                                    license {
                                        name.set("MIT License")
                                        url.set("https://opensource.org/licenses/MIT")
                                    }
                                }
                            }
                        }
                    }

                    repositories {
                        maven {
                            name = "GitHubPackages"
                            url = uri("https://maven.pkg.github.com/K1LLLAGT/Vertex")
                            credentials {
                                username = System.getenv("GITHUB_ACTOR") ?: ""
                                password = System.getenv("GITHUB_TOKEN") ?: ""
                            }
                        }
                    }
                }
            }
        }
    }
}
