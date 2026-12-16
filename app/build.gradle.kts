import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

// 릴리스 키는 저장소에 올리지 않습니다. keystore.properties 가 있으면 그 값을 쓰고,
// 없으면(지금 단계) 고정 디버그 키로 서명해 폰에 덮어 설치할 수 있게 합니다.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.jdene.tinyking"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.jdene.tinyking"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        // 저장소에 함께 올린 고정 디버그 키 (PKCS12). 그래야 새로 빌드한 APK가
        // 기존 설치 위에 그대로 덮어 설치됩니다.
        getByName("debug") {
            storeFile = rootProject.file("app/debug.keystore")
            storeType = "PKCS12"
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            val hasReal = keystoreProperties.getProperty("storeFile") != null
            storeFile = rootProject.file(
                keystoreProperties.getProperty("storeFile") ?: "app/debug.keystore"
            )
            storeType = keystoreProperties.getProperty("storeType")
                ?: if (hasReal) "JKS" else "PKCS12"
            storePassword = keystoreProperties.getProperty("storePassword") ?: "android"
            keyAlias = keystoreProperties.getProperty("keyAlias") ?: "androiddebugkey"
            keyPassword = keystoreProperties.getProperty("keyPassword") ?: "android"
        }
    }

    buildTypes {
        debug {
            // 왕놀이 1차 빌드 — 폰에 직접 설치하는 용도.
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // 실제 Play 스토어 키가 없을 때도 .aab 를 만들 수 있게 디버그 키로 서명합니다.
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        buildConfig = true
    }

    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    // assets/www 를 https://appassets.androidplatform.net 으로 제공해
    // localStorage(문명 자동 저장)가 확실히 동작하도록 합니다.
    implementation(libs.androidx.webkit)

    testImplementation(libs.junit)
}
