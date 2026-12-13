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

// Surface build failures in the Actions job summary / annotations so they are
// visible without admin log access (public repo). Harmless locally.
gradle.buildFinished {
    val failure = result.failure
    if (failure != null && System.getenv("GITHUB_ACTIONS") == "true") {
        val details = generateSequence(failure) { it.cause }
            .joinToString("\n--- caused by ---\n") { it.message ?: it.toString() }
            .take(12000)
        System.getenv("GITHUB_STEP_SUMMARY")?.let { path ->
            java.io.File(path).appendText("## Build failure\n```\n" + details + "\n```\n")
        }
        val escaped = details.take(6000)
            .replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
        System.out.println("::error title=Build failure::" + escaped)
        System.out.flush()
    }
}
