// Pure Kotlin: an `import android.*` does not compile here (invariant I1 of docs/refonte/ARCHITECTURE.md).
plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
    application
}

application { mainClass.set("com.durus.core.catalog.CliKt") }

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
    api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}

// ArchitectureTest reads the source code of every module: run it again when any of them changes.
tasks.test {
    inputs.files(fileTree(rootDir) { include("*/src/main/**/*.kt") }).withPropertyName("allSources")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
