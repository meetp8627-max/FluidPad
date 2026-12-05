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
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "FluidPad"

// Iris UI kit (Markus-Q/ColorOS-17-Jetpack-Compose, Apache-2.0), vendored as source modules
include(":iris-core", ":iris-effects", ":iris-navigation", ":iris-buttons", ":iris-inputs", ":iris-content", ":iris-popups", ":iris-ui")
include(":app")
