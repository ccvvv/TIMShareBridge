plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.example.timsharebridge"
    compileSdk = 35
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    defaultConfig {
        // Test-only package identity to determine whether the game checks package presence.
        // This is not an official QQ client and does not contain Tencent's signature or SDK.
        applicationId = "com.tencent.mobileqq"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "0.0.1-test"
    }
}
