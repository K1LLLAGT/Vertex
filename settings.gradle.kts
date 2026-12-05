pluginManagement {
    includeBuild("build-logic")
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
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "Vertex"

// Core
include(":core")

// Engine
include(":engine:terminal")
include(":engine:terminal-view")
include(":engine:pty")
include(":engine:shell")

// Data
include(":data:database")
include(":data:storage")
include(":data:settings")
include(":data:logs")

// Platform
include(":platform:security")
include(":platform:services")
include(":platform:notifications")
include(":platform:android-integration")

// Features
include(":feature:file-manager")
include(":feature:package-manager")
include(":feature:plugin-system")
include(":feature:backup")
include(":feature:updater")
include(":feature:analytics")

// UI
include(":ui:theme")
include(":ui:app-shell")

// SDK
include(":sdk:plugin-api")

// Test infrastructure
include(":testing")
include(":benchmark")

// Application
include(":app")
