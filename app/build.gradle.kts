import dev.detekt.gradle.Detekt
import org.gradle.api.tasks.testing.Test
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.detekt)
    jacoco
}

val releaseStoreFile = providers.environmentVariable("SIGNING_STORE_FILE")
val releaseStorePassword = providers.environmentVariable("SIGNING_STORE_PASSWORD")
val releaseKeyAlias = providers.environmentVariable("SIGNING_KEY_ALIAS")
val releaseKeyPassword = providers.environmentVariable("SIGNING_KEY_PASSWORD")
val releaseSigningInputs = mapOf(
    "SIGNING_STORE_FILE" to releaseStoreFile,
    "SIGNING_STORE_PASSWORD" to releaseStorePassword,
    "SIGNING_KEY_ALIAS" to releaseKeyAlias,
    "SIGNING_KEY_PASSWORD" to releaseKeyPassword,
)
val configuredReleaseSigningInputs = releaseSigningInputs.filterValues { it.isPresent }

check(configuredReleaseSigningInputs.isEmpty() || configuredReleaseSigningInputs.size == releaseSigningInputs.size) {
    val missing = (releaseSigningInputs.keys - configuredReleaseSigningInputs.keys).sorted()
    "Release signing is partially configured. Missing: ${missing.joinToString()}."
}
check(configuredReleaseSigningInputs.values.none { it.orNull.isNullOrBlank() }) {
    "Release signing environment variables must not be blank."
}

val hasReleaseSigning = configuredReleaseSigningInputs.isNotEmpty()

android {
    namespace = "com.signswipe.korea"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.signswipe.korea"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    if (hasReleaseSigning) {
        signingConfigs {
            create("release") {
                storeFile = rootProject.file(releaseStoreFile.get())
                storePassword = releaseStorePassword.get()
                keyAlias = releaseKeyAlias.get()
                keyPassword = releaseKeyPassword.get()
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isDebuggable = true
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        animationsDisabled = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

composeCompiler {
    reportsDestination = layout.buildDirectory.dir("reports/compose")
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.files("config/detekt/detekt.yml"))
    parallel = true
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

tasks.withType<Test>().configureEach {
    extensions.configure<JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

tasks.register<JacocoReport>("jacocoDebugReport") {
    dependsOn("testDebugUnitTest")

    executionData.from(
        fileTree(layout.buildDirectory).include(
            "jacoco/testDebugUnitTest.exec",
            "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec",
        ),
    )
    classDirectories.from(
        fileTree(
            layout.buildDirectory.dir(
                "intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes",
            ),
        ) {
            exclude("**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/*Test*.*")
        },
    )
    sourceDirectories.from(files("src/main/kotlin", "src/main/java"))

    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}

tasks.withType<Detekt>().configureEach {
    jvmTarget = "17"
    reports {
        html.required.set(true)
        checkstyle.required.set(true)
        sarif.required.set(true)
        markdown.required.set(false)
    }
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":application"))
    implementation(project(":adapters"))
    implementation(project(":presentation"))
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.runtime.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}
