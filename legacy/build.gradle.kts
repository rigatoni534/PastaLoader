plugins {
    alias(libs.plugins.android.application)
}

val versionNameProp = providers.gradleProperty("pastaloaderVersionName").get()
val versionCodeProp = providers.gradleProperty("pastaloaderVersionCode").get().toInt()

android {
    namespace = "com.rigatoni534.pastaloader.legacy"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.rigatoni534.pastaloader.legacy"
        // Tier 2: Older. Android 5.0 and up.
        minSdk = 21
        targetSdk = 36
        versionCode = versionCodeProp
        versionName = versionNameProp
    }

    // CI signs with the release key from GitHub secrets (see .github/workflows/release.yml).
    val keystore = System.getenv("KEYSTORE_FILE")
    if (keystore != null) {
        signingConfigs.create("release") {
            storeFile = file(keystore)
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEYSTORE_PASSWORD")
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
        buildConfig = true
    }

    lint {
        // Android 5 is the floor: anything newer must be guarded.
        error += "NewApi"
        disable += setOf("OldTargetApi", "ExpiredTargetSdkVersion")
    }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.material)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.androidx.graphics.shapes.legacy)
}
