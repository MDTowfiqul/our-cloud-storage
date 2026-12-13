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
// Toolchain provisioning plugin removed: builds use the installed JDK (CI: 21).
@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenLocal {
            content { includeModule("androidx.media3", "media3-decoder-ffmpeg") }
        }
        google()
        mavenCentral()
        maven("https://jitpack.io") {
            content {
                includeGroup("com.github.tdlibx")
            }
        }
        maven("https://mvn.mchv.eu/repository/mchv/") {
            content {
                includeGroup("it.tdlight")
            }
        }
    }
}

rootProject.name = "OurCloudStorage"
include(":android")
include(":shared")
// Phase 1 is Android-only; desktop module kept in tree but not built.
// include(":desktop")
include(":ui")
