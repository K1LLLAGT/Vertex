plugins {
    id("vertex.jvm.library")
    // KSP for Hilt annotation processing on the JVM module
    alias(libs.plugins.ksp)
}

dependencies {
    // Hilt runtime — provides @Module, @InstallIn, @Provides annotations.
    // hilt-android carries the annotation jar as a transitive dependency and
    // is the standard way to consume Hilt even in a pure-JVM module that
    // declares Hilt modules.
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.kotlinx.coroutines.core)
}
