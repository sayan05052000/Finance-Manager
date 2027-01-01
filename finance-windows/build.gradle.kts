import java.util.Properties

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.ksp)
    application
}

val proguardConfig = configurations.create("proguardConfig")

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
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.sqlite.bundled)
    ksp(libs.androidx.room.compiler)
    proguardConfig("com.guardsquare:proguard-base:7.10.0")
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
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

application {
    mainClass.set("com.samiy.financemanager.desktop.MainKt")
}

ksp {
    arg("room.generateKotlin", "true")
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

tasks.withType<Test>().configureEach {
    systemProperty("finmngr.visualTestsDir", layout.buildDirectory.dir("visual-tests").get().asFile.absolutePath)
}

/**
 * Runs ProGuard 7.10.0 on the staged `installDist` app jars (`FinanceManagerWindows`, `finance-ui`, `finance-core`)
 * to shrink unused classes, fields, and metadata before `jpackage` bundles the Windows installer.
 */
tasks.register<JavaExec>("shrinkAppJars") {
    group = "distribution"
    description = "Shrinks Finance Manager app JARs using ProGuard 7.10.0 for a leaner Windows bundle."
    dependsOn("installDist")
    classpath = proguardConfig
    mainClass.set("proguard.ProGuard")

    val distLibDir = layout.buildDirectory.dir("install/FinanceManagerWindows/lib")
    val outDir = layout.buildDirectory.dir("proguard-out")
    val rulesFile = layout.projectDirectory.file("proguard-rules.pro")
    val javaLauncher = javaToolchains.launcherFor {
        languageVersion.set(JavaLanguageVersion.of(21))
    }

    doFirst {
        val libDir = distLibDir.get().asFile
        val dest = outDir.get().asFile
        if (dest.exists()) dest.deleteRecursively()
        dest.mkdirs()

        val appJarPrefixes = listOf("FinanceManagerWindows", "finance-ui", "finance-core")
        val allJars = libDir.listFiles { f -> f.isFile && f.extension == "jar" }?.sortedBy { it.name }.orEmpty()
        val inJars = allJars.filter { j -> appJarPrefixes.any { j.name.startsWith(it) } }
        val libJars = allJars - inJars.toSet()

        val javaHome = javaLauncher.get().metadata.installationPath.asFile

        val argsList = mutableListOf<String>()
        inJars.forEach { jar ->
            val outJar = dest.resolve(jar.name)
            argsList += "-injars"
            argsList += "'${jar.absolutePath}'"
            argsList += "-outjars"
            argsList += "'${outJar.absolutePath}'"
        }
        val jmodsDir = javaHome.resolve("jmods")
        listOf(
            "java.base", "java.datatransfer", "java.desktop", "java.instrument", "java.logging",
            "java.net.http", "java.prefs", "java.sql", "jdk.crypto.ec", "jdk.httpserver", "jdk.unsupported"
        ).forEach { mod ->
            val modFile = jmodsDir.resolve("$mod.jmod")
            if (modFile.exists()) {
                argsList += "-libraryjars"
                argsList += "'${modFile.absolutePath}'(!**.jar;!module-info.class)"
            }
        }
        libJars.forEach { jar ->
            argsList += "-libraryjars"
            argsList += "'${jar.absolutePath}'"
        }
        argsList += "@${rulesFile.asFile.absolutePath}"
        args = argsList
    }

    doLast {
        val libDir = distLibDir.get().asFile
        val dest = outDir.get().asFile
        var beforeTotal = 0L
        var afterTotal = 0L
        dest.listFiles { f -> f.isFile && f.extension == "jar" }?.forEach { shrunk ->
            val target = libDir.resolve(shrunk.name)
            if (target.exists()) {
                beforeTotal += target.length()
                afterTotal += shrunk.length()
                shrunk.copyTo(target, overwrite = true)
            }
        }
        val beforeMb = String.format("%.2f", beforeTotal / (1024.0 * 1024.0))
        val afterMb = String.format("%.2f", afterTotal / (1024.0 * 1024.0))
        println("ProGuard shrunk app JARs: $beforeMb MB -> $afterMb MB")
    }
}
