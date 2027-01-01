plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.library")
}
kotlin {
    androidTarget()
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "SharedKmp"
            isStatic = true
        }
    }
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
