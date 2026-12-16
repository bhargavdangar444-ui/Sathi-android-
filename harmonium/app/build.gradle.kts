plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
}

android {
    namespace = "org.bhargav.offlineharmonium"
    compileSdk = 35
    defaultConfig {
        applicationId = "org.bhargav.offlineharmonium"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "0.1"
    }
}
