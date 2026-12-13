plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ktlint)
}

android {
    namespace = "com.dayscounter.screenshots"
    compileSdk {
        version =
            release(37) {
                minorApiLevel = 2
            }
    }

    targetProjectPath = ":app"

    defaultConfig {
        minSdk = 26
        targetSdk = 37

        testInstrumentationRunner = "com.dayscounter.screenshots.ScreenshotTestRunner"

        // Пиннит потребляемый variant :app как rustore (без явного flavor
        // :screenshot-tests собрал бы 4 test-APK вместо 2).
        missingDimensionStrategy("distribution", "rustore")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":app"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.junit)
    implementation(libs.androidx.espresso.core)
    implementation(libs.androidx.test.rules)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.test.junit4)
    implementation(libs.androidx.test.uiautomator)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.screengrab)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
}
