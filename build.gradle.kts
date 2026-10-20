plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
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
