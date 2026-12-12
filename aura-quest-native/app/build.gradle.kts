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

// Sprites pixel art + ícono: los PNG se guardan como texto base64 en
// assets-b64/ porque la herramienta de subida no acepta archivos binarios;
// se decodifican al compilar, igual que el keystore y el ícono de Cines.
// Los sprites se generaron sobre fondo magenta #FF00FF y el juego lo vuelve
// transparente en tiempo de carga (chroma key en Sprites.kt).
val generatedSpritesResDir = file("${buildDir}/generated-sprites-res")
mapOf(
    "mipmap-xxxhdpi/ic_launcher_foreground.png" to rootProject.file("assets-b64/ic_launcher_foreground.png.b64"),
    "drawable-xxxhdpi/tile_grass.png" to rootProject.file("assets-b64/tile_grass.png.b64"),
    "drawable-xxxhdpi/tile_path.png" to rootProject.file("assets-b64/tile_path.png.b64"),
    "drawable-xxxhdpi/tree.png" to rootProject.file("assets-b64/tree.png.b64"),
    "drawable-xxxhdpi/rock.png" to rootProject.file("assets-b64/rock.png.b64"),
    "drawable-xxxhdpi/house.png" to rootProject.file("assets-b64/house.png.b64"),
    "drawable-xxxhdpi/forge.png" to rootProject.file("assets-b64/forge.png.b64"),
    "drawable-xxxhdpi/player.png" to rootProject.file("assets-b64/player.png.b64"),
    "drawable-xxxhdpi/npc_kikiki.png" to rootProject.file("assets-b64/npc_kikiki.png.b64"),
    "drawable-xxxhdpi/slime.png" to rootProject.file("assets-b64/slime.png.b64"),
    "drawable-xxxhdpi/bat.png" to rootProject.file("assets-b64/bat.png.b64"),
    "drawable-xxxhdpi/skeleton.png" to rootProject.file("assets-b64/skeleton.png.b64"),
    "drawable-xxxhdpi/boss_slime.png" to rootProject.file("assets-b64/boss_slime.png.b64"),
    "drawable-xxxhdpi/tile_dark.png" to rootProject.file("assets-b64/tile_dark.png.b64"),
    "drawable-xxxhdpi/item_ore.png" to rootProject.file("assets-b64/item_ore.png.b64"),
    "drawable-xxxhdpi/item_wood.png" to rootProject.file("assets-b64/item_wood.png.b64"),
    "drawable-xxxhdpi/item_potion.png" to rootProject.file("assets-b64/item_potion.png.b64"),
    "drawable-xxxhdpi/item_gem.png" to rootProject.file("assets-b64/item_gem.png.b64"),
    "drawable-xxxhdpi/item_sword.png" to rootProject.file("assets-b64/item_sword.png.b64"),
    "drawable-xxxhdpi/item_armor.png" to rootProject.file("assets-b64/item_armor.png.b64"),
    "drawable-xxxhdpi/item_boots.png" to rootProject.file("assets-b64/item_boots.png.b64")
).forEach { (relPath, b64File) ->
    if (b64File.exists()) {
        val outFile = file("${generatedSpritesResDir}/${relPath}")
        outFile.parentFile.mkdirs()
        outFile.writeBytes(Base64.getMimeDecoder().decode(b64File.readText()))
    }
}

android {
    namespace = "com.pixieyonn.auraquest"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.pixieyonn.auraquest"
        minSdk = 26
        targetSdk = 34
        versionCode = 6
        versionName = "1.2.0"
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
            res.srcDirs("src/main/res", "${buildDir}/generated-sprites-res")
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
    debugImplementation("androidx.compose.ui:ui-tooling")
}
