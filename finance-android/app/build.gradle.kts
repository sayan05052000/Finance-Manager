import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
}

findProperty("project.buildDir")?.toString()?.takeIf { it.isNotBlank() }?.let { extDir ->
    layout.buildDirectory.set(file("$extDir/${project.name}"))
}

val localProps = Properties().apply {
    val localPropsFile = rootProject.file("local.properties")
    if (localPropsFile.exists()) {
        localPropsFile.inputStream().use { load(it) }
    }
}
val gasUrl: String = localProps.getProperty(
    "GAS_URL",
    "https://script.google.com/macros/s/AKfycbxf7IJ4H37TBhZBl4Jids7zZnZ-lJYW2gfu1fRH4nwgTdHvamO2uKklCbw75dzaMXQq/exec"
)
val gasApiSecret: String = localProps.getProperty("GAS_API_SECRET", "")
val authorizedEmail: String = localProps.getProperty("AUTHORIZED_EMAIL", "samiyasti@gmail.com")
val googleWebClientId: String = localProps.getProperty("GOOGLE_WEB_CLIENT_ID", "") ?: System.getenv("GOOGLE_WEB_CLIENT_ID") ?: ""
val configuredSdk: Int = (findProperty("FINMNGR_TARGET_SDK") as? String)?.toIntOrNull() ?: 36

val releaseStoreFile: String? = localProps.getProperty("RELEASE_STORE_FILE") ?: System.getenv("RELEASE_STORE_FILE")
val releaseStorePassword: String? = localProps.getProperty("RELEASE_STORE_PASSWORD") ?: System.getenv("RELEASE_STORE_PASSWORD")
val releaseKeyAlias: String? = localProps.getProperty("RELEASE_KEY_ALIAS") ?: System.getenv("RELEASE_KEY_ALIAS")
val releaseKeyPassword: String? = localProps.getProperty("RELEASE_KEY_PASSWORD") ?: System.getenv("RELEASE_KEY_PASSWORD")

android {
    namespace = "com.samiy.financemanager"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    buildFeatures {
        buildConfig = true
        viewBinding = false
        compose = true
    }

    signingConfigs {
        if (!releaseStoreFile.isNullOrBlank() && file(releaseStoreFile).exists()) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = releaseStorePassword ?: ""
                keyAlias = releaseKeyAlias ?: ""
                keyPassword = releaseKeyPassword ?: ""
            }
        }
    }

    androidResources {
        localeFilters += listOf("en")
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "META-INF/*.kotlin_module",
                "DebugProbesKt.bin",
                "kotlin-tooling-metadata.json"
            )
        }
    }

    defaultConfig {
        applicationId = "com.samiy.financemanager"
        minSdk = 26
        targetSdk = configuredSdk
        versionCode = 103
        versionName = "8.10.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "GAS_URL", "\"$gasUrl\"")
        buildConfigField("String", "GAS_API_SECRET", "\"$gasApiSecret\"")
        buildConfigField("String", "AUTHORIZED_EMAIL", "\"$authorizedEmail\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // Fall back to the existing debug keystore when no RELEASE_STORE_FILE is provided so
            // installed devices upgrade in-place seamlessly while shipping the R8-minified APK.
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.findByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

composeCompiler {
    stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("../finance-ui/compose_stability.conf"))
}

dependencies {
    implementation(project(":finance-core"))
    implementation(project(":finance-ui"))
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.profileinstaller)
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.material)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.biometric)

    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.play.services.auth)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}
