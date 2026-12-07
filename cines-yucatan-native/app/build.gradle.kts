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

// Icono de la app (Y + tira de película + pirámide): los PNG se guardan
// como texto base64 en icon-assets/ porque la herramienta de subida no
// acepta archivos binarios; se decodifican al compilar, igual que el keystore.
val generatedIconResDir = file("${buildDir}/generated-icon-res")
mapOf(
    "mipmap-xxxhdpi/ic_launcher_foreground.png" to rootProject.file("icon-assets/ic_launcher_foreground.png.b64"),
    "drawable-xxxhdpi/app_logo.png" to rootProject.file("icon-assets/app_logo.png.b64")
).forEach { (relPath, b64File) ->
    if (b64File.exists()) {
        val outFile = file("${generatedIconResDir}/${relPath}")
        outFile.parentFile.mkdirs()
        outFile.writeBytes(Base64.getMimeDecoder().decode(b64File.readText()))
    }
}

android {
    namespace = "com.pixieyonn.cinesyucatan"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.pixieyonn.cinesyucatan"
        minSdk = 26
        targetSdk = 34
        versionCode = 36
        versionName = "3.1.0"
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
    sourceSets {
        getByName("main") {
            res.srcDirs("src/main/res", "${buildDir}/generated-icon-res")
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.osmdroid:osmdroid-android:6.1.20")
    implementation("androidx.camera:camera-core:1.3.4")
    implementation("androidx.camera:camera-camera2:1.3.4")
    implementation("androidx.camera:camera-lifecycle:1.3.4")
    implementation("androidx.camera:camera-view:1.3.4")
    implementation("com.google.mlkit:text-recognition:16.0.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
