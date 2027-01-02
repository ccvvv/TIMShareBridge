plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.timsharebridge"
    compileSdk = 35

    buildFeatures {
        buildConfig = true
    }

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

    // Test whether the game's share dispatch requires the QQ package identity.
    // The share APK deliberately uses an unrelated applicationId.
    flavorDimensions += "role"
    productFlavors {
        create("share") {
            dimension = "role"
            applicationId = "com.ccvvv.timsharebridge.sharetest"
            versionNameSuffix = "-share-package-test"
        }
        create("loginRouter") {
            dimension = "role"
            applicationId = providers.gradleProperty("loginRouterApplicationId")
                .orElse("com.example.timloginrouter").get()
            versionNameSuffix = "-login-router"
        }
    }
}
