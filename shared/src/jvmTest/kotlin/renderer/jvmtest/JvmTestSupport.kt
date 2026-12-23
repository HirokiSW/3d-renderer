package renderer.jvmtest

import renderer.platform.ModelResources
import java.io.File
import java.security.MessageDigest

object JvmTestPaths {
    val modelsDir: File
        get() = File(requireProperty("test.models.dir"))
    val baselineDir: File
        get() = File(requireProperty("test.baseline.dir"))

    private fun requireProperty(name: String): String =
        requireNotNull(System.getProperty(name)) { "Missing system property $name (configured in shared/build.gradle.kts)" }
}

/** Loads the real OBJ files from `shared/src/commonMain/resources/models` into [ModelResources]. */
fun registerJvmModels() {
    ModelResources.clear()
    val dir = JvmTestPaths.modelsDir
    check(dir.isDirectory) { "Models directory not found: ${dir.absolutePath}" }
    val files = dir.listFiles { file -> file.isFile && file.name.endsWith(".obj") }
        ?.sortedBy { it.name }
        ?: error("Could not list models directory: ${dir.absolutePath}")
    check(files.isNotEmpty()) { "No .obj files found in ${dir.absolutePath}" }
    for (file in files) {
        ModelResources.register(file.name, file.readText(Charsets.UTF_8))
    }
}

/** SHA-256 of raw 0xAARRGGBB pixels as 4 little-endian bytes each, lowercase hex. */
fun sha256OfPixels(pixels: IntArray): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(4)
    for (value in pixels) {
        buffer[0] = value.toByte()
        buffer[1] = (value ushr 8).toByte()
        buffer[2] = (value ushr 16).toByte()
        buffer[3] = (value ushr 24).toByte()
        digest.update(buffer)
    }
    return digest.digest().joinToString("") { byte ->
        (byte.toInt() and 0xff).toString(16).padStart(2, '0')
    }
}

/** Reads `baseline/hashes.txt`: `<name> <sha256>` entries, ignoring `#` comments and blank lines. */
fun readBaselineHashes(): Map<String, String> {
    val file = File(JvmTestPaths.baselineDir, "hashes.txt")
    check(file.isFile) { "Missing baseline hashes file: ${file.absolutePath}" }
    val entries = mutableMapOf<String, String>()
    for (rawLine in file.readLines(Charsets.UTF_8)) {
        val line = rawLine.trim()
        if (line.isEmpty() || line.startsWith("#")) continue
        val parts = line.split(Regex("\\s+"), limit = 2)
        check(parts.size == 2) { "Malformed baseline hash line: '$rawLine'" }
        entries[parts[0]] = parts[1]
    }
    return entries
}
