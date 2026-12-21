import java.util.Properties

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    application
}

dependencies {
    implementation(project(":finance-core"))
    implementation(project(":finance-ui"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.jna)
    implementation(libs.jna.platform)
    testImplementation(libs.junit)
}

val externalBuildRoot = findProperty("project.buildDir")?.toString()?.takeIf { it.isNotBlank() }
    ?: System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() && rootDir.absolutePath.contains("OneDrive", ignoreCase = true) }
        ?.let { "$it/FinanceManagerWindows" }
if (!externalBuildRoot.isNullOrBlank()) {
    allprojects {
        val segment = if (project == rootProject) "root" else project.name
        layout.buildDirectory.set(file("$externalBuildRoot/$segment"))
    }
}

val localPropsFile = rootProject.file("../finance-android/local.properties")
val localProps = Properties().apply {
    if (localPropsFile.exists()) {
        localPropsFile.inputStream().use { load(it) }
    }
}
val winGoogleClientId: String = localProps.getProperty("WINDOWS_GOOGLE_CLIENT_ID")?.trim()
    ?: System.getenv("FINMNGR_GOOGLE_CLIENT_ID")?.trim().orEmpty()
val winGoogleClientSecret: String = localProps.getProperty("WINDOWS_GOOGLE_CLIENT_SECRET")?.trim()
    ?: System.getenv("FINMNGR_GOOGLE_CLIENT_SECRET")?.trim().orEmpty()

val generatedOAuthResDir = layout.buildDirectory.dir("generated/oauthResources")
val generateOAuthDefaultsTask = tasks.register("generateOAuthDefaults") {
    outputs.dir(generatedOAuthResDir)
    inputs.property("winGoogleClientId", winGoogleClientId)
    inputs.property("winGoogleClientSecret", winGoogleClientSecret)
    doLast {
        val dir = generatedOAuthResDir.get().asFile
        dir.mkdirs()
        val p = Properties()
        if (winGoogleClientId.isNotBlank()) p.setProperty("googleClientId", winGoogleClientId)
        if (winGoogleClientSecret.isNotBlank()) p.setProperty("googleClientSecret", winGoogleClientSecret)
        file("$dir/finmngr-oauth-defaults.properties").outputStream().use {
            p.store(it, "Generated Windows OAuth defaults from local.properties")
        }
    }
}

sourceSets.main.get().resources.srcDir(generatedOAuthResDir)
tasks.named("processResources") { dependsOn(generateOAuthDefaultsTask) }

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

application {
    mainClass.set("com.samiy.financemanager.desktop.MainKt")
}

tasks.named<Sync>("installDist") {
    eachFile {
        if (relativePath.segments.firstOrNull() == "lib" && name.endsWith(".jar")) {
            val normalized = file.absolutePath.replace('\\', '/')
            if (normalized.contains("/org.jetbrains.compose.runtime/")) {
                name = "jb-$name"
            }
        }
    }
}
