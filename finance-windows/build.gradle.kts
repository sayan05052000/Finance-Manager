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
    implementation(libs.compose.desktop.windows.x64)
    implementation(libs.compose.material3)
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
    val outDir = generatedOAuthResDir
    val clientId = winGoogleClientId
    val clientSecret = winGoogleClientSecret
    outputs.dir(outDir)
    inputs.property("winGoogleClientId", clientId)
    inputs.property("winGoogleClientSecret", clientSecret)
    doLast {
        val dir = outDir.get().asFile
        dir.mkdirs()
        val p = Properties()
        if (clientId.isNotBlank()) p.setProperty("googleClientId", clientId)
        if (clientSecret.isNotBlank()) p.setProperty("googleClientSecret", clientSecret)
        dir.resolve("finmngr-oauth-defaults.properties").outputStream().use {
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
