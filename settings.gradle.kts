pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Flutter add-to-app (AAR mode): the Service Catalogue module is built with
        // scripts/build_flutter_aar.sh into this local Maven repo...
        maven(url = uri("flutter_catalogue/build/host/outputs/repo"))
        // ...and its Flutter engine artifacts come from here.
        maven("https://storage.googleapis.com/download.flutter.io")
    }
}

rootProject.name = "ServeEasy Ops"
include(":app")
