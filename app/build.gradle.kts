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
        // Use a neutral application ID so QQ OpenSDK does not mistake this
        // share bridge for the official QQ client. This allows the game's
        // own SDK to select its supported TIM login path when QQ is absent.
        applicationId = "com.example.timsharebridge"
        minSdk = 23
        targetSdk = 35
        versionCode = 3
        versionName = "0.0.3-native-tim-test"
    }
}
