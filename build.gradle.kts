plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ba.bihamk.dispecerskicentar"
    compileSdk = 35
    defaultConfig {
        applicationId = "ba.bihamk.dispecerskicentar"
        minSdk = 23
        targetSdk = 28
        versionCode = 1
        versionName = "1.0"
    }
}
