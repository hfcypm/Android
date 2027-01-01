import lab.gradle.GenerateBuildInfoTask
import org.gradle.api.tasks.testing.Test

plugins {
    `java-library`
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

tasks.register<GenerateBuildInfoTask>("generateBuildInfo") {
    applicationName.set(project.name)
    outputFile.set(layout.buildDirectory.file("generated/build-info.txt"))
}
