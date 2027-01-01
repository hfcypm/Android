package lab.gradle

import java.io.File
import java.nio.file.Files
import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertTrue
import org.junit.Test

class GreetingPluginTest {
    @Test
    fun greetingPluginRegistersAndRunsTask() {
        val projectDir = Files.createTempDirectory("lab-greeting-test").toFile()
        File(projectDir, "settings.gradle.kts").writeText("")
        File(projectDir, "build.gradle.kts").writeText(
            """
            plugins {
                id("lab.greeting")
            }
            """.trimIndent()
        )

        val result = GradleRunner.create()
            .withProjectDir(projectDir)
            .withPluginClasspath()
            .withArguments("labGreeting", "--stacktrace")
            .build()

        assertTrue(result.output.contains("Hello, Gradle learner!"))
    }
}
