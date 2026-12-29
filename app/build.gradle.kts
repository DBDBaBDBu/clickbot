import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// 고정 서명키: 저장소의 assets/debug.keystore.b64 를 풀어서 매 빌드마다 같은 서명을 쓴다.
// (서명이 매번 달라지면 폰에서 "업데이트"가 안 되고 삭제 후 재설치만 된다.)
val fixedKeystore = File(layout.buildDirectory.get().asFile, "signing/fixed-debug.keystore")
if (!fixedKeystore.exists()) {
    fixedKeystore.parentFile.mkdirs()
    val b64 = rootProject.file("assets/debug.keystore.b64").readText().trim()
    fixedKeystore.writeBytes(Base64.getMimeDecoder().decode(b64))
}

android {
    namespace = "com.yeonta.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.yeonta.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 12
        versionName = "12.0"
    }

    signingConfigs {
        getByName("debug") {
            storeFile = fixedKeystore
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
            storeType = "pkcs12"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
