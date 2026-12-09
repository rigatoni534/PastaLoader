import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val versionNameProp = providers.gradleProperty("pastaloaderVersionName").get()
val versionCodeProp = providers.gradleProperty("pastaloaderVersionCode").get().toInt()

android {
    namespace = "com.rigatoni534.pastaloader.modern"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.rigatoni534.pastaloader"
        // Tier 1: Modern. Android 12+ (Material You colors, silent updates).
        minSdk = 31
        targetSdk = 37
        versionCode = versionCodeProp
        versionName = versionNameProp
    }

    // Signed locally: put the key in keystore.properties (see tools/make-keystore.sh) or set the
    // KEYSTORE_FILE / KEYSTORE_PASSWORD / KEY_ALIAS environment variables. Without either, the
    // release APK is left unsigned.
    val keyProps = Properties().apply {
        rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
    }
    fun key(prop: String, env: String): String? = keyProps.getProperty(prop) ?: System.getenv(env)
    val keystore = key("storeFile", "KEYSTORE_FILE")
    if (keystore != null) {
        signingConfigs.create("release") {
            storeFile = rootProject.file(keystore)
            storePassword = key("storePassword", "KEYSTORE_PASSWORD")
            keyAlias = key("keyAlias", "KEY_ALIAS")
            keyPassword = key("keyPassword", "KEYSTORE_PASSWORD") ?: key("storePassword", "KEYSTORE_PASSWORD")
            enableV1Signing = true // Android 5 needs the v1 (JAR) signature
            enableV2Signing = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.graphics.shapes)
    implementation(libs.material.kolor)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
}
