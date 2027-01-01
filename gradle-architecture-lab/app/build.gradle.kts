plugins {
    id("lab.java-library-conventions")
    application
}

dependencies {
    implementation(project(":core:domain"))
}

application {
    mainClass.set("lab.app.Main")
}
