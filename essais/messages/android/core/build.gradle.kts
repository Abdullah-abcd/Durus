plugins { id("org.jetbrains.kotlin.jvm") }
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
dependencies {
    // Sur le téléphone, tink-android et org.json du système fournissent les mêmes classes.
    compileOnly("com.google.crypto.tink:tink:1.24.0")
    compileOnly("org.json:json:20250517")
    testImplementation("com.google.crypto.tink:tink:1.24.0")
    testImplementation("org.json:json:20250517")
    testImplementation(kotlin("test"))
}
tasks.test { useJUnitPlatform(); environment("SERVEUR", System.getenv("SERVEUR") ?: ""); outputs.upToDateWhen { false }
    testLogging { events("passed", "failed", "skipped"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } }
