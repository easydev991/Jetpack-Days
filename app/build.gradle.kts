import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.plugin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

// Чтение секретов из .secrets/secrets.properties
val secretsProperties = Properties()
val secretsPropertiesFile = rootProject.file(".secrets/secrets.properties")
if (secretsPropertiesFile.exists()) {
    secretsPropertiesFile.inputStream().use { secretsProperties.load(it) }
}

android {
    namespace = "com.dayscounter"
    compileSdk {
        version =
            release(37) {
                minorApiLevel = 2
            }
    }

    defaultConfig {
        applicationId = "com.dayscounter"
        minSdk = 26
        targetSdk = 37
        versionCode = project.findProperty("VERSION_CODE")?.toString()?.toInt() ?: 1
        versionName = project.findProperty("VERSION_NAME")?.toString() ?: "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("rustore") {
            buildConfigField("Boolean", "RUSTORE_FEATURES", "true")
        }
        create("github") {
            buildConfigField("Boolean", "RUSTORE_FEATURES", "false")
        }
    }

    signingConfigs {
        create("release") {
            // KEYSTORE_FILE всегда приходит из .secrets/secrets.properties —
            // его записывает _load_secrets из $(APP_NAME) (см. Makefile). Отсутствие —
            // сломанное окружение: падаем с понятной ошибкой вместо молчаливого fallback.
            val keystoreFile =
                checkNotNull(secretsProperties["KEYSTORE_FILE"] as? String) {
                    "KEYSTORE_FILE не задан в .secrets/secrets.properties — запустите make (подтяните секреты) и повторите"
                }
            val keystorePassword = secretsProperties["KEYSTORE_PASSWORD"] as? String ?: ""
            val keyAlias = secretsProperties["KEY_ALIAS"] as? String ?: "upload"
            val keyPassword = secretsProperties["KEY_PASSWORD"] as? String ?: ""

            storeFile = rootProject.file(keystoreFile)
            storePassword = keystorePassword
            this.keyAlias = keyAlias
            this.keyPassword = keyPassword
        }
    }

    buildTypes {
        debug {
            // Отключаем Crashlytics в debug сборках
            manifestPlaceholders["crashlyticsCollectionEnabled"] = false
        }
        release {
            // Включаем Crashlytics в release сборках
            manifestPlaceholders["crashlyticsCollectionEnabled"] = true

            // Включаем обфускацию для лучшей работы Crashlytics
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
    testOptions {
        unitTests {
            // Разрешает вызывать Android-методы (Intent.setAction, PendingIntent.getBroadcast и т.п.)
            // в JVM unit-тестах без Robolectric — возвращают дефолтные значения (null/0/Unit)
            // вместо RuntimeException("Method ... not mocked").
            // Используется в AlarmReminderSchedulerTest, чтобы не тянуть Robolectric.
            isReturnDefaultValues = true
        }
    }

    // Схемы Room в assets androidTest — MigrationTestHelper читает их оттуда по пути
    // <package>/<version>.json. Без Room Gradle Plugin при KSP-конфигурации они туда не попадают.
    sourceSets {
        getByName("androidTest").assets.directories += "$projectDir/schemas"
    }
}

// Экспорт схем Room в app/schemas/ — история схем для MigrationTest и ревью миграций
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // Core AndroidX
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // Compose BOM
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.foundation)

    // Material Components (for View-based themes and attributes)
    implementation(libs.androidx.compose.material.icons.extended)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // ViewModel
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler) // используем ksp вместо kapt

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // Serialization
    implementation(libs.kotlinx.serialization.json)

    // Coroutines (test/androidTest наследуют implementation — повтор не нужен)
    implementation(libs.kotlinx.coroutines.android)
    androidTestImplementation(libs.kotlinx.coroutines.test)

    // Firebase BOM (Bill of Materials) - управляет версиями всех Firebase библиотек
    implementation(platform(libs.firebase.bom))

    // Firebase Crashlytics - версия берется из BOM
    implementation(libs.firebase.crashlytics)

    // Firebase Analytics - для работы breadcrumb logs в Crashlytics
    implementation(libs.firebase.analytics)

    // RuStore In-App Review SDK - только для flavor rustore;
    // github-вариант собирается без него (изоляция офлайн-правила).
    // Строковый вызов configuration: flavor-конфигурации AGP создаёт динамически,
    // type-safe accessor для них скриптом не генерируется
    "rustoreImplementation"(libs.rustore.review)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testRuntimeOnly(libs.junit.platform.launcher)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.turbine)
    // BOM обязан дублироваться: констрейнты implementation до androidTest-класспаса
    // не доходят, без этого ui-test-junit4 разрешается без версии (Gradle sync warning
    // «declared multiple times» — ложное срабатывание IDE)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.leakcanary.android.instrumentation)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.leakcanary.android)
}

detekt {
    config.setFrom(files("../config/detekt/detekt.yml"))
    buildUponDefaultConfig = true
    allRules = false
}

tasks.withType<Test> {
    useJUnitPlatform()
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile> {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}
