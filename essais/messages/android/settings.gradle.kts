// Projet séparé : l'application de la famille n'en dépend pas et n'est pas touchée.
pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "messages-essai"
include(":core")
if (System.getenv("SANS_ANDROID") == null) include(":app")
