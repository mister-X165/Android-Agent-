plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ru.localagent.core"
    compileSdk = 34

    defaultConfig {
        applicationId = "ru.localagent.core"
        minSdk = 28          // Android 9.0 — минимум по ТЗ v1.0
        targetSdk = 34
        versionCode = 1
        // В CI versionName берётся из тега (v0.1.0 -> 0.1.0), локально — 0.1.0
        versionName = System.getenv("RELEASE_VERSION")?.removePrefix("v") ?: "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false // R8 включается на Этапе 4 (см. docs/07-roadmap.md)
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // MVP: подписываем debug-ключом, чтобы APK был устанавливаемым.
            // Продакшен-подпись настраивается на Этапе 5 (docs/09-release-guide.md, п.5).
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    buildFeatures {
        aidl = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
}
