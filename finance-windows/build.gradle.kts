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
    implementation("com.google.code.gson:gson:2.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.8.1")
    implementation("net.java.dev.jna:jna:5.14.0")
    testImplementation("junit:junit:4.13.2")
}

val externalBuildRoot = findProperty("project.buildDir")?.toString()
if (!externalBuildRoot.isNullOrBlank()) {
    allprojects {
        val segment = if (project == rootProject) "root" else project.name
        layout.buildDirectory.set(file("$externalBuildRoot/$segment"))
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

application {
    mainClass.set("com.samiy.financemanager.desktop.MainKt")
}
