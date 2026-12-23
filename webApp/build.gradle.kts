plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

val syncWebModels by tasks.registering {
    val modelsDir = rootProject.layout.projectDirectory.dir("shared/src/commonMain/resources/models")
    val outputDir = layout.buildDirectory.dir("generated/webModels")
    inputs.dir(modelsDir)
    outputs.dir(outputDir)
    doLast {
        val source = modelsDir.asFile
        val modelsOut = outputDir.get().asFile.resolve("models")
        modelsOut.deleteRecursively()
        modelsOut.mkdirs()
        val files = source.listFiles { file -> file.isFile && file.name.endsWith(".obj") }
            ?.sortedBy { it.name }
            ?: emptyList()
        for (file in files) {
            file.copyTo(modelsOut.resolve(file.name), overwrite = true)
        }
        val names = files.map { it.name }
        modelsOut.resolve("index.txt").writeText(if (names.isEmpty()) "" else names.joinToString("\n", postfix = "\n"))
    }
}

kotlin {
    js(IR) {
        browser {
            commonWebpackConfig {
                outputFileName = "renderer.js"
            }
        }
        binaries.executable()
    }
    sourceSets {
        jsMain {
            resources.srcDir(layout.buildDirectory.dir("generated/webModels"))
            dependencies {
                implementation(project(":shared"))
            }
        }
    }
}

tasks.matching { it.name == "jsProcessResources" || it.name.startsWith("jsBrowser") }.configureEach {
    dependsOn(syncWebModels)
}
