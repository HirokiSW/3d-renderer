import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

application {
    mainClass.set("renderer.MainKt")
}

val generateModelIndex by tasks.registering {
    val modelsDir = rootProject.layout.projectDirectory.dir("shared/src/commonMain/resources/models")
    val outputDir = layout.buildDirectory.dir("generated/modelIndex")
    inputs.dir(modelsDir)
    outputs.dir(outputDir)
    doLast {
        val modelsRoot = modelsDir.asFile.toPath()
        val names = modelsRoot.toFile().walkTopDown()
            .filter { it.isFile }
            .map { modelsRoot.relativize(it.toPath()).joinToString("/") { part -> part.toString() } }
            .sorted()
            .toList()
        val indexFile = outputDir.get().file("models/index.txt").asFile
        indexFile.parentFile.mkdirs()
        indexFile.writeText(if (names.isEmpty()) "" else names.joinToString("\n", postfix = "\n"))
    }
}

sourceSets {
    main {
        resources.srcDir(layout.buildDirectory.dir("generated/modelIndex"))
    }
}

tasks.named("processResources") {
    dependsOn(generateModelIndex)
}

dependencies {
    implementation(project(":shared"))
}
