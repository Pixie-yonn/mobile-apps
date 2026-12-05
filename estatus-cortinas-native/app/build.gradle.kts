import java.io.File
import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Fixed signing keystore (base64 text in repo, decoded at build time)
// so future APK updates install over the previous version without uninstalling.
val keystoreB64File = rootProject.file("keystore/release.keystore.b64")
val decodedKeystoreFile = file("${buildDir}/release.keystore")
if (keystoreB64File.exists()) {
    decodedKeystoreFile.parentFile.mkdirs()
    decodedKeystoreFile.writeBytes(Base64.getMimeDecoder().decode(keystoreB64File.readText()))
}

// App icon image (base64 text in repo, decoded to drawable at build time)
val iconB64File = rootProject.file("icon/ic_launcher_image.b64")
val decodedIconFile = file("src/main/res/drawable/ic_launcher_image.png")
if (iconB64File.exists()) {
    decodedIconFile.parentFile.mkdirs()
    decodedIconFile.writeBytes(Base64.getMimeDecoder().decode(iconB64File.readText()))
}

android {
    namespace = "com.pixieyonn.estatuscortinas"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.pixieyonn.estatuscortinas"
        minSdk = 26
        targetSdk = 34
        versionCode = 6
        versionName = "1.5"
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
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
