import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

// 릴리스 키는 저장소에 올리지 않습니다.
// - debug 빌드: 저장소에 함께 둔 고정 디버그 키(app/debug.keystore)로 서명합니다.
//   그래야 새 Debug APK를 폰에 덮어 설치할 수 있습니다(0.2.1 이전 빌드와 같은 인증서).
// - release 빌드: keystore.properties 가 있을 때만 그 키로 서명합니다.
//   없으면 커밋된 debug.keystore 로 조용히 대체하지 않고, 서명 구성 없이(서명 없이) 생성하며 안내를 남깁니다.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}
val hasReleaseKey = !keystoreProperties.getProperty("storeFile").isNullOrBlank()

android {
    namespace = "com.jdene.tinyking"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.jdene.tinyking"
        minSdk = 24
        targetSdk = 36
        versionCode = 4
        versionName = "0.2.4"

        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        // 저장소에 함께 올린 고정 디버그 키 (PKCS12). debug 빌드 전용이며,
        // 새로 빌드한 APK가 기존 설치 위에 그대로 덮어 설치되게 합니다.
        getByName("debug") {
            storeFile = rootProject.file("app/debug.keystore")
            storeType = "PKCS12"
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (hasReleaseKey) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storeType = keystoreProperties.getProperty("storeType") ?: "JKS"
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // 왕놀이 1차 빌드 — 폰에 직접 설치하는 용도. 고정 디버그 키로 서명합니다.
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // keystore.properties 가 없으면 서명 구성을 붙이지 않습니다.
            // (공개 저장소에 커밋된 app/debug.keystore 로의 조용한 fallback 금지)
            signingConfig = if (hasReleaseKey) signingConfigs.getByName("release") else null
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

if (!hasReleaseKey) {
    logger.warn(
        "[tiny-king] keystore.properties 가 없어 release 빌드는 서명 없이 생성됩니다. " +
            "스토어 제출용 release 서명 키를 준비해 keystore.properties 를 추가하세요 " +
            "(app/debug.keystore 로 대체 서명하지 않습니다). debug 빌드는 고정 디버그 키로 서명됩니다."
    )
}

dependencies {
    implementation(libs.androidx.core.ktx)
    // assets/www 를 https://appassets.androidplatform.net 으로 제공해
    // localStorage(문명 자동 저장)가 확실히 동작하도록 합니다.
    implementation(libs.androidx.webkit)

    testImplementation(libs.junit)
}
