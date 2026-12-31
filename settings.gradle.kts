pluginManagement {
    // The D8/R8 inside AGP 8.13 reads Kotlin up to 2.3; Kotlin 2.4 wants R8 9.1.29 or later, with any AGP from 8.5.2:
    // https://developer.android.com/build/kotlin-support (how to replace it: the README of R8).
    buildscript {
        repositories {
            google()
            mavenCentral()
        }
        dependencies { classpath("com.android.tools:r8:9.1.57") }
    }
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

rootProject.name = "Durus"
include(":app")
include(":core")
include(":testing")
// The start, measured on a phone: only when asked (docs/refonte/VITESSE.md).
if (providers.gradleProperty("benchmark").isPresent) include(":benchmark")
