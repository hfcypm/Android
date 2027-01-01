import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import lab.gradle.PrintVariantInfoTask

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

    flavorDimensions += "tier"

    productFlavors {
        create("free") {
            dimension = "tier"
            applicationIdSuffix = ".free"
            versionNameSuffix = "-free"
        }
        create("pro") {
            dimension = "tier"
            applicationIdSuffix = ".pro"
            versionNameSuffix = "-pro"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
        }
        getByName("release") {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}

extensions.configure<ApplicationAndroidComponentsExtension> {
    onVariants(selector().all()) { variant ->
        val taskSuffix = variant.name.replaceFirstChar { it.uppercase() }
        tasks.register<PrintVariantInfoTask>("print${taskSuffix}VariantInfo") {
            variantName.set(variant.name)
            applicationId.set(variant.applicationId)
        }
    }
}
