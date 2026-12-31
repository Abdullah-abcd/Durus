plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
    id("androidx.room")
}

// Set by the GitHub workflow: -PversionCode=<run number> -PghRepo=<owner/repo>
val appVersionCode = (findProperty("versionCode") as String?)?.toIntOrNull() ?: 1
val ghRepo = (findProperty("ghRepo") as String?) ?: "OWNER/durus"
// StrictMode, for the trials on the virtual phone: -Pstrict=true. release.yml never sets it.
val strict = (findProperty("strict") as String?).toBoolean()
// R8 (smaller, faster code), only when asked: -PavecR8. Off until a real lesson was played with it on a real phone
// (trial channel, docs/refonte/VITESSE.md). Then: avecR8=true in gradle.properties.
val avecR8 = providers.gradleProperty("avecR8").map { it != "false" }.getOrElse(false)

android {
    namespace = "com.durus.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.durus.app"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = "1.0.$appVersionCode"
        buildConfigField("String", "GITHUB_REPO", "\"$ghRepo\"")
        buildConfigField("boolean", "STRICT", "$strict")
        buildConfigField("boolean", "APERCU", "false")
    }

    // The signing key is created by the GitHub workflow and protected by the
    // DURUS_KEY_PASSWORD repository secret. The password is never stored in the code.
    val keyPassword: String? = System.getenv("DURUS_KEY_PASSWORD")
    val keyFile = file("durus.jks")
    signingConfigs {
        create("release") {
            if (keyPassword != null && keyFile.exists()) {
                storeFile = keyFile
                storePassword = keyPassword
                keyAlias = "durus"
                this.keyPassword = keyPassword
            }
        }
    }

    // The throwaway key of the trial app. Without it the APK is not signed: never the family's key, never the test key.
    System.getenv("APERCU_KEYSTORE")?.let { path ->
        signingConfigs.create("apercu") {
            storeFile = file(path)
            storePassword = System.getenv("APERCU_PASSWORD")
            keyAlias = "essai"
            this.keyPassword = System.getenv("APERCU_PASSWORD")
        }
    }

    buildTypes {
        debug { buildConfigField("boolean", "STRICT", "true") }
        release {
            isMinifyEnabled = avecR8
            isShrinkResources = avecR8
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (keyPassword != null && keyFile.exists())
                signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
        // Trial build for the virtual phone (fake YouTube in src/essai). Another app id and the test key:
        // it can never replace the real app. build.yml publishes only assembleRelease.
        create("essai") {
            initWith(getByName("release"))
            applicationIdSuffix = ".essai"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
        // « Durus essai »: the hidden new interface, beside the real app, to try it on a real phone (scripts/apercu.sh).
        // Never updates itself, sends nothing, signed with a throwaway key kept outside the repository.
        create("apercu") {
            initWith(getByName("release"))
            applicationIdSuffix = ".apercu"
            versionNameSuffix = "-essai"
            buildConfigField("boolean", "APERCU", "true")
            signingConfig = signingConfigs.findByName("apercu")
            matchingFallbacks += "release"
        }
    }

    sourceSets["main"].assets.srcDir("$rootDir/data")
    // The catalogue carried by the trial app (catalogue.zip, built by scripts/apercu.sh, never in the repository).
    (findProperty("apercuAssets") as String?)?.let { dir -> sourceSets.maybeCreate("apercu").assets.srcDir(dir) }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        // Tests never write into the real box of problem reports.
        unitTests.all {
            it.systemProperty("durus.noReports", "1")
            // The message of a failed test in the log of GitHub too: a line number alone does not say which wait gave up.
            it.testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    packaging {
        resources.excludes += setOf(
            "META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*",
            "META-INF/*.kotlin_module", "META-INF/versions/**"
        )
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

composeCompiler {
    stabilityConfigurationFiles.add(layout.projectDirectory.file("compose_stability.conf"))
    // What Compose can skip, in app/build/compose: -PcomposeReports
    if (providers.gradleProperty("composeReports").isPresent) {
        reportsDestination = layout.buildDirectory.dir("compose")
        metricsDestination = layout.buildDirectory.dir("compose")
    }
}

// ArchitectureTest reads the source code of every module: run it again when any of them changes.
tasks.withType<Test>().configureEach {
    inputs.files(fileTree(rootDir) { include("*/src/main/**/*.kt") }).withPropertyName("allSources")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("robolectric.pixelCopyRenderMode", "hardware") // shadows and clipping as on a phone
    systemProperty("roborazzi.test.record", "true") // Ui2PicturesTest writes its pictures each time; nothing is compared by itself yet
}

// One JSON file per version of the Room database, kept in the repository (invariant I7).
room { schemaDirectory("$projectDir/schemas") }

dependencies {
    implementation(project(":core"))
    testImplementation(project(":testing"))
    // Real Android databases in the JVM tests (step B6).
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("androidx.media3:media3-test-utils:1.11.2")
    // The new screens (step B9), drawn and touched on the JVM; pictures in app/build/outputs/roborazzi.
    testImplementation(platform("androidx.compose:compose-bom:2026.06.01"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.63.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.63.0")

    // Ready for the next steps of the rebuild (docs/refonte/ARCHITECTURE.md §10), not used yet.
    implementation("androidx.room:room-runtime:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")
    implementation("androidx.datastore:datastore-preferences:1.2.1")
    implementation("androidx.navigation3:navigation3-runtime:1.2.2")
    implementation("androidx.navigation3:navigation3-ui:1.2.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-navigation3:2.10.0") // one ViewModel per screen of the stack

    // YouTube engine (same as NewPipe). Version kept up to date by the GitHub workflow.
    implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.27.3")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.4")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    implementation(platform("androidx.compose:compose-bom:2026.06.01")) // the last one that accepts compileSdk 36 (Compose 1.12 asks 37)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.media3:media3-exoplayer:1.11.2")
    implementation("androidx.media3:media3-exoplayer-dash:1.11.2")
    implementation("androidx.media3:media3-exoplayer-hls:1.11.2")
    implementation("androidx.media3:media3-session:1.11.2")
    implementation("androidx.media3:media3-muxer:1.11.2") // writes the small sounds of the cards
    implementation("androidx.media3:media3-ui:1.11.2")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    testImplementation("junit:junit:4.13.2")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-guava:1.9.0")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.documentfile:documentfile:1.0.1")
}
