import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Convention plugin for the :engine:pty module which contains native C code.
 *
 * Configures:
 * - NDK r28 (28.2.13676358)
 * - CMake 3.31
 * - 16 KB max page size alignment (-Wl,-z,max-page-size=16384)
 * - Branch Target Identification / Pointer Authentication (-mbranch-protection=standard)
 * - Stack protector (-fstack-protector-strong)
 * - FORTIFY_SOURCE (-D_FORTIFY_SOURCE=2)
 * - Full RELRO (-Wl,-z,relro,-z,now)
 * - Debug symbols stripped in release, retained in release artifacts for crash symbolication
 */
public class VertexAndroidNativePlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            extensions.configure<LibraryExtension> {
                ndkVersion = "28.2.13676358"

                defaultConfig {
                    externalNativeBuild {
                        cmake {
                            arguments(
                                "-DANDROID_STL=c++_static",
                                "-DANDROID_ARM_NEON=TRUE",
                            )
                            cFlags(
                                "-fstack-protector-strong",
                                "-D_FORTIFY_SOURCE=2",
                                "-mbranch-protection=standard",
                            )
                            cppFlags(
                                "-fstack-protector-strong",
                                "-D_FORTIFY_SOURCE=2",
                                "-mbranch-protection=standard",
                            )
                        }
                    }
                }

                externalNativeBuild {
                    cmake {
                        path = project.file("src/main/cpp/CMakeLists.txt")
                        version = "3.31"
                    }
                }

                buildTypes {
                    getByName("release") {
                        externalNativeBuild {
                            cmake {
                                // Link flags for security hardening and 16 KB page alignment
                                cFlags(
                                    "-Wl,-z,max-page-size=16384",
                                    "-Wl,-z,relro",
                                    "-Wl,-z,now",
                                )
                            }
                        }
                        // Strip debug symbols from the library but retain them as a side artifact
                        ndk {
                            debugSymbolLevel = "FULL"
                        }
                    }
                    getByName("debug") {
                        externalNativeBuild {
                            cmake {
                                cFlags("-g3")
                            }
                        }
                    }
                }

                packaging {
                    jniLibs {
                        // Compress native libraries in the APK (< 6 MB)
                        useLegacyPackaging = false
                    }
                }
            }
        }
    }
}
