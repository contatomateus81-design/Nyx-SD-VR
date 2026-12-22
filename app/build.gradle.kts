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
    implementation(libs.arcore)
    testImplementation(libs.junit)
}

tasks.register("verifyProjectConfiguration") {
    group = "verification"
    description = "Checks the Android application identity and AR manifest configuration."

    doLast {
        check(android.defaultConfig.applicationId == "com.nyx.spatial") {
            "The application id must remain com.nyx.spatial."
        }

        val manifestText = layout.projectDirectory
            .file("src/main/AndroidManifest.xml")
            .asFile
            .readText()

        val cameraPermission = Regex(
            """<uses-permission[^>]+android:name=["']android\.permission\.CAMERA["']"""
        )
        check(cameraPermission.containsMatchIn(manifestText)) {
            "The AR experience must declare camera permission for its user-initiated flow."
        }

        check(
            Regex(
                """<meta-data[^>]+android:name=["']com\.google\.ar\.core["'][^>]+android:value=["']optional["']"""
            ).containsMatchIn(manifestText)
        ) {
            "ARCore must remain optional so unsupported devices can open the compatibility screen."
        }
    }
}

tasks.configureEach {
    if (name == "preBuild") {
        dependsOn("verifyProjectConfiguration")
    }
}
