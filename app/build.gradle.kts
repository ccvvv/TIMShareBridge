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
        // Test-only compatibility package; this is not an official QQ client.
        // No Tencent signature, SDK credentials, or account data are included.
        applicationId = "com.tencent.mobileqq"
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "0.0.2-login-relay"
    }
}
