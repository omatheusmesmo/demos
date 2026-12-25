plugins {
    kotlin("jvm") version "2.4.21"
    kotlin("plugin.compose") version "2.4.21"
    id("org.jetbrains.compose") version "1.13.0"
}

/* The same output folder as the Maven labs, so that the benchmark finds everything in one place. */
layout.buildDirectory = layout.projectDirectory.dir("target")

sourceSets.main {
    java.srcDir("../../shared/monitor/src/main/java")
    resources.srcDir("../../shared/monitor/src/main/resources")
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.compose.material3:material3:1.13.0")
}

/* Androidx and JetBrains publish different files with the same name. The cache of Gradle keeps the group in the path. */
fun File.nameWithGroup() = "${generateSequence(this) { it.parentFile }.elementAt(4).name}-$name"

tasks.jar {
    archiveFileName = "app.jar"
    destinationDirectory = layout.buildDirectory
    manifest.attributes(
        "Main-Class" to "dev.omatheusmesmo.demo.desktop.compose.ComposeMainKt",
        "Class-Path" to configurations.runtimeClasspath.map { jars -> jars.joinToString(" ") { "lib/${it.nameWithGroup()}" } },
        "Enable-Native-Access" to "ALL-UNNAMED",
    )
}

val libraries by tasks.registering(Sync::class) {
    from(configurations.runtimeClasspath)
    into(layout.buildDirectory.dir("lib"))
    eachFile { name = file.nameWithGroup() }
}

tasks.assemble { dependsOn(libraries) }
