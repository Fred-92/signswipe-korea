plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.detekt) apply false
}

allprojects {
    dependencyLocking {
        lockAllConfigurations()
    }
}

tasks.register<Exec>("verifyArchitecture") {
    group = "verification"
    description = "Fails when the project module graph violates the approved dependency direction."
    val pythonCommand = if (System.getProperty("os.name").startsWith("Windows")) "python" else "python3"
    inputs.file(layout.projectDirectory.file("tools/verify_architecture.py"))
    inputs.files(fileTree(layout.projectDirectory) { include("*/build.gradle.kts") })
    commandLine(pythonCommand, "tools/verify_architecture.py")
}

tasks.register<Exec>("validateContent") {
    group = "verification"
    description = "Validates card locales, deck mappings, rights metadata, and asset checksums."
    val pythonCommand = if (System.getProperty("os.name").startsWith("Windows")) "python" else "python3"
    inputs.files(fileTree(layout.projectDirectory.dir("adapters/src/main/assets")))
    inputs.file(layout.projectDirectory.file("tools/validate_content.py"))
    commandLine(pythonCommand, "tools/validate_content.py")
}
