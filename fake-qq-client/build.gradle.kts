plugins {
    id("com.android.application")
}

android {
    namespace = "com.tencent.mobileqq"
    compileSdk = 37

    defaultConfig {
        // IMPORTANT: install this APK only inside the rootless virtual container.
        // Never install it in Android's host profile alongside official QQ.
        applicationId = "com.tencent.mobileqq"
        minSdk = 26
        targetSdk = 28
        versionCode = 1
        versionName = "0.1.0-share-endpoint"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
