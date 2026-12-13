// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.compose.multiplatform) apply false
}
// Surface build failures as GitHub Actions annotations so they are visible
// without admin log access (public repo). Harmless locally.
gradle.buildFinished {
    val failure = result.failure
    if (failure != null && System.getenv("GITHUB_ACTIONS") == "true") {
        val details = generateSequence(failure) { it.cause }
            .joinToString("\n--- caused by ---\n") { it.message ?: it.toString() }
            .take(6000)
            .replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
        println("::error title=Build failure::$details")
    }
}
