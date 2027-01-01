package lab.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project

class GreetingPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.tasks.register("labGreeting", GreetingTask::class.java) {
            recipient.convention("Gradle learner")
        }
    }
}
