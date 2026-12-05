plugins {
    alias(libs.plugins.vertex.jvm.library)
}

dependencies {
    testImplementation(libs.kotlin.test)
    testImplementation(libs.junit4)
}

tasks.withType<Test>().configureEach {
    useJUnit()
}
