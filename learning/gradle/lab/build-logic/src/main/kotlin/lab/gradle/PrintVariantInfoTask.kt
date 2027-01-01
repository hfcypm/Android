package lab.gradle

import org.gradle.api.DefaultTask
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction

abstract class PrintVariantInfoTask : DefaultTask() {
    @get:Input
    abstract val variantName: Property<String>

    @get:Input
    abstract val applicationId: Property<String>

    @TaskAction
    fun printVariantInfo() {
        logger.lifecycle("Variant: ${variantName.get()}")
        logger.lifecycle("Application ID: ${applicationId.get()}")
    }
}
