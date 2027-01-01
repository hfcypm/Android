package lab.gradle

import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import java.nio.charset.StandardCharsets
import java.nio.file.Files

abstract class GenerateBuildInfoTask : DefaultTask() {
    @get:Input
    abstract val applicationName: Property<String>

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun generate() {
        val destination = outputFile.get().asFile.toPath()
        Files.createDirectories(destination.parent)
        Files.writeString(
            destination,
            "Generated build information for: ${applicationName.get()}\n",
            StandardCharsets.UTF_8
        )
    }
}
