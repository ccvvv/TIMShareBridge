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
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "0.0.2-experiment"
    }

    // Build two independent APKs: the QQ package identity is reserved for
    // share compatibility; the login router has its own configurable package.
    flavorDimensions += "role"
    productFlavors {
        create("share") {
            dimension = "role"
            applicationId = "com.tencent.mobileqq"
            versionNameSuffix = "-share"
        }
        create("loginRouter") {
            dimension = "role"
            applicationId = providers.gradleProperty("loginRouterApplicationId")
                .orElse("com.example.timloginrouter").get()
            versionNameSuffix = "-login-router"
        }
    }
}
