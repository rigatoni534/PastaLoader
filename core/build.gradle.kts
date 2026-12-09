plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.rigatoni534.pastaloader.core"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        // Both tiers share this: Android 5.0 and up.
        minSdk = 21
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
