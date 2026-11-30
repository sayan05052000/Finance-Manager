plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.kapt) apply false
    alias(libs.plugins.hilt.android) apply false
    alias(libs.plugins.google.services) apply false
}

allprojects {
    layout.buildDirectory.set(file("C:/Users/samiy/AppData/Local/Temp/FinanceManagerBuild/${project.name}"))
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}
