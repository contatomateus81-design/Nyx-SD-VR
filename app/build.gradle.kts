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
    implementation(libs.activity)
    implementation(libs.camera.core)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    testImplementation(libs.junit)
}

tasks.register("verifyProjectConfiguration") {
    group = "verification"
    description = "Checks the Android application identity and camera permission configuration."

    doLast {
        check(android.defaultConfig.applicationId == "com.nyx.spatial") {
            "The application id must remain com.nyx.spatial."
        }

        val manifestText = layout.projectDirectory
            .file("src/main/AndroidManifest.xml")
            .asFile
            .readText()

        check(
            Regex(
                """<uses-permission[^>]+android:name=["']android.permission.CAMERA["']"""
            ).containsMatchIn(manifestText)
        ) {
            "The camera permission must be declared for the user-initiated capture flow."
        }

        check(!manifestText.contains("com.google.ar.core")) {
            "The application must not depend on ARCore."
        }
    }
}

tasks.configureEach {
    if (name == "preBuild") {
        dependsOn("verifyProjectConfiguration")
    }
}
