plugins {
    id("lab.android.application")
}

dependencies {
    implementation(project(":core:common"))
    testImplementation(libs.junit4)
}
