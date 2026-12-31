plugins {
    id("com.android.application")
}

android {
    namespace = "dev.waydroid.smoketest"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "dev.waydroid.smoketest"
        minSdk = 23
        targetSdk = 28
        versionCode = 1
        versionName = "1.0"
    }
}
