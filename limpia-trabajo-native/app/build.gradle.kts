import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Misma firma fija que las demás apps de Yonatann: las actualizaciones
// se instalan encima sin desinstalar ni perder datos.
val keystoreB64File = rootProject.file("keystore/release.keystore.b64")
val decodedKeystoreFile = file("${buildDir}/release.keystore")
if (keystoreB64File.exists()) {
    decodedKeystoreFile.parentFile.mkdirs()
    decodedKeystoreFile.writeBytes(Base64.getMimeDecoder().decode(keystoreB64File.readText()))
}

android {
    namespace = "com.pixieyonn.limpiatrabajo"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.pixieyonn.limpiatrabajo"
        minSdk = 30
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        create("release") {
            storeFile = decodedKeystoreFile
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
            storeType = "PKCS12"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("com.google.mlkit:text-recognition:16.0.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
