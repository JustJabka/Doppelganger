import org.gradle.api.tasks.bundling.Jar
import xyz.jpenilla.runpaper.task.RunServer

plugins {
    id("xyz.jpenilla.run-paper") version "3.1.0"
    id("com.gradleup.shadow") version "9.4.1" apply false
}

// Start server only with Core (Doppelganger)
tasks.named<RunServer>("runServer").configure {
    minecraftVersion("26.4.1")

    jvmArgs("-Xms2G", "-Xmx2G", "-Dcom.mojang.eula.agree=true")

    pluginJars(project(":doppelganger").tasks.named<Jar>("jar").flatMap { it.archiveFile })
}

// Start server with Core (Doppelganger) and Test plugin (Mimic)
tasks.register<RunServer>("runServerTest") {
    group = "Run Paper"
    description = "Run a Paper server with the Doppelganger core and Mimic showcase plugins."

    minecraftVersion("26.4.1")

    jvmArgs("-Xms2G", "-Xmx2G", "-Dcom.mojang.eula.agree=true")

    pluginJars(
        project(":doppelganger").tasks.named<Jar>("jar").flatMap { it.archiveFile },
        project(":mimic").tasks.named<Jar>("jar").flatMap { it.archiveFile },
    )
}