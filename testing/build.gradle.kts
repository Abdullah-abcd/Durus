// Fake YouTube, sample data and old databases for the tests (docs/refonte/ARCHITECTURE.md §9). Never in the APK.
plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    api(project(":core"))
    api("com.squareup.okhttp3:mockwebserver:4.12.0")
}
