import java.util.Properties

plugins {
    kotlin("jvm") version "2.0.21"
    kotlin("multiplatform") version "2.0.21" apply false
    kotlin("plugin.compose") version "2.0.21"
    kotlin("plugin.serialization") version "2.0.21"
    id("org.jetbrains.compose") version "1.7.0"
    application
}

dependencies {
    implementation(project(":finance-core"))
    implementation(project(":finance-ui"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.8.1")
    implementation("net.java.dev.jna:jna:5.14.0")
    implementation("net.java.dev.jna:jna-platform:5.14.0")
    testImplementation("junit:junit:4.13.2")
}

val externalBuildRoot = findProperty("project.buildDir")?.toString()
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
