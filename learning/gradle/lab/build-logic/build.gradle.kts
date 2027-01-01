plugins {
    `kotlin-dsl`
}

repositories {
    google()
    gradlePluginPortal()
    mavenCentral()
}

dependencies {
    implementation("com.android.tools.build:gradle:9.5.0")
    testImplementation(gradleTestKit())
    testImplementation("junit:junit:4.13.2")
}

gradlePlugin {
    plugins {
        create("labGreeting") {
            id = "lab.greeting"
            implementationClass = "lab.gradle.GreetingPlugin"
        }
    }
}

tasks.test {
    useJUnit()
}
