pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "FinanceManager"
include(":app")
include(":finance-core")
project(":finance-core").projectDir = file("../finance-core")
include(":finance-ui")
project(":finance-ui").projectDir = file("../finance-ui")
