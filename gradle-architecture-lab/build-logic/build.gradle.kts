plugins {
    `kotlin-dsl`
}

repositories {
    google()
    gradlePluginPortal()
    mavenCentral()
}

dependencies {
    // AGP is on the convention-plugin compile classpath.
    implementation("com.android.tools.build:gradle:9.5.0")
}
