plugins {
    base
}

subprojects {
    dependencyLocking {
        lockAllConfigurations()
    }
}

tasks.register("printLabInfo") {
    group = "help"
    description = "Print the Gradle Architecture Lab modules."
    doLast {
        println("Gradle Architecture Lab")
        println("Modules: ${rootProject.subprojects.joinToString { it.path }}")
    }
}
