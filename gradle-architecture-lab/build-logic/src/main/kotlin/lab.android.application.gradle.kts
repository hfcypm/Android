plugins {
    id("com.android.application")
}

android {
    namespace = "lab.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "lab.app"
        minSdk = 23
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }
}
