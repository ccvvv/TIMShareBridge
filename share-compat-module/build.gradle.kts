plugins {
    id("com.android.application")
}

android {
    namespace = "com.ccvvv.timsharecompat"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.ccvvv.timsharecompat"
        minSdk = 26
        targetSdk = 28
        versionCode = 1
        versionName = "0.1.0-rootless-experiment"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // Provided by the rootless container's Vector/legacy-Xposed runtime.
    compileOnly("de.robv.android.xposed:api:82")
}
