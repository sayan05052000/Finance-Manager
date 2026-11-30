dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "FinanceManagerWindows"
include(":finance-core")
project(":finance-core").projectDir = file("../finance-core")
