// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.compose.multiplatform) apply false
}

// CI diagnostics: record compile/test task progress and test failures in the
// Actions job summary (visible without admin log access). Harmless locally.
allprojects {
    tasks.configureEach {
        val taskName = name
        if (taskName.contains("compile", ignoreCase = true) ||
            taskName.contains("test", ignoreCase = true) ||
            taskName.contains("ksp", ignoreCase = true)
        ) {
            doFirst {
                System.getenv("GITHUB_STEP_SUMMARY")?.let { summaryPath ->
                    java.io.File(summaryPath).appendText("- started " + taskName + "\n")
                }
            }
        }
        if (this is Test) {
            afterTest { desc, result ->
                if (result.resultType == org.gradle.api.tasks.testing.TestResult.ResultType.FAILURE) {
                    System.getenv("GITHUB_STEP_SUMMARY")?.let { summaryPath ->
                        java.io.File(summaryPath).appendText(
                            "## Test failure: " + desc.className + "." + desc.name + "\n```\n" +
                                (result.exception?.stackTraceToString() ?: "no exception") + "\n```\n"
                        )
                    }
                }
            }
        }
    }
}
