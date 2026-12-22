plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.nyx.spatial"
    compileSdk = 36

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    defaultConfig {
        applicationId = "com.nyx.spatial"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    buildFeatures {
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    testImplementation(libs.junit)
}

tasks.register("verifyProjectConfiguration") {
    group = "verification"
    description = "Checks the initial Android application identity and permission baseline."

    doLast {
        check(android.defaultConfig.applicationId == "com.nyx.spatial") {
            "The application id must remain com.nyx.spatial."
        }

        val manifestFile = layout.projectDirectory.file("src/main/AndroidManifest.xml").asFile
        val manifestText = manifestFile.readText()
        val cameraPermission = Regex(
            """<uses-permission[^>]+android:name=["']android\.permission\.CAMERA["']"""
        )
        check(!cameraPermission.containsMatchIn(manifestText)) {
            "Camera permission must only be added with the AR onboarding implementation."
        }
    }
}

tasks.configureEach {
    if (name == "preBuild") {
        dependsOn("verifyProjectConfiguration")
    }
}
