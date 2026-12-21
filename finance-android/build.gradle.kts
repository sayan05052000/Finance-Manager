plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt.android) apply false
    alias(libs.plugins.google.services) apply false
}

val kotlinMetaVersion = libs.versions.kotlin.get()
allprojects {
    configurations.configureEach {
        resolutionStrategy.force("org.jetbrains.kotlin:kotlin-metadata-jvm:$kotlinMetaVersion")
    }
}

val configuredBuildRoot = findProperty("project.buildDir")?.toString()?.takeIf { it.isNotBlank() }
    ?: System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() && rootDir.absolutePath.contains("OneDrive", ignoreCase = true) }?.let { "$it/FinanceManagerBuild" }
if (!configuredBuildRoot.isNullOrBlank()) {
    allprojects {
        layout.buildDirectory.set(file("$configuredBuildRoot/${project.name}"))
    }
}
