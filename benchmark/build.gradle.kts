// Measures the start on an Android phone, virtual or real, and writes the list of the classes it uses first (baseline and
// startup profile). Only with -Pbenchmark (settings.gradle.kts): the ordinary builds never see it. docs/refonte/VITESSE.md
plugins {
    id("com.android.test")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.durus.benchmark"
    compileSdk = 36
    defaultConfig {
        minSdk = 28
        targetSdk = 35
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // The virtual phone of GitHub: its times compare two builds, they are not those of a real phone.
        testInstrumentationRunnerArguments["androidx.benchmark.suppressErrors"] = "EMULATOR"
    }
    buildTypes { create("release") { isDebuggable = true; signingConfig = signingConfigs.getByName("debug") } }
    targetProjectPath = ":app"
    experimentalProperties["android.experimental.self-instrumenting"] = true
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

androidComponents { beforeVariants(selector().all()) { it.enable = it.buildType == "release" } }

dependencies {
    implementation("androidx.benchmark:benchmark-macro-junit4:1.5.0")
    implementation("androidx.test.ext:junit:1.3.0")
    implementation("androidx.test.uiautomator:uiautomator:2.4.1")
}
