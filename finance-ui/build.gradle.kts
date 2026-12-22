import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.plugins.ExtensionAware
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    kotlin("plugin.compose")
    kotlin("plugin.serialization")
    id("org.jetbrains.compose")
}

val includeAndroidTarget = rootProject.name == "FinanceManager"
if (includeAndroidTarget) {
    apply(plugin = "com.android.kotlin.multiplatform.library")
}

composeCompiler {
    stabilityConfigurationFiles.add(layout.projectDirectory.file("compose_stability.conf"))
}

kotlin {
    jvm("desktop") {
        compilations.all {
            compileTaskProvider.configure {
                compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
            }
        }
    }

    if (includeAndroidTarget) {
        (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("androidLibrary") {
            namespace = "com.samiy.financemanager.shared.ui"
            compileSdk {
                version = release(37) {
                    minorApiLevel = 1
                }
            }
            minSdk = 26
            withHostTestBuilder {}
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":finance-core"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
        }
        named("desktopMain").dependencies {
            implementation(libs.compose.desktop.common)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
