plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.library")
}
kotlin {
    androidTarget()
    iosArm64()
    iosSimulatorArm64()
    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
android {
    namespace = "com.example.androidmodernlab.shared"
    compileSdk = 36
    defaultConfig { minSdk = 23 }
}
