pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("../finance-android/gradle/libs.versions.toml"))
        }
    }
}
rootProject.name = "FinanceManagerWindows"
include(":finance-core")
project(":finance-core").projectDir = file("../finance-core")
include(":finance-ui")
project(":finance-ui").projectDir = file("../finance-ui")
