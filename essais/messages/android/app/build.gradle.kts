import java.net.URI

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// -Pserveur=https://…  -PcleEssai=true : fausse clé d'accès pour les téléphones virtuels, jamais pour la famille.

val serveur = (findProperty("serveur") as String?) ?: "http://10.0.2.2:8797"
val cleEssai = (findProperty("cleEssai") as String?) == "true"

android {
    namespace = "fr.durus.essai.messages"
    compileSdk = 35
    defaultConfig {
        applicationId = "fr.durus.essai.messages"
        minSdk = 28
        targetSdk = 35
        versionCode = 6
        versionName = "essai-6"
        buildConfigField("String", "SERVEUR", "\"$serveur\"")
        buildConfigField("boolean", "CLE_ESSAI", "$cleEssai")
        // -Prelais=turn:… : relais local, pour que deux téléphones virtuels puissent s'appeler. Vide pour la famille.
        buildConfigField("String", "RELAIS", "\"${findProperty("relais") ?: ""}\"")
        manifestPlaceholders["clair"] = serveur.startsWith("http://").toString()
        manifestPlaceholders["schema"] = URI(serveur).scheme
        manifestPlaceholders["hote"] = URI(serveur).host
    }
    buildFeatures { buildConfig = true }
    // Essai seulement : la version « release » est signée avec la clé locale, hors du dépôt. Jamais pour la famille telle quelle.
    // Les appels ajoutent du code par type de processeur : ceux des vrais téléphones, plus celui des virtuels en debug.
    buildTypes {
        release { signingConfig = signingConfigs.getByName("debug"); ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") } }
        debug { ndk { abiFilters += "x86_64" } }
    }
    packaging { jniLibs { useLegacyPackaging = true } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    lint { checkReleaseBuilds = false; abortOnError = false }
    packaging { resources.excludes += setOf("META-INF/*.kotlin_module", "META-INF/versions/**") }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":core"))
    implementation("io.github.webrtc-sdk:android:150.7871.10")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("com.google.crypto.tink:tink-android:1.24.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
}
